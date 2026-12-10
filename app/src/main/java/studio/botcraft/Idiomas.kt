package studio.botcraft

import android.content.Context
import android.content.res.Configuration
import studio.botcraft.dados.Armazem
import java.util.Locale

/** Idiomas do app e do bot. Cada idioma novo é um arquivo em tools/i18n (o inglês é o padrão do Android). */
object Idiomas {
    class Lang(val cod: String, val nome: String)
    val lista = listOf(
        Lang("pt", "Português"), Lang("en", "English"), Lang("es", "Español"), Lang("fr", "Français"), Lang("hi", "हिन्दी"),
        Lang("ar", "العربية"), Lang("id", "Bahasa Indonesia"), Lang("ru", "Русский"), Lang("de", "Deutsch"), Lang("it", "Italiano"),
    )
    private val cods = lista.map { it.cod }.toSet()
    const val AUTO = "auto"

    @Volatile private var app: String? = null
    @Volatile private var bot: String? = null
    private val cache = HashMap<String, Context>()

    fun prefApp(c: Context): String = app ?: Armazem(c.applicationContext).idiomaApp.also { app = it }
    fun prefBot(c: Context): String = bot ?: Armazem(c.applicationContext).idiomaBot.also { bot = it }
    fun definirApp(c: Context, v: String) { Armazem(c.applicationContext).idiomaApp = v; app = v }
    fun definirBot(c: Context, v: String) { Armazem(c.applicationContext).idiomaBot = v; bot = v }

    /** Idioma do celular se o app tiver tradução; senão inglês. */
    fun sistema(): String = Locale.getDefault().language.let { if (it == "in") "id" else it }.takeIf { it in cods } ?: "en"
    fun efetivoApp(c: Context): String = prefApp(c).takeIf { it in cods } ?: sistema()
    /** "auto" no bot = o mesmo do app. */
    fun efetivoBot(c: Context): String = prefBot(c).takeIf { it in cods } ?: efetivoApp(c)

    fun nome(cod: String) = lista.firstOrNull { it.cod == cod }?.nome ?: cod

    /** Contexto com os textos do idioma pedido (guardado, para não recriar a cada texto). */
    @Synchronized fun contexto(c: Context, cod: String): Context = cache.getOrPut(cod) {
        val loc = Locale.forLanguageTag(cod)
        val cfg = Configuration(c.applicationContext.resources.configuration); cfg.setLocale(loc); cfg.setLayoutDirection(loc)
        c.applicationContext.createConfigurationContext(cfg)
    }
}
