package studio.botcraft

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import studio.botcraft.dados.*
import studio.botcraft.motor.Motor
import studio.botcraft.ui.tx
import studio.botcraft.ui.txl
import studio.botcraft.motor.MotorReal
import org.json.JSONArray
import org.json.JSONObject

/** Estado do app inteiro. Tudo que o usuário muda é gravado na hora. */
class Loja(app: Application) : AndroidViewModel(app) {
    val arm = Armazem(app)
    val cfg = MutableStateFlow(arm.config())
    val bot = MutableStateFlow(arm.bot())
    val pacotes = MutableStateFlow(arm.comandos())
    val ciente = MutableStateFlow(arm.ciente)
    val bateriaOk = MutableStateFlow(arm.bateriaOk)
    val prefixo = MutableStateFlow(arm.prefixo)
    val abertura = MutableStateFlow(arm.abertura)
    val secoes = MutableStateFlow(carregarSecoes())
    val vistoCmds = MutableStateFlow(arm.flag("cmds"))
    val vistoMenu = MutableStateFlow(arm.flag("menu"))
    val idiomaApp = MutableStateFlow(arm.idiomaApp)
    val idiomaBot = MutableStateFlow(arm.idiomaBot)
    /** Versão nova achada nos releases do GitHub (guardada, para o cartão aparecer logo ao abrir). */
    val nova = MutableStateFlow(Nova.de(arm.novaVersao))
    val ignorada = MutableStateFlow(arm.versaoIgnorada)
    val verificando = MutableStateFlow(false)
    /** Instala a atualização por dentro do app (baixa o APK e entrega ao instalador do Android). */
    val atualizador = studio.botcraft.dados.Atualizador(app)
    val avisoAtu = MutableStateFlow(arm.avisarAtualizacao)
    /** Tela que uma notificação pediu para abrir (ex.: "novidades"); a tela principal consome e zera. */
    val abrirTela = MutableStateFlow<String?>(null)
    fun mudarAvisoAtu(v: Boolean) { avisoAtu.value = v; arm.avisarAtualizacao = v; studio.botcraft.dados.AvisoAtualizacao.agendar(getApplication(), v) }
    init { viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) { atualizador.limparAntigos(BuildConfig.VERSION_NAME); studio.botcraft.dados.AvisoAtualizacao.agendar(app, arm.avisarAtualizacao) } }
    /** Histórico de versões para a tela Novidades: o que está guardado aparece na hora e a internet atualiza. */
    val historico = MutableStateFlow(studio.botcraft.dados.Versao.lista(arm.historico))
    val carregandoHistorico = MutableStateFlow(false)
    val erroHistorico = MutableStateFlow(false)
    fun carregarHistorico() {
        if (carregandoHistorico.value || real.demo) return
        carregandoHistorico.value = true; erroHistorico.value = false
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try { val l = Atualizacao.listar(); if (l.isNotEmpty()) { historico.value = l; arm.historico = studio.botcraft.dados.Versao.json(l) } }
            catch (e: Exception) { erroHistorico.value = true }
            carregandoHistorico.value = false
        }
    }
    /** Resultado da última verificação: "atual", "nova" ou "erro" (null = ainda não verificou nesta sessão). */
    val resultadoVerif = MutableStateFlow<String?>(null)

    // Depois de todo o estado acima: o motor lê a configuração já na inicialização (sessão conectada e bot ligado).
    val real = MotorReal(app, viewModelScope, { snapshot() }, { arm.ligado = it }, arm.ligado)
    var motor: Motor = real
    fun visitou(k: String) { if (k == "cmds" && !vistoCmds.value) { vistoCmds.value = true; arm.flag(k, true) }; if (k == "menu" && !vistoMenu.value) { vistoMenu.value = true; arm.flag(k, true) } }

    private fun carregarSecoes(nomeDe: (String) -> String = { it }): List<Secao> {
        val ordem = arm.ordemMenu(); val nomes = arm.nomesMenu()
        val base = Catalogo.pacotes.filter { !it.futuro }.map { it.id }
        val ids = ordem?.map { it.first }?.filter { it in base }.orEmpty().let { it + base.filter { b -> b !in it } }
        return ids.map { id -> Secao(id, nomes[id] ?: "", ordem?.firstOrNull { it.first == id }?.second ?: true) }
    }

    /** Configuração que o motor lê (prefixo, silêncio, limite e os comandos). */
    /** Texto do !menu: o mesmo que a prévia mostra (só comandos ligados e que já funcionam). */
    fun textoMenu(): String {
        val pre = prefixo.value
        val ctx = getApplication<Application>(); val lg = Idiomas.efetivoBot(ctx)
        val sb = StringBuilder(abertura.value ?: txl(ctx, lg, "menu.padrao"))
        secoes.value.filter { it.vis }.forEach { s ->
            val cs = pacotes.value.firstOrNull { it.id == s.id }?.cmds?.filter { it.on && it.k in Catalogo.implementados }.orEmpty()
            if (cs.isNotEmpty()) {
                sb.append("\n\n*").append(s.nome.ifBlank { txl(ctx, lg, "pk.${s.id}") }).append("*")
                cs.forEach { sb.append("\n`").append(pre).append(apelidoNoIdioma(it, lg)).append("` - ").append(txl(ctx, lg, "m.${it.k}")) }
            }
        }
        return sb.append("\n\n").append(txl(ctx, lg, "menu.chamar")).append("\n\n").append(txl(ctx, lg, "menu.rodape")).append("\n").append(Atualizacao.LINK_REPO).toString()
    }
    /** Apelido que o menu mostra: o do idioma do bot, a não ser que o usuário tenha mudado os apelidos do comando. */
    private fun apelidoNoIdioma(c: Comando, lg: String): String {
        if (c.aliases != Catalogo.padrao(c.k)) return c.aliases.first()
        val t = txl(getApplication(), lg, "an.${c.k}")
        return if (t == "an.${c.k}") c.aliases.first() else t.substringBefore(',').trim()
    }
    /** Há versão nova (maior que a instalada) e o usuário não a ignorou. */
    fun novaVisivel(n: Nova?, ign: String?) = n != null && Atualizacao.maisNova(n.versao, BuildConfig.VERSION_NAME) && ign != n.versao
    fun ignorarNova() { nova.value?.let { ignorada.value = it.versao; arm.versaoIgnorada = it.versao } }
    /** Verifica uma vez por dia (ao abrir o app). [manual] ignora o intervalo e mostra o resultado nos Ajustes. */
    fun verificarAtualizacao(manual: Boolean) {
        if (real.demo || verificando.value) return
        if (!manual && System.currentTimeMillis() - arm.ultimaVerificacao < 20 * 3_600_000L) return
        verificando.value = true
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val n = Atualizacao.buscar()
                arm.ultimaVerificacao = System.currentTimeMillis()
                arm.novaVersao = n?.json(); nova.value = n
                if (manual) { resultadoVerif.value = if (novaVisivel(n, null)) "nova" else "atual"; if (novaVisivel(n, null)) { ignorada.value = null; arm.versaoIgnorada = null } }
            } catch (e: Exception) { if (manual) resultadoVerif.value = "erro" }
            verificando.value = false
        }
    }
    fun mudarIdiomaApp(cod: String) { Idiomas.definirApp(getApplication(), cod); idiomaApp.value = cod; motor.configMudou() }
    fun mudarIdiomaBot(cod: String) { Idiomas.definirBot(getApplication(), cod); idiomaBot.value = cod; motor.configMudou() }

    fun snapshot(): JSONObject {
        val b = bot.value
        return JSONObject().put("prefixo", prefixo.value).put("silencio", b.silencio).put("de", b.de).put("ate", b.ate).put("menu", textoMenu()).put("idioma", Idiomas.efetivoBot(getApplication()))
            .put("comandos", JSONArray().also { a -> pacotes.value.flatMap { it.cmds }.forEach { c -> a.put(JSONObject().put("k", c.k).put("on", c.on).put("admin", c.admin).put("aliases", JSONArray(c.aliases))) } })
    }
    fun mudarCfg(f: (Config) -> Config) { cfg.update(f); arm.salvar(cfg.value) }
    fun mudarBot(f: (BotCfg) -> BotCfg) { bot.update(f); arm.salvar(bot.value); motor.configMudou() }
    fun ciente() { ciente.value = true; arm.ciente = true }
    fun bateriaResolvida(ok: Boolean) { bateriaOk.value = ok; arm.bateriaOk = ok }
    fun prefixo(v: String) { prefixo.value = v; arm.prefixo = v; motor.configMudou() }
    fun abertura(v: String?) { abertura.value = v; arm.abertura = v; motor.configMudou() }

    fun ligarComando(k: String, on: Boolean) = editar { c -> if (c.k == k) c.copy(on = on) else c }
    fun ligarPacote(id: String, on: Boolean) { pacotes.update { l -> l.map { p -> if (id == "todos" || p.id == id) p.copy(cmds = p.cmds.map { it.copy(on = on) }) else p } }; salvarCmds() }
    fun editar(f: (Comando) -> Comando) { pacotes.update { l -> l.map { p -> p.copy(cmds = p.cmds.map(f)) } }; salvarCmds() }
    private fun salvarCmds() { arm.salvarComandos(pacotes.value); motor.configMudou() }

    fun secoes(nova: List<Secao>) { secoes.value = nova; arm.salvarMenu(nova); motor.configMudou() }
    fun restaurarMenu() { secoes(carregarSecoes().let { Catalogo.pacotes.filter { p -> !p.futuro }.map { p -> Secao(p.id, "") } }); abertura(null); prefixo("!") }

    fun apagarTudo() { motor.desconectar(); arm.limparTudo(); cfg.value = Config(); bot.value = BotCfg(); pacotes.value = arm.comandos(); ciente.value = false; bateriaOk.value = false; prefixo.value = "!"; abertura.value = null; secoes.value = carregarSecoes() }
}
