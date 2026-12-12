package studio.botcraft.motor

import android.graphics.*
import android.media.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Vídeo -> figurinha animada (WebP 512x512) + áudio Opus em Ogg, para !sa, !fsa e !csa.
 * O Android não tem codificador de WebP animado: cada quadro vira um WebP comum e o container animado é montado à mão.
 * Resultado em work/out: <id>.webp, <id>.ogg (se o vídeo tem som) e <id>.fim (JSON), escrito por último.
 */
class VideoFigurinha(private val dir: File) {
    companion object {
        const val LIMITE_BYTES = 600 * 1024
        const val MAX_MS = 30_000L
        // (qualidade WebP, quadros por segundo, duração máxima em ms): tenta o melhor primeiro e vai reduzindo até caber.
        // Primeiro baixa a qualidade e os quadros mantendo os 30 s; só no fim encurta o vídeo. O último degrau sempre vale.
        val ESCADA = listOf(
            Triple(45, 10, MAX_MS), Triple(35, 8, MAX_MS), Triple(28, 6, MAX_MS), Triple(20, 5, MAX_MS), Triple(14, 4, MAX_MS), Triple(10, 3, MAX_MS),
            Triple(8, 3, 20_000L), Triple(8, 3, 12_000L), Triple(10, 4, 8_000L), Triple(12, 4, 5_000L),
        )
    }

    fun processar(f: File) {
        val id = f.nameWithoutExtension
        val fit = when (f.extension) { "fsa" -> "fill"; "csa" -> "cover"; else -> "contain" }
        val out = File(dir, "out")
        val inicio = System.nanoTime()
        try {
            val r = MediaMetadataRetriever().apply { setDataSource(f.path) }
            val total = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (total <= 0) throw IllegalStateException("sem duração")
            val quadro = Quadro(r, fit, f.path)
            // O áudio é decodificado em outra thread enquanto os quadros saem (os dois são independentes); depois só se corta no tamanho final.
            val pcmFuturo = java.util.concurrent.CompletableFuture.supplyAsync { runCatching { decodificar(f, min(total, MAX_MS)) }.getOrNull() }
            var webp = ByteArray(0); var dur = 0L
            // Extrair quadros é o que custa (cada um decodifica o vídeo). Em vez de refazer tudo a cada degrau, mede o tamanho de poucos quadros
            // e já começa no primeiro degrau que deve caber; os degraus seguintes só entram se a estimativa errar.
            var i = estimar(quadro, total)
            while (i < ESCADA.size) {
                val (q, fps, teto) = ESCADA[i]
                val ms = min(total, teto); val passo = 1000 / fps; val n = max(1, ceil(ms / passo.toDouble()).toInt())
                val ultimo = i == ESCADA.lastIndex
                // montar para cedo (null) quando os quadros já passaram do limite: um degrau que não cabe não custa o vídeo inteiro.
                val w = montar(quadro, q, n, passo, if (ultimo) Int.MAX_VALUE else LIMITE_BYTES)
                if (w != null) { webp = w; dur = n * passo.toLong(); if (webp.size <= LIMITE_BYTES) break }
                i++
                // celular lento: depois de 2 minutos pula para os degraus de vídeo mais curto, para o bot não desistir de esperar
                if (i < ESCADA.size && (System.nanoTime() - inicio) / 1_000_000_000L > 120) i = max(i, ESCADA.indexOfFirst { it.third <= 12_000L })
            }
            quadro.liberar(); r.release()
            val tQuadros = (System.nanoTime() - inicio) / 1_000_000L
            if (webp.isEmpty()) throw IllegalStateException("sem quadros")
            val ogg = File(out, "$id.ogg.tmp")
            val temAudio = runCatching { pcmFuturo.get()?.let { audioOgg(it, dur, ogg) } ?: false }.getOrDefault(false)
            val tTotal = (System.nanoTime() - inicio) / 1_000_000L
            File(out, "$id.webp.tmp").apply { writeBytes(webp); renameTo(File(out, "$id.webp")) }
            if (temAudio) ogg.renameTo(File(out, "$id.ogg")) else ogg.delete()
            gravarFim(out, id, """{"ok":true,"audio":$temAudio,"s":${max(1, (dur / 1000.0).roundToInt())},"ms":$tTotal,"msq":$tQuadros}""")
        } catch (t: Throwable) {
            gravarFim(out, id, """{"ok":false,"erro":"${(t.message ?: t.javaClass.simpleName).replace('"', '\'').take(80)}"}""")
        }
    }

