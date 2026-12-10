package studio.botcraft.motor

/** Ponte para o whisper.cpp (libbotcraftwhisper.so). Um contexto por modelo carregado. */
class Whisper(caminhoModelo: String) : AutoCloseable {
    private val h: Long
    init { System.loadLibrary("botcraftwhisper"); h = abrir(caminhoModelo); require(h != 0L) { "modelo de voz inválido" } }
    private external fun abrir(caminho: String): Long
    private external fun fechar(h: Long)
    private external fun transcrever(h: Long, pcm: FloatArray, threads: Int, idioma: String): String?
    fun transcrever(pcm: FloatArray, threads: Int = 4, idioma: String = "pt"): String = transcrever(h, pcm, threads, idioma) ?: throw IllegalStateException("falha ao transcrever")
    override fun close() = fechar(h)
}
