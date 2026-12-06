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
        const val MAX_MS = 10_000L
        // (qualidade WebP, quadros por segundo, duração máxima em ms): tenta o melhor primeiro e vai reduzindo até caber.
        val ESCADA = listOf(Triple(45, 10, 10_000L), Triple(35, 8, 10_000L), Triple(28, 6, 8_000L), Triple(20, 5, 6_000L), Triple(12, 4, 5_000L))
    }

    fun processar(f: File) {
        val id = f.nameWithoutExtension
        val fit = when (f.extension) { "fsa" -> "fill"; "csa" -> "cover"; else -> "contain" }
        val out = File(dir, "out")
        try {
            val r = MediaMetadataRetriever().apply { setDataSource(f.path) }
            val total = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            if (total <= 0) throw IllegalStateException("sem duração")
            var webp = ByteArray(0); var dur = 0L
            for ((q, fps, teto) in ESCADA) {
                val ms = min(total, teto); val passo = 1000 / fps; val n = max(1, ceil(ms / passo.toDouble()).toInt())
                webp = montar(r, fit, q, n, passo); dur = n * passo.toLong()
                if (webp.size <= LIMITE_BYTES) break
            }
            r.release()
            val ogg = File(out, "$id.ogg.tmp")
            val temAudio = runCatching { audioOgg(f, dur, ogg) }.getOrDefault(false)
            File(out, "$id.webp.tmp").apply { writeBytes(webp); renameTo(File(out, "$id.webp")) }
            if (temAudio) ogg.renameTo(File(out, "$id.ogg")) else ogg.delete()
            gravarFim(out, id, """{"ok":true,"audio":$temAudio,"s":${max(1, (dur / 1000.0).roundToInt())}}""")
        } catch (t: Throwable) {
            gravarFim(out, id, """{"ok":false,"erro":"${(t.message ?: t.javaClass.simpleName).replace('"', '\'').take(80)}"}""")
        }
    }

    private fun gravarFim(out: File, id: String, json: String) {
        File(out, "$id.fim.tmp").apply { writeText(json); renameTo(File(out, "$id.fim")) }
    }

    // ---------- quadros ----------
    private fun montar(r: MediaMetadataRetriever, fit: String, q: Int, n: Int, passoMs: Int): ByteArray {
        var w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)!!.toInt()
        var h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)!!.toInt()
        val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        if (rot == 90 || rot == 270) { val t = w; w = h; h = t }
        val k = if (fit == "cover") 512f / min(w, h) else 512f / max(w, h)
        val dw = if (fit == "fill") 512 else max(2, (w * k).roundToInt()); val dh = if (fit == "fill") 512 else max(2, (h * k).roundToInt())
        val quadros = ArrayList<ByteArray>(n)
        val tela = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888); val c = Canvas(tela); val pa = Paint(Paint.FILTER_BITMAP_FLAG)
        for (i in 0 until n) {
            val src = r.getScaledFrameAtTime(i * passoMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST, dw, dh) ?: continue
            tela.eraseColor(Color.TRANSPARENT)
            // O retriever pode devolver outro tamanho que o pedido: o destino sai das medidas reais do quadro.
            if (fit == "fill") c.drawBitmap(src, null, RectF(0f, 0f, 512f, 512f), pa)
            else {
                val kk = if (fit == "cover") 512f / min(src.width, src.height) else 512f / max(src.width, src.height)
                val ww = src.width * kk; val hh = src.height * kk
                c.drawBitmap(src, null, RectF((512 - ww) / 2, (512 - hh) / 2, (512 + ww) / 2, (512 + hh) / 2), pa)
            }
            src.recycle()
            val bos = ByteArrayOutputStream(24_000)
            tela.compress(Bitmap.CompressFormat.WEBP_LOSSY, q, bos)
            quadros.add(bos.toByteArray())
        }
        tela.recycle()
        if (quadros.isEmpty()) throw IllegalStateException("sem quadros")
        return WebpAnimado.montar(quadros, passoMs)
    }

    // ---------- áudio ----------
    /** Decodifica a trilha de áudio, converte para mono 48 kHz com exatamente [durMs] e grava Opus em Ogg. false = vídeo sem som. */
    private fun audioOgg(src: File, durMs: Long, saida: File): Boolean {
        val pcm = decodificar(src, durMs) ?: return false
        val alvo = (durMs * 48).toInt()
        val fixo = pcm.copyOf(alvo) // corta ou completa com silêncio
        val fmt = MediaFormat.createAudioFormat("audio/opus", 48000, 1).apply { setInteger(MediaFormat.KEY_BIT_RATE, 32000) }
        val enc = MediaCodec.createEncoderByType("audio/opus"); enc.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE); enc.start()
        val mux = MediaMuxer(saida.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG)
        var faixa = -1; var pos = 0; var entradaFim = false; var fim = false; val info = MediaCodec.BufferInfo()
        var csd: ByteBuffer? = null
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
                val o = enc.dequeueOutputBuffer(info, 10_000)
                when {
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { faixa = mux.addTrack(enc.outputFormat); mux.start() }
                    o >= 0 -> {
                        val b = enc.getOutputBuffer(o)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && faixa >= 0) { b.position(info.offset); b.limit(info.offset + info.size); mux.writeSampleData(faixa, b, info) }
                        enc.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fim = true
                    }
                }
            }
        } finally {
            runCatching { enc.stop() }; enc.release()
            runCatching { if (faixa >= 0) mux.stop() }; mux.release()
        }
        return faixa >= 0 && saida.length() > 0
    }

    /** PCM mono 48 kHz do começo do vídeo (até [durMs]); null se não há trilha de áudio. */
    private fun decodificar(src: File, durMs: Long): ShortArray? {
        val ex = MediaExtractor().apply { setDataSource(src.path) }
        val idx = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: run { ex.release(); return null }
        ex.selectTrack(idx)
        val fmt = ex.getTrackFormat(idx)
        val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!); dec.configure(fmt, null, null, 0); dec.start()
        val limiteUs = durMs * 1000
        val saida = ArrayList<Short>(); var taxa = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var canais = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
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
                val o = dec.dequeueOutputBuffer(info, 10_000)
                when {
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { val f = dec.outputFormat; taxa = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); canais = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                    o >= 0 -> {
                        val b = dec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); b.position(info.offset); b.limit(info.offset + info.size)
                        val sh = b.asShortBuffer(); val quadros = sh.remaining() / canais; val passo = taxa / 48000.0
                        for (q in 0 until quadros) {
                            var soma = 0; for (ch in 0 until canais) soma += sh.get(q * canais + ch)
                            val v = soma / canais.toFloat()
                            // gera amostras de 48 kHz enquanto a posição de entrada acumulada cobre o passo
                            while (acum < 1.0) { saida.add((ultimo + (v - ultimo) * acum.toFloat()).toInt().toShort()); acum += passo }
                            acum -= 1.0; ultimo = v
                        }
                        dec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fim = true
                    }
                }
            }
        } finally { runCatching { dec.stop() }; dec.release(); ex.release() }
        return saida.toShortArray()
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
    fun montar(quadros: List<ByteArray>, atrasoMs: Int, lado: Int = 512): ByteArray {
        val corpo = ByteArrayOutputStream()
        // VP8X: animação (0x02) + alfa (0x10), tamanho da tela
        corpo.write(chunk("VP8X", byteArrayOf(0x12, 0, 0, 0) + le(lado - 1, 3) + le(lado - 1, 3)))
        corpo.write(chunk("ANIM", le(0, 4) + le(0, 2)))
        for (q in quadros) {
            val dados = le(0, 3) + le(0, 3) + le(lado - 1, 3) + le(lado - 1, 3) + le(atrasoMs, 3) + byteArrayOf(0x02) + imagem(q) // sem mistura, sem descarte
            corpo.write(chunk("ANMF", dados))
        }
        val c = corpo.toByteArray()
        return "RIFF".toByteArray() + le(4 + c.size, 4) + "WEBP".toByteArray() + c
    }
}