    private fun gravarFim(out: File, id: String, json: String) {
        File(out, "$id.fim.tmp").apply { writeText(json); renameTo(File(out, "$id.fim")) }
    }

    // ---------- quadros ----------
    /** Leitor de quadros do vídeo, já desenhados na tela 512x512 (com o ajuste proporção, esticar ou cortar). */
    private class Quadro(val r: MediaMetadataRetriever, val fit: String, caminho: String) {
        val dw: Int; val dh: Int
        val tela: Bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        private val c = Canvas(tela); private val pa = Paint(Paint.FILTER_BITMAP_FLAG)
        private var leitor: LeitorVideo? = null
        init {
            var w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: throw IllegalStateException("sem vídeo")
            var h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: throw IllegalStateException("sem vídeo")
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) { val t = w; w = h; h = t }
            val k = if (fit == "cover") 512f / min(w, h) else 512f / max(w, h)
            dw = if (fit == "fill") 512 else max(2, (w * k).roundToInt()); dh = if (fit == "fill") 512 else max(2, (h * k).roundToInt())
            // Um decodificador só, lendo em sequência. Se o aparelho não der conta (10 bits, codec estranho), cai no retriever, que é lento mas aceita tudo.
            leitor = runCatching { LeitorVideo(caminho, dw, dh, rot) }.getOrNull()
        }
        /** Desenha o quadro do instante [tMs] na tela. false se o vídeo não deu o quadro. */
        fun desenhar(tMs: Long): Boolean {
            var src: Bitmap? = null; var dono = false
            val l = leitor
            if (l != null) {
                try { src = l.quadro(tMs) } catch (_: Throwable) { l.fechar(); leitor = null }
            }
            if (leitor == null) { src = r.getScaledFrameAtTime(tMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST, dw, dh); dono = true }
            if (src == null) return false
            tela.eraseColor(Color.TRANSPARENT)
            // O retriever pode devolver outro tamanho que o pedido: o destino sai das medidas reais do quadro.
            if (fit == "fill") c.drawBitmap(src, null, RectF(0f, 0f, 512f, 512f), pa)
            else {
                val kk = if (fit == "cover") 512f / min(src.width, src.height) else 512f / max(src.width, src.height)
                val ww = src.width * kk; val hh = src.height * kk
                c.drawBitmap(src, null, RectF((512 - ww) / 2, (512 - hh) / 2, (512 + ww) / 2, (512 + hh) / 2), pa)
            }
            if (dono) src.recycle(); return true
        }
        fun liberar() { leitor?.fechar(); leitor = null; tela.recycle() }
    }

    /** Índice do primeiro degrau da escada que deve caber em [LIMITE_BYTES], pelo tamanho médio de 8 quadros espalhados pelo vídeo. */
    private fun estimar(q: Quadro, total: Long): Int {
        val qs = ESCADA.map { it.first }.distinct(); val soma = HashMap<Int, Long>(); var cont = 0
        val tmax = min(total, MAX_MS)
        for (k in 0 until 8) {
            if (!q.desenhar((tmax * (k + 0.5) / 8).toLong())) continue
            cont++
            for (qq in qs) { val bos = ByteArrayOutputStream(24_000); q.tela.compress(Bitmap.CompressFormat.WEBP_LOSSY, qq, bos); soma[qq] = (soma[qq] ?: 0L) + bos.size() }
        }
        if (cont == 0) return 0
        for ((i, rung) in ESCADA.withIndex()) {
            val (qq, fps, teto) = rung
            val n = max(1, ceil(min(total, teto) / (1000 / fps).toDouble()).toInt())
            if ((soma[qq] ?: 0L) / cont * n * 1.05 + 3000 <= LIMITE_BYTES) return i
        }
        return ESCADA.lastIndex
    }

    private fun montar(q: Quadro, qual: Int, n: Int, passoMs: Int, limite: Int): ByteArray? {
        val quadros = ArrayList<ByteArray>(n); var soma = 0
        for (i in 0 until n) {
            if (!q.desenhar(i * passoMs.toLong())) continue
            val bos = ByteArrayOutputStream(24_000)
            q.tela.compress(Bitmap.CompressFormat.WEBP_LOSSY, qual, bos)
            quadros.add(bos.toByteArray()); soma += quadros.last().size
            if (soma > limite) return null // só os quadros já passam do limite (o container soma um pouco mais)
        }
        if (quadros.isEmpty()) throw IllegalStateException("sem quadros")
        return WebpAnimado.montar(quadros, passoMs)
    }

    // ---------- áudio ----------
    /** Recebe o PCM mono 48 kHz já decodificado, deixa com exatamente [durMs] e grava Opus em Ogg. */
    private fun audioOgg(pcm: ShortArray, durMs: Long, saida: File): Boolean {
        val alvo = (durMs * 48).toInt()
        val fixo = pcm.copyOf(alvo) // corta ou completa com silêncio
        val fmt = MediaFormat.createAudioFormat("audio/opus", 48000, 1).apply { setInteger(MediaFormat.KEY_BIT_RATE, 32000) }
        val enc = MediaCodec.createEncoderByType("audio/opus"); enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start()
        var faixa = -1; var pos = 0; var entradaFim = false; var fim = false; val info = MediaCodec.BufferInfo()
        val pacotes = ArrayList<ByteArray>()
        try {
            while (!fim) {
                if (!entradaFim) {
                    val i = enc.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val b = enc.getInputBuffer(i)!!; b.clear()
                        val n = min(960 * 2, min(fixo.size - pos, b.capacity() / 2))
                        for (j in 0 until n) b.putShort(fixo[pos + j])
                        val us = pos * 1_000_000L / 48000
                        pos += n
                        if (pos >= fixo.size) { entradaFim = true; enc.queueInputBuffer(i, 0, n * 2, us, MediaCodec.BUFFER_FLAG_END_OF_STREAM) }
                        else enc.queueInputBuffer(i, 0, n * 2, us, 0)
                    }
                }
                var o = enc.dequeueOutputBuffer(info, if (entradaFim) 10_000 else 0)
                while (o != MediaCodec.INFO_TRY_AGAIN_LATER && !fim) {
                    when {
                        o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> faixa = 0
                        o >= 0 -> {
                            val b = enc.getOutputBuffer(o)!!
                            if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && info.size > 0) {
                                b.position(info.offset); b.limit(info.offset + info.size)
                                pacotes.add(ByteArray(info.size).also { b.get(it) })
                            }
                            enc.releaseOutputBuffer(o, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fim = true
                        }
                    }
                    if (!fim) o = enc.dequeueOutputBuffer(info, 0)
                }
            }
        } finally { runCatching { enc.stop() }; enc.release() }
        if (pacotes.isEmpty()) return false
        saida.writeBytes(OggOpus.montar(pacotes, fixo.size))
        return true
    }

    /** PCM mono 48 kHz do começo do vídeo (até [durMs]); null se não há trilha de áudio. */
    private fun decodificar(src: File, durMs: Long): ShortArray? {
        val ex = MediaExtractor().apply { setDataSource(src.path) }
        val idx = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: run { ex.release(); return null }
        ex.selectTrack(idx)
        val fmt = ex.getTrackFormat(idx)
        val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!); dec.configure(fmt, null, null, 0); dec.start()
        val limiteUs = durMs * 1000
        var saida = ShortArray((durMs * 48).toInt() + 48_000); var nSaida = 0; var taxa = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var canais = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var entradaFim = false; var fim = false; val info = MediaCodec.BufferInfo()
        var acum = 0.0; var ultimo = 0f; var passoIn = 0.0 // reamostragem linear
        try {
            while (!fim) {
                if (!entradaFim) {
                    val i = dec.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val b = dec.getInputBuffer(i)!!; val n = ex.readSampleData(b, 0)
                        if (n < 0 || ex.sampleTime > limiteUs) { entradaFim = true; dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM) }
                        else { dec.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() }
                    }
                }
                var o = dec.dequeueOutputBuffer(info, if (entradaFim) 10_000 else 0)
                while (o != MediaCodec.INFO_TRY_AGAIN_LATER && !fim) {
                    when {
                        o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { val f = dec.outputFormat; taxa = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); canais = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                        o >= 0 -> {
                            val b = dec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); b.position(info.offset); b.limit(info.offset + info.size)
                            val sh = b.asShortBuffer(); val quadros = sh.remaining() / canais; val passo = taxa / 48000.0
                            for (q in 0 until quadros) {
                                var soma = 0; for (ch in 0 until canais) soma += sh.get(q * canais + ch)
                                val v = soma / canais.toFloat()
                                // gera amostras de 48 kHz enquanto a posição de entrada acumulada cobre o passo
                                while (acum < 1.0) { if (nSaida == saida.size) saida = saida.copyOf(saida.size * 2); saida[nSaida++] = (ultimo + (v - ultimo) * acum.toFloat()).toInt().toShort(); acum += passo }
                                acum -= 1.0; ultimo = v
                            }
                            dec.releaseOutputBuffer(o, false)
                            if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fim = true
                        }
                    }
                    if (!fim) o = dec.dequeueOutputBuffer(info, 0)
                }
            }
        } finally { runCatching { dec.stop() }; dec.release(); ex.release() }
        return saida.copyOf(nSaida)
    }
}

