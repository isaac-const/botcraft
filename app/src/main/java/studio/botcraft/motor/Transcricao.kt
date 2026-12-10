package studio.botcraft.motor

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import org.json.JSONObject
import org.vosk.LibVosk
import org.vosk.LogLevel
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

/** !t: transcreve um áudio no próprio celular com o Vosk (modelo pequeno em português, baixado na primeira vez). */
class Transcricao(private val dir: File) {
    private val pastaModelo = File(dir.parentFile, "vosk-pt")
    private val marcador = File(dir, "vosk-pronto")

    /** Chamado ao subir o motor: deixa o aviso de "modelo pronto" em dia para o Node saber se vai demorar. */
    fun marcar() { if (File(pastaModelo, "am/final.mdl").exists()) marcador.writeText("1") else marcador.delete() }

    fun processar(f: File) {
        val id = f.nameWithoutExtension; val out = File(dir, "out")
        try {
            val texto = transcrever(f)
            File(out, "$id.txt.tmp").apply { writeText(texto); renameTo(File(out, "$id.txt")) }
        } catch (t: Throwable) {
            File(out, "$id.err.tmp").apply { writeText((t.message ?: t.javaClass.simpleName).take(120)); renameTo(File(out, "$id.err")) }
        } finally { f.delete() }
    }

    private fun transcrever(f: File): String {
        val pcm = decodificar(f, 300_000) ?: throw IllegalStateException("sem áudio")
        val modelo = carregarModelo()
        val rec = Recognizer(modelo, 16000f)
        val partes = ArrayList<String>()
        try {
            val buf = ByteArray(8000); var i = 0
            while (i < pcm.size) {
                val n = minOf(4000, pcm.size - i)
                for (j in 0 until n) { val v = pcm[i + j].toInt(); buf[2 * j] = (v and 0xff).toByte(); buf[2 * j + 1] = (v shr 8).toByte() }
                if (rec.acceptWaveForm(buf, n * 2)) JSONObject(rec.result).optString("text").takeIf { it.isNotBlank() }?.let(partes::add)
                i += n
            }
            JSONObject(rec.finalResult).optString("text").takeIf { it.isNotBlank() }?.let(partes::add)
        } finally { rec.close() }
        val t = partes.joinToString(" ").trim()
        return if (t.isEmpty()) "" else t.replaceFirstChar { it.uppercase() } + "."
    }

    @Synchronized private fun carregarModelo(): Model {
        modeloCache?.let { return it }
        if (!File(pastaModelo, "am/final.mdl").exists()) baixarModelo()
        LibVosk.setLogLevel(LogLevel.WARNINGS)
        return Model(pastaModelo.path).also { modeloCache = it; marcar() }
    }

    private fun baixarModelo() {
        val zip = File(dir.parentFile, "vosk.zip.part"); val tmp = File(dir.parentFile, "vosk-pt.tmp")
        tmp.deleteRecursively()
        val c = URL(URL_MODELO).openConnection() as HttpURLConnection
        c.connectTimeout = 20_000; c.readTimeout = 30_000
        c.inputStream.use { i -> zip.outputStream().use { o -> i.copyTo(o) } }
        ZipInputStream(zip.inputStream()).use { z ->
            var e = z.nextEntry
            while (e != null) {
                val rel = e.name.substringAfter('/') // tira a pasta raiz do zip
                if (rel.isNotEmpty() && !rel.contains("..")) {
                    val alvo = File(tmp, rel)
                    if (e.isDirectory) alvo.mkdirs() else { alvo.parentFile?.mkdirs(); alvo.outputStream().use { z.copyTo(it) } }
                }
                e = z.nextEntry
            }
        }
        zip.delete(); pastaModelo.deleteRecursively()
        if (!tmp.renameTo(pastaModelo)) throw IllegalStateException("não consegui guardar o modelo de voz")
    }

    /** PCM mono 16 kHz do começo do arquivo (até [maxMs]); null se não há trilha de áudio. */
    private fun decodificar(src: File, maxMs: Long): ShortArray? {
        val ex = MediaExtractor().apply { setDataSource(src.path) }
        val idx = (0 until ex.trackCount).firstOrNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true } ?: run { ex.release(); return null }
        ex.selectTrack(idx)
        val fmt = ex.getTrackFormat(idx)
        val dec = MediaCodec.createDecoderByType(fmt.getString(MediaFormat.KEY_MIME)!!); dec.configure(fmt, null, null, 0); dec.start()
        val limiteUs = maxMs * 1000
        var saida = ShortArray(16000 * 30); var n = 0
        var taxa = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE); var canais = fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var entradaFim = false; var fim = false; val info = MediaCodec.BufferInfo()
        var acum = 0.0; var ultimo = 0f
        try {
            while (!fim) {
                if (!entradaFim) {
                    val i = dec.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val b = dec.getInputBuffer(i)!!; val t = ex.readSampleData(b, 0)
                        if (t < 0 || ex.sampleTime > limiteUs) { entradaFim = true; dec.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM) }
                        else { dec.queueInputBuffer(i, 0, t, ex.sampleTime, 0); ex.advance() }
                    }
                }
                val o = dec.dequeueOutputBuffer(info, 10_000)
                when {
                    o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { val f = dec.outputFormat; taxa = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); canais = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }
                    o >= 0 -> {
                        val b = dec.getOutputBuffer(o)!!.order(ByteOrder.nativeOrder()); b.position(info.offset); b.limit(info.offset + info.size)
                        val sh = b.asShortBuffer(); val quadros = sh.remaining() / canais; val passo = taxa / 16000.0
                        for (q in 0 until quadros) {
                            var soma = 0; for (ch in 0 until canais) soma += sh.get(q * canais + ch)
                            val v = soma / canais.toFloat()
                            while (acum < 1.0) { // reamostragem linear para 16 kHz
                                if (n == saida.size) saida = saida.copyOf(saida.size * 2)
                                saida[n++] = (ultimo + (v - ultimo) * acum.toFloat()).toInt().toShort(); acum += passo
                            }
                            acum -= 1.0; ultimo = v
                        }
                        dec.releaseOutputBuffer(o, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) fim = true
                    }
                }
            }
        } finally { runCatching { dec.stop() }; dec.release(); ex.release() }
        return saida.copyOf(n)
    }

    companion object {
        const val URL_MODELO = "https://alphacephei.com/vosk/models/vosk-model-small-pt-0.3.zip"
        @Volatile private var modeloCache: Model? = null
    }
}
