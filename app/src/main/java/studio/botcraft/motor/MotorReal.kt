package studio.botcraft.motor

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import studio.botcraft.dados.EstadoBot
import java.io.File

/** Fala com o Node por arquivos em filesDir/work (ver engine/assets/nodeapp/main.js). */
class MotorReal(private val ctx: Context, escopo: CoroutineScope, private val snapshot: () -> JSONObject, private val ligadoSalvo: (Boolean) -> Unit, ligadoInicial: Boolean) : Motor {
    private val work = File(ctx.filesDir, "work").also { it.mkdirs() }
    override val estado = MutableStateFlow(EstadoBot.DESCONECTADO)
    override val codigo = MutableStateFlow<String?>(null)
    override val numero = MutableStateFlow<String?>(null)
    override val conectado = MutableStateFlow(sessaoExiste())
    override val erro = MutableStateFlow<String?>(null)
    /** Últimos usos do bot: (quando em ms, comando, onde). */
    val usos = MutableStateFlow<List<Triple<Long, String, String>>>(emptyList())
    private var ligado = ligadoInicial

    init {
        if (conectado.value && ligado) { escreverCfg(); Servico.iniciar(ctx) }
        escopo.launch(Dispatchers.IO) {
            while (isActive) { ler(); delay(700) }
        }
    }

    private fun sessaoExiste() = runCatching { File(ctx.filesDir, "auth/creds.json").readText().contains("\"registered\":true") }.getOrDefault(false)

    private fun escreverCfg() {
        val j = snapshot().put("ligado", ligado)
        File(work, "cfg.tmp").writeText(j.toString()); File(work, "cfg.tmp").renameTo(File(work, "cfg.json"))
    }

    private fun ler() {
        val f = File(work, "estado.json"); if (!f.exists()) return
        val j = runCatching { JSONObject(f.readText()) }.getOrNull() ?: return
        estado.value = runCatching { EstadoBot.valueOf(j.getString("estado").uppercase()) }.getOrDefault(EstadoBot.DESCONECTADO)
        codigo.value = j.optString("codigo").ifBlank { null }
        numero.value = j.optString("numero").ifBlank { null }
        erro.value = j.optString("erro").ifBlank { null }
        conectado.value = j.optBoolean("registrado")
        j.optJSONArray("usos")?.let { a -> usos.value = List(a.length()) { a.getJSONObject(it).let { o -> Triple(o.getLong("t"), o.getString("k"), o.optString("onde")) } } }
    }

    override fun ligar() { ligado = true; ligadoSalvo(true); escreverCfg(); Servico.iniciar(ctx) }
    override fun pausar() { ligado = false; ligadoSalvo(false); escreverCfg() }
    override fun gerarCodigo(numeroComDdd: String) {
        erro.value = null; codigo.value = null
        escreverCfg(); Servico.iniciar(ctx)
        File(work, "pair.txt").writeText(numeroComDdd)
    }
    override fun desconectar() { ligado = false; ligadoSalvo(false); escreverCfg(); File(work, "sair.txt").writeText("1") }
    override fun configMudou() = escreverCfg()
}