/**
 * Lê quadros de um vídeo com um único MediaCodec, em ordem. O MediaMetadataRetriever abre um decodificador novo a cada quadro pedido,
 * e era isso que fazia um vídeo de 8 s levar minutos no celular. Aqui o decodificador fica aberto: pedidos em ordem crescente só avançam
 * o vídeo; pedido para trás (ou muito à frente) faz um seek até o quadro-chave anterior.
 * Devolve o quadro já na escala [dw]x[dh] e com a rotação aplicada. O Bitmap pertence ao leitor: quem chama não deve reciclar.
 */
private class LeitorVideo(caminho: String, private val dw: Int, private val dh: Int, private val rot: Int) {
    private val ex = MediaExtractor()
    private val dec: MediaCodec
    private val info = MediaCodec.BufferInfo()
    private var entradaFim = false
    private var ptsAtual = -1L          // pts do último quadro decodificado (µs)
    private var ultimoPedido = Long.MIN_VALUE
    private var ptsEscolhido = Long.MIN_VALUE
    private var cache: Bitmap? = null
    private var padrao709 = true; private var cheio = false
    private var larg = 0; private var alt = 0
    // Coeficientes de YUV para RGB (inteiros, escala 256)
    private var ysc = 298; private var yoff = 16; private var rv = 459; private var gu = 55; private var gv = 136; private var bu = 541
    private val px = IntArray(dw * dh)
    private val bmp: Bitmap = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888)
    private val ax = IntArray(dw); private val ay = IntArray(dh)

    init {
        ex.setDataSource(caminho)
        val idx = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true } ?: throw IllegalStateException("sem vídeo")
        ex.selectTrack(idx)
        val fmt = ex.getTrackFormat(idx)
        larg = fmt.getInteger(MediaFormat.KEY_WIDTH); alt = fmt.getInteger(MediaFormat.KEY_HEIGHT)
        padrao709 = max(larg, alt) >= 1280
        // Se o arquivo já diz a norma de cor e a faixa (celulares gravam isso), vale o que ele diz; senão: HD = BT.709, resto = BT.601.
        if (fmt.containsKey(MediaFormat.KEY_COLOR_STANDARD)) fmt.getInteger(MediaFormat.KEY_COLOR_STANDARD).let { padrao709 = it != MediaFormat.COLOR_STANDARD_BT601_PAL && it != MediaFormat.COLOR_STANDARD_BT601_NTSC }
        if (fmt.containsKey(MediaFormat.KEY_COLOR_RANGE)) cheio = fmt.getInteger(MediaFormat.KEY_COLOR_RANGE) == MediaFormat.COLOR_RANGE_FULL
        fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!)
        try { dec.configure(fmt, null, null, 0); dec.start() } catch (t: Throwable) { dec.release(); ex.release(); throw t }
        cores()
    }

    private fun cores() {
        if (cheio) { ysc = 256; yoff = 0; if (padrao709) { rv = 403; gu = 48; gv = 120; bu = 475 } else { rv = 359; gu = 88; gv = 183; bu = 454 } }
        else { ysc = 298; yoff = 16; if (padrao709) { rv = 459; gu = 55; gv = 136; bu = 541 } else { rv = 409; gu = 100; gv = 208; bu = 516 } }
    }

    fun quadro(tMs: Long): Bitmap? {
        val t = tMs * 1000L
        if (cache != null && t >= ultimoPedido && t - 20_000 <= ptsEscolhido) { ultimoPedido = t; return cache } // mesmo quadro serve (vídeo com menos quadros que o pedido)
        val atras = t < ultimoPedido || (ptsAtual > t + 20_000)
        val longe = ptsAtual >= 0 && t - ptsAtual > 2_000_000 || (ptsAtual < 0 && t > 1_000_000)
        if (atras || longe) { ex.seekTo(t, MediaExtractor.SEEK_TO_PREVIOUS_SYNC); dec.flush(); entradaFim = false; ptsAtual = -1 }
        ultimoPedido = t
        val limite = System.nanoTime() + 20_000_000_000L
        while (System.nanoTime() < limite) {
            if (!entradaFim) {
                val i = dec.dequeueInputBuffer(2_000)
                if (i >= 0) {
                    val b = dec.getInputBuffer(i)!!; val n = ex.readSampleData(b, 0)
                    if (n < 0) { entradaFim = true; dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM) }
                    else { dec.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() }
                }
            }
            val o = dec.dequeueOutputBuffer(info, 2_000)
            if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val f = dec.outputFormat
                if (f.containsKey(MediaFormat.KEY_COLOR_RANGE)) cheio = f.getInteger(MediaFormat.KEY_COLOR_RANGE) == MediaFormat.COLOR_RANGE_FULL
                if (f.containsKey(MediaFormat.KEY_COLOR_STANDARD)) padrao709 = f.getInteger(MediaFormat.KEY_COLOR_STANDARD) != MediaFormat.COLOR_STANDARD_BT601_PAL && f.getInteger(MediaFormat.KEY_COLOR_STANDARD) != MediaFormat.COLOR_STANDARD_BT601_NTSC
                cores()
            } else if (o >= 0) {
                val fim = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                if (info.size > 0) {
                    ptsAtual = info.presentationTimeUs
                    if (ptsAtual >= t - 20_000) {
                        val img = dec.getOutputImage(o)
                        try { if (img == null || img.format != ImageFormat.YUV_420_888) throw IllegalStateException("formato de cor"); converter(img) } finally { img?.close() }
                        dec.releaseOutputBuffer(o, false)
                        ptsEscolhido = ptsAtual; cache = bmp; return bmp
                    }
                }
                dec.releaseOutputBuffer(o, false)
                if (fim) return cache // passou do fim do vídeo: repete o último quadro entregue
            }
        }
        throw IllegalStateException("decodificador parado")
    }

    /** YUV 4:2:0 -> ARGB já na escala e na rotação finais. Média de 4 amostras de luminância para não serrilhar ao reduzir. */
    private fun converter(img: Image) {
        val crop = img.cropRect; val cw = if (crop.width() > 0) crop.width() else img.width; val ch = if (crop.height() > 0) crop.height() else img.height
        val ox0 = crop.left; val oy0 = crop.top
        val pY = img.planes[0]; val pU = img.planes[1]; val pV = img.planes[2]
        val yb = pY.buffer; val ub = pU.buffer; val vb = pV.buffer
        val yrs = pY.rowStride; val yps = pY.pixelStride; val urs = pU.rowStride; val ups = pU.pixelStride; val vrs = pV.rowStride; val vps = pV.pixelStride
        val troca = rot == 90 || rot == 270
        for (x in 0 until dw) ax[x] = when (rot) { 0 -> x * cw / dw; 180 -> cw - 1 - x * cw / dw; 90 -> ch - 1 - x * ch / dw; else -> x * ch / dw }
        for (y in 0 until dh) ay[y] = when (rot) { 0 -> y * ch / dh; 180 -> ch - 1 - y * ch / dh; 90 -> y * cw / dh; else -> cw - 1 - y * cw / dh }
        val kx = (if (troca) cw.toFloat() / dh else cw.toFloat() / dw); val ky = (if (troca) ch.toFloat() / dw else ch.toFloat() / dh)
        val sx = max(1, (kx / 2).toInt()); val sy = max(1, (ky / 2).toInt())
        val mx = cw - 1; val my = ch - 1
        var k = 0
        for (y in 0 until dh) for (x in 0 until dw) {
            val a = if (troca) ay[y] else ax[x]; val b = if (troca) ax[x] else ay[y] // a = coluna de origem, b = linha de origem
            val a2 = min(a + sx, mx); val b2 = min(b + sy, my)
            val l = ((yb.get((b + oy0) * yrs + (a + ox0) * yps).toInt() and 0xff) + (yb.get((b + oy0) * yrs + (a2 + ox0) * yps).toInt() and 0xff) +
                (yb.get((b2 + oy0) * yrs + (a + ox0) * yps).toInt() and 0xff) + (yb.get((b2 + oy0) * yrs + (a2 + ox0) * yps).toInt() and 0xff)) shr 2
            val cx = (a + ox0) shr 1; val cy = (b + oy0) shr 1
            val u = (ub.get(cy * urs + cx * ups).toInt() and 0xff) - 128; val v = (vb.get(cy * vrs + cx * vps).toInt() and 0xff) - 128
            val c = (l - yoff) * ysc + 128
            val rr = (c + rv * v) shr 8; val gg = (c - gu * u - gv * v) shr 8; val bb = (c + bu * u) shr 8
            px[k++] = (0xff shl 24) or ((if (rr < 0) 0 else if (rr > 255) 255 else rr) shl 16) or ((if (gg < 0) 0 else if (gg > 255) 255 else gg) shl 8) or (if (bb < 0) 0 else if (bb > 255) 255 else bb)
        }
        bmp.setPixels(px, 0, dw, 0, 0, dw, dh)
    }

    fun fechar() { runCatching { dec.stop() }; runCatching { dec.release() }; runCatching { ex.release() }; cache = null; runCatching { bmp.recycle() } }
}

