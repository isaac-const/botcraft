package studio.botcraft.motor

import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import studio.botcraft.dados.EstadoBot
import studio.botcraft.dados.GrupoWa
import java.io.File

/** Fala com o Node por arquivos em filesDir/work (ver engine/assets/nodeapp/main.js). */
class MotorReal(private val ctx: Context, escopo: CoroutineScope, private val snapshot: () -> JSONObject, private val ligadoSalvo: (Boolean) -> Unit, ligadoInicial: Boolean) : Motor {
    private val work = File(ctx.filesDir, "work").also { it.mkdirs() }
    override val estado = MutableStateFlow(EstadoBot.DESCONECTADO)
    override val codigo = MutableStateFlow<String?>(null)
    override val qr = MutableStateFlow<String?>(null)
    override val numero = MutableStateFlow<String?>(null)
    override val conectado = MutableStateFlow(sessaoExiste())
    override val erro = MutableStateFlow<String?>(null)
    /** Últimos usos do bot: (quando em ms, comando, onde). */
    val usos = MutableStateFlow<List<Triple<Long, String, String>>>(emptyList())
    /** Grupos lidos pelo Node (work/grupos.json) e quando foi a última leitura (ms; 0 = nunca). */
    val grupos = MutableStateFlow<List<GrupoWa>>(emptyList())
    val gruposEm = MutableStateFlow(0L)
    val gruposErro = MutableStateFlow(false)
    private var gruposMod = 0L
    private var ligado = ligadoInicial
    private var pareando = false

    init {
        lerGrupos()
        File(work, "estado.json").delete() // estado de uma execução anterior; o Node escreve de novo ao subir
        if (conectado.value && ligado) { escreverCfg(); Servico.iniciar(ctx) }
        escopo.launch(Dispatchers.IO) {
            while (isActive) { ler(); delay(700) }
        }
    }

    private fun lerGrupos() {
        val f = File(work, "grupos.json"); if (!f.exists() || f.lastModified() == gruposMod) return
        gruposMod = f.lastModified()
        val j = runCatching { JSONObject(f.readText()) }.getOrNull() ?: return
        val a = j.optJSONArray("grupos") ?: return
        grupos.value = List(a.length()) { a.getJSONObject(it).let { o -> GrupoWa(o.getString("id"), o.optString("nome"), o.optInt("membros"), o.optBoolean("ativo")) } }
        gruposEm.value = j.optLong("t"); gruposErro.value = !j.isNull("erro")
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
        fun txt(k: String) = if (j.isNull(k)) null else j.optString(k).ifBlank { null }  // optString devolve "null" para JSON null
        codigo.value = txt("codigo"); qr.value = txt("qr"); numero.value = txt("numero"); erro.value = txt("erro")
        val reg = j.optBoolean("registrado")
        // Acabou de parear: já deixa o bot ligado, sem exigir outro toque.
        if (reg && pareando && estado.value == EstadoBot.CONECTADO) { pareando = false; ligar() }
        conectado.value = reg
        lerGrupos()
        j.optJSONArray("usos")?.let { a -> usos.value = List(a.length()) { a.getJSONObject(it).let { o -> Triple(o.getLong("t"), o.getString("k"), o.optString("onde")) } } }
    }

    override fun ligar() { ligado = true; ligadoSalvo(true); escreverCfg(); Servico.iniciar(ctx) }
    override fun pausar() { ligado = false; ligadoSalvo(false); escreverCfg() }
    override fun gerarCodigo(numeroComDdd: String) {
        erro.value = null; codigo.value = null; pareando = true
        escreverCfg(); Servico.iniciar(ctx)
        File(work, "pair.txt").writeText(numeroComDdd)
    }
    override fun gerarQr() {
        erro.value = null; codigo.value = null; qr.value = null; pareando = true
        escreverCfg(); Servico.iniciar(ctx)
        File(work, "qr.txt").writeText("1")
    }
    override fun desconectar() { grupos.value = emptyList(); gruposEm.value = 0; ligado = false; ligadoSalvo(false); escreverCfg(); File(work, "sair.txt").writeText("1") }
    override fun configMudou() = escreverCfg()

    /** Liga ou desliga o bot em um grupo. A tela muda na hora; o Node grava e confirma em grupos.json. */
    fun ligarGrupo(id: String, on: Boolean) {
        grupos.update { l -> l.map { if (it.id == id) it.copy(ativo = on) else it } }
        pedido("$id\t${if (on) 1 else 0}\n")
    }
    fun desligarTodosGrupos() { grupos.update { l -> l.map { it.copy(ativo = false) } }; pedido("*\t0\n") }
    fun atualizarGrupos() { File(work, "grupos-atualizar.txt").writeText("1") }
    private fun pedido(linha: String) {
        val n = System.nanoTime(); File(work, "set-$n.tmp").writeText(linha); File(work, "set-$n.tmp").renameTo(File(work, "set-$n.txt"))
    }
}
