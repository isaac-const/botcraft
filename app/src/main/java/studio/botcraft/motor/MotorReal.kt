package studio.botcraft.motor

import android.content.Context
import android.content.Intent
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
    /** Tela Prank: pessoas do grupo escolhido (grupo, lista; null = ainda carregando) e o resultado do último envio (id do pedido, erro; erro null = enviado). */
    val participantes = MutableStateFlow<Pair<String, List<studio.botcraft.dados.ParticipanteWa>>?>(null)
    val participantesErro = MutableStateFlow(false)
    val prankResultado = MutableStateFlow<Pair<String, String?>?>(null)
    /** Só em depuração: dados de exemplo, sem falar com o Node. */
    var demo = false
    private var partMod = 0L; private var resMod = 0L
    private var ligado = ligadoInicial
    private var pareando = false
    private var otimistaAte = 0L // logo depois de ligar, não deixa um estado antigo do arquivo desfazer o "conectando"

    init {
        lerGrupos()
        if (!Servico.node) File(work, "estado.json").delete() // estado de uma execução anterior; se o Node ainda roda neste processo, o estado dele vale
        if (conectado.value && ligado) { escreverCfg(); Servico.iniciar(ctx) }
        escopo.launch(Dispatchers.IO) {
            while (isActive) { ler(); delay(700) }
        }
    }

    private fun lerPrank() {
        File(work, "prank-participantes.json").takeIf { it.exists() && it.lastModified() != partMod }?.let { f ->
            partMod = f.lastModified()
            runCatching { JSONObject(f.readText()) }.getOrNull()?.let { j ->
                val a = j.optJSONArray("participantes")
                participantes.value = j.optString("grupo") to List(a?.length() ?: 0) { a!!.getJSONObject(it).let { o -> studio.botcraft.dados.ParticipanteWa(o.getString("jid"), o.optString("nome"), o.optBoolean("admin"), o.optString("numero")) } }
                participantesErro.value = !j.isNull("erro") && j.optString("erro").isNotEmpty()
            }
        }
        File(work, "prank-resultado.json").takeIf { it.exists() && it.lastModified() != resMod }?.let { f ->
            resMod = f.lastModified()
            runCatching { JSONObject(f.readText()) }.getOrNull()?.let { j -> prankResultado.value = j.optString("id") to (if (j.optBoolean("ok")) null else j.optString("erro").ifBlank { "erro" }) }
        }
    }
    /** Pede ao Node as pessoas de um grupo. */
    fun pedirParticipantes(grupo: String) { if (demo) return; participantes.value = null; participantesErro.value = false; File(work, "prank-grupo.txt").writeText(grupo) }
    /** Manda a citação falsa. Devolve o id do pedido; o resultado chega em [prankResultado]. */
    fun enviarPrank(chatId: String, vitima: String, falsa: String, resposta: String): String {
        val id = System.nanoTime().toString(); prankResultado.value = null
        if (demo) { prankResultado.value = id to null; return id }
        val j = JSONObject().put("id", id).put("chatId", chatId).put("victimJid", vitima).put("fakeText", falsa).put("replyText", resposta)
        File(work, "prank-enviar.tmp").writeText(j.toString()); File(work, "prank-enviar.tmp").renameTo(File(work, "prank-enviar.json"))
        return id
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
        val j = snapshot().put("ligado", ligado).put("logDir", ctx.getExternalFilesDir(null)?.path)
        File(work, "cfg.tmp").writeText(j.toString()); File(work, "cfg.tmp").renameTo(File(work, "cfg.json"))
    }

    private fun ler() {
        val f = File(work, "estado.json"); if (!f.exists()) return
        val j = runCatching { JSONObject(f.readText()) }.getOrNull() ?: return
        val novo = runCatching { EstadoBot.valueOf(j.getString("estado").uppercase()) }.getOrDefault(EstadoBot.DESCONECTADO)
        if (!(System.currentTimeMillis() < otimistaAte && novo == EstadoBot.DESCONECTADO)) estado.value = novo
        fun txt(k: String) = if (j.isNull(k)) null else j.optString(k).ifBlank { null }  // optString devolve "null" para JSON null
        codigo.value = txt("codigo"); qr.value = txt("qr"); numero.value = txt("numero"); erro.value = txt("erro")
        val reg = j.optBoolean("registrado")
        // Acabou de parear: já deixa o bot ligado, sem exigir outro toque.
        if (reg && pareando && estado.value == EstadoBot.CONECTADO) { pareando = false; ligar() }
        conectado.value = reg
        lerGrupos(); lerPrank()
        j.optJSONArray("usos")?.let { a -> usos.value = List(a.length()) { a.getJSONObject(it).let { o -> Triple(o.getLong("t"), o.getString("k"), o.optString("onde")) } } }
    }

    override fun ligar() { ligado = true; ligadoSalvo(true); escreverCfg(); otimistaAte = System.currentTimeMillis() + 4000; if (estado.value != EstadoBot.CONECTADO) estado.value = EstadoBot.CONECTANDO; Servico.iniciar(ctx) }
    override fun pausar() { ligado = false; ligadoSalvo(false); escreverCfg(); Servico.semGraca() }
    override fun reiniciar() {
        escreverCfg()
        ctx.startActivity(Intent(ctx, Reinicio::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("pid", android.os.Process.myPid()))
    }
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
    override fun desconectar() { grupos.value = emptyList(); gruposEm.value = 0; ligado = false; pareando = false; ligadoSalvo(false); escreverCfg(); File(work, "sair.txt").writeText("1"); Servico.parar(ctx) }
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
