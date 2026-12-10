package studio.botcraft.dados

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Guarda a configuração no aparelho (SharedPreferences, em JSON). A sessão do WhatsApp fica em outra pasta. */
class Armazem(ctx: Context) {
    private val p = ctx.getSharedPreferences("botcraft", Context.MODE_PRIVATE)

    var ciente: Boolean get() = p.getBoolean("ciente", false); set(v) = p.edit().putBoolean("ciente", v).apply()
    var bateriaOk: Boolean get() = p.getBoolean("bateriaOk", false); set(v) = p.edit().putBoolean("bateriaOk", v).apply()
    var prefixo: String get() = p.getString("prefixo", "!")!!; set(v) = p.edit().putString("prefixo", v).apply()
    var abertura: String? get() = p.getString("abertura", null); set(v) = p.edit().putString("abertura", v).apply()
    var conectouAlgumaVez: Boolean get() = p.getBoolean("conectou", false); set(v) = p.edit().putBoolean("conectou", v).apply()
    var ligado: Boolean get() = p.getBoolean("ligado", false); set(v) = p.edit().putBoolean("ligado", v).apply()
    var idiomaApp: String get() = p.getString("idiomaApp", "auto")!!; set(v) = p.edit().putString("idiomaApp", v).apply()
    var idiomaBot: String get() = p.getString("idiomaBot", "auto")!!; set(v) = p.edit().putString("idiomaBot", v).apply()

    var ultimaVerificacao: Long get() = p.getLong("verif", 0L); set(v) = p.edit().putLong("verif", v).apply()
    var novaVersao: String? get() = p.getString("nova", null); set(v) = p.edit().putString("nova", v).apply()
    /** Histórico de releases (JSON), guardado para a tela Novidades abrir na hora e funcionar sem internet. */
    var historico: String? get() = p.getString("historico", null); set(v) = p.edit().putString("historico", v).apply()
    /** Avisar por notificação quando sair versão nova (verificação diária em segundo plano). */
    var avisarAtualizacao: Boolean get() = p.getBoolean("avisarAtu", true); set(v) = p.edit().putBoolean("avisarAtu", v).apply()
    /** Última versão sobre a qual já avisamos, para não repetir a notificação. */
    var versaoAvisada: String? get() = p.getString("avisada", null); set(v) = p.edit().putString("avisada", v).apply()
    var versaoIgnorada: String? get() = p.getString("ignorada", null); set(v) = p.edit().putString("ignorada", v).apply()

    fun flag(k: String) = p.getBoolean("f_$k", false)
    fun flag(k: String, v: Boolean) = p.edit().putBoolean("f_$k", v).apply()

    fun config(): Config = runCatching {
        val j = JSONObject(p.getString("cfg", "{}")!!)
        Config(TemaModo.valueOf(j.optString("tema", "SISTEMA")), Acento.valueOf(j.optString("acento", "COBALTO")), j.optString("texto", "m"),
            j.optBoolean("compacta"), j.optBoolean("grade"), j.optBoolean("reduzirMov"), j.optBoolean("blocoChecklist", true), j.optBoolean("blocoRecentes", true))
    }.getOrDefault(Config())
    fun salvar(c: Config) = p.edit().putString("cfg", JSONObject().put("tema", c.tema.name).put("acento", c.acento.name).put("texto", c.texto)
        .put("compacta", c.compacta).put("grade", c.grade).put("reduzirMov", c.reduzirMov).put("blocoChecklist", c.blocoChecklist).put("blocoRecentes", c.blocoRecentes).toString()).apply()

    fun bot(): BotCfg = runCatching {
        val j = JSONObject(p.getString("bot", "{}")!!)
        BotCfg(j.optBoolean("silencio"), j.optString("de", "22:00"), j.optString("ate", "07:00"), j.optInt("limite"), j.optBoolean("notif", true))
    }.getOrDefault(BotCfg())
    fun salvar(b: BotCfg) = p.edit().putString("bot", JSONObject().put("silencio", b.silencio).put("de", b.de).put("ate", b.ate).put("limite", b.limite).put("notif", b.notif).toString()).apply()

    /** Comandos: só o que o usuário mudou (ligado e apelidos) por cima do catálogo. */
    fun comandos(): List<Pacote> {
        val j = runCatching { JSONObject(p.getString("cmds", "{}")!!) }.getOrDefault(JSONObject())
        return Catalogo.pacotes.map { pk -> pk.copy(cmds = pk.cmds.map { c ->
            val o = j.optJSONObject(c.k) ?: return@map c
            c.copy(on = o.optBoolean("on", c.on), admin = o.optBoolean("admin", c.admin),
                aliases = o.optJSONArray("aliases")?.let { a -> List(a.length()) { a.getString(it) } } ?: c.aliases)
        }) }
    }
    fun salvarComandos(l: List<Pacote>) = p.edit().putString("cmds", JSONObject().also { j ->
        l.flatMap { it.cmds }.forEach { c -> j.put(c.k, JSONObject().put("on", c.on).put("admin", c.admin).put("aliases", JSONArray(c.aliases))) } }.toString()).apply()

    fun ordemMenu(): List<Pair<String, Boolean>>? = runCatching {
        val a = JSONArray(p.getString("menu", null)!!); List(a.length()) { a.getJSONObject(it).let { o -> o.getString("id") to o.getBoolean("vis") } }
    }.getOrNull()
    fun nomesMenu(): Map<String, String> = runCatching {
        val o = JSONObject(p.getString("menuNomes", "{}")!!); o.keys().asSequence().associateWith { o.getString(it) }
    }.getOrDefault(emptyMap())
    fun salvarMenu(l: List<Secao>) {
        p.edit().putString("menu", JSONArray().also { a -> l.forEach { a.put(JSONObject().put("id", it.id).put("vis", it.vis)) } }.toString())
            .putString("menuNomes", JSONObject().also { o -> l.forEach { o.put(it.id, it.nome) } }.toString()).apply()
    }
    fun limparTudo() = p.edit().clear().apply()
}