/** Empacota pacotes Opus (20 ms, 48 kHz, mono) em Ogg do jeito do ffmpeg: cabeçalhos, até 50 pacotes por página e a última página marcada como fim.
 *  O MediaMuxer do Android deixa o arquivo sem a marca de fim, e o WhatsApp pode recusar o áudio da figurinha por isso. */
object OggOpus {
    private const val PRE_SKIP = 312
    private val tabela = IntArray(256) { var r = it shl 24; repeat(8) { r = if (r and 0x80000000.toInt() != 0) (r shl 1) xor 0x04C11DB7 else r shl 1 }; r }
    private fun crc(d: ByteArray): Int { var c = 0; for (b in d) c = (c shl 8) xor tabela[((c ushr 24) xor (b.toInt() and 0xff)) and 0xff]; return c }
    private fun le(n: Long, bytes: Int) = ByteArray(bytes) { ((n shr (8 * it)) and 0xff).toByte() }

    private fun pagina(flags: Int, granulo: Long, serie: Int, seq: Int, pacotes: List<ByteArray>): ByteArray {
        val segs = ArrayList<Int>()
        for (p in pacotes) { var r = p.size; while (r >= 255) { segs.add(255); r -= 255 }; segs.add(r) }
        val corpo = java.io.ByteArrayOutputStream(); for (p in pacotes) corpo.write(p)
        val cab = java.io.ByteArrayOutputStream()
        cab.write("OggS".toByteArray()); cab.write(0); cab.write(flags); cab.write(le(granulo, 8)); cab.write(le(serie.toLong(), 4)); cab.write(le(seq.toLong(), 4))
        cab.write(ByteArray(4)); cab.write(segs.size); for (x in segs) cab.write(x)
        val todo = cab.toByteArray() + corpo.toByteArray()
        System.arraycopy(le(crc(todo).toLong(), 4), 0, todo, 22, 4)
        return todo
    }

