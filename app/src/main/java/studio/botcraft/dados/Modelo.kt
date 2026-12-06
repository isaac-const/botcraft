package studio.botcraft.dados

enum class Acento { COBALTO, VERDE }
enum class TemaModo { SISTEMA, CLARO, ESCURO }

data class Config(
    val tema: TemaModo = TemaModo.SISTEMA, val acento: Acento = Acento.COBALTO,
    val texto: String = "m", val compacta: Boolean = false, val grade: Boolean = false, val reduzirMov: Boolean = false,
    val blocoChecklist: Boolean = true, val blocoRecentes: Boolean = true,
)

data class Comando(val k: String, val aliases: List<String>, val on: Boolean = true, val admin: Boolean = false)
data class Pacote(val id: String, val cmds: List<Comando>, val futuro: Boolean = false)
data class Secao(val id: String, val nome: String, val vis: Boolean = true)
data class BotCfg(val silencio: Boolean = false, val de: String = "22:00", val ate: String = "07:00", val limite: Int = 0, val notif: Boolean = true)

object Catalogo {
    private fun c(k: String, a: List<String>, on: Boolean = true, admin: Boolean = false) = Comando(k, a, on, admin)
    val pacotes = listOf(
        Pacote("fig", listOf(c("s", listOf("s", "fig")), c("fs", listOf("fs")), c("cs", listOf("cs")), c("sa", listOf("sa")), c("fsa", listOf("fsa")), c("csa", listOf("csa")), c("midia", listOf("midia")))),
        Pacote("midia", listOf(c("dl", listOf("dl", "baixar")), c("t", listOf("t", "transcrever")), c("traduzir", listOf("traduzir", "tr"), false))),
        Pacote("grupo", listOf(c("menu", listOf("menu", "ajuda")), c("antilink", listOf("antilink"), true, true), c("aniversarios", listOf("niver"), true, true), c("lembretes", listOf("lembrar")), c("todos", listOf("todos"), true, true), c("boasvindas", listOf("boasvindas"), false, true))),
        Pacote("diver", listOf(c("sorteio", listOf("sorteio")), c("ship", listOf("ship")), c("roleta", listOf("roleta"), false), c("adedanha", listOf("adedanha"), false), c("medidores", listOf("medidor"), false), c("rei", listOf("rei")))),
        Pacote("jogos", listOf(c("saldo", listOf("saldo")), c("diaria", listOf("diaria")), c("ranking", listOf("ranking")), c("apostas", listOf("apostar"), false), c("duelo", listOf("duelo"), false))),
        Pacote("alertas", listOf(c("ofertas", listOf("ofertas"), false)), futuro = true),
    )
    /** Comandos que o motor já executa de verdade. Os demais só aparecem na lista. */
    val implementados = setOf("s")
}

/** Estados do bot. A forma da tela muda com o estado. */
enum class EstadoBot { CONECTADO, CONECTANDO, RECONECTANDO, DESCONECTADO, EXPIRADA, RECUSADA, PAUSADO }