    /** [amostras] = total de amostras de 48 kHz de áudio de verdade (sem o preenchimento do codificador). */
    fun montar(pacotes: List<ByteArray>, amostras: Int): ByteArray {
        val serie = 0x42436674; val saida = java.io.ByteArrayOutputStream(); var seq = 0
        val cabeca = "OpusHead".toByteArray() + byteArrayOf(1, 1) + le(PRE_SKIP.toLong(), 2) + le(48000, 4) + le(0, 2) + byteArrayOf(0)
        saida.write(pagina(2, 0, serie, seq++, listOf(cabeca)))
        val tags = "OpusTags".toByteArray() + le(7, 4) + "libopus".toByteArray() + le(0, 4)
        saida.write(pagina(0, 0, serie, seq++, listOf(tags)))
        val fimGranulo = amostras.toLong() + PRE_SKIP
        var i = 0
        while (i < pacotes.size) {
            val grupo = ArrayList<ByteArray>(); var segs = 0
            while (i < pacotes.size && grupo.size < 50) { val s = pacotes[i].size / 255 + 1; if (segs + s > 255) break; grupo.add(pacotes[i]); segs += s; i++ }
            val ultima = i >= pacotes.size
            val granulo = if (ultima) minOf(fimGranulo, i * 960L) else i * 960L
            saida.write(pagina(if (ultima) 4 else 0, granulo, serie, seq++, grupo))
        }
        return saida.toByteArray()
    }
}

/** Monta um WebP animado (loop infinito) a partir de WebPs estáticos do mesmo tamanho. */
object WebpAnimado {
    private fun le(n: Int, bytes: Int) = ByteArray(bytes) { ((n shr (8 * it)) and 0xff).toByte() }
    private fun chunk(tipo: String, dados: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream(); bos.write(tipo.toByteArray(Charsets.US_ASCII)); bos.write(le(dados.size, 4)); bos.write(dados); if (dados.size % 2 == 1) bos.write(0)
        return bos.toByteArray()
    }
    /** Chunks de imagem (ALPH, VP8, VP8L) de um WebP estático, ignorando o cabeçalho RIFF e o VP8X. */
    private fun imagem(w: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream(); var i = 12
        while (i + 8 <= w.size) {
            val tipo = String(w, i, 4, Charsets.US_ASCII)
            val tam = (w[i + 4].toInt() and 0xff) or ((w[i + 5].toInt() and 0xff) shl 8) or ((w[i + 6].toInt() and 0xff) shl 16) or ((w[i + 7].toInt() and 0xff) shl 24)
            val total = 8 + tam + (tam and 1)
            if (tipo == "ALPH" || tipo == "VP8 " || tipo == "VP8L") bos.write(w, i, min(total, w.size - i))
            i += total
        }
        return bos.toByteArray()
    }
    fun montar(quadros: List<ByteArray>, atrasoMs: Int, lado: Int = 512): ByteArray = montar(quadros, List(quadros.size) { atrasoMs }, lado)
    /** Cada quadro com o seu próprio tempo na tela (ms). */
    fun montar(quadros: List<ByteArray>, atrasos: List<Int>, lado: Int = 512): ByteArray {
        val corpo = ByteArrayOutputStream()
        // VP8X: animação (0x02) + alfa (0x10), tamanho da tela
        corpo.write(chunk("VP8X", byteArrayOf(0x12, 0, 0, 0) + le(lado - 1, 3) + le(lado - 1, 3)))
        corpo.write(chunk("ANIM", le(0, 4) + le(0, 2)))
        for ((i, q) in quadros.withIndex()) {
            val dados = le(0, 3) + le(0, 3) + le(lado - 1, 3) + le(lado - 1, 3) + le(atrasos[i], 3) + byteArrayOf(0x02) + imagem(q) // sem mistura, sem descarte
            corpo.write(chunk("ANMF", dados))
        }
        val c = corpo.toByteArray()
        return "RIFF".toByteArray() + le(4 + c.size, 4) + "WEBP".toByteArray() + c
    }
}
