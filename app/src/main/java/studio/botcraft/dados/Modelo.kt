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
        Pacote("midia", listOf(c("dl", listOf("dl", "baixar")), c("t", listOf("t", "transcrever")), c("traduzir", listOf("traduzir", "tr")))),
        Pacote("grupo", listOf(c("menu", listOf("menu", "ajuda")), c("ping", listOf("ping")), c("lembretes", listOf("lembrar")), c("topativos", listOf("topativos", "atividade")), c("regras", listOf("regras")))),
        Pacote("mod", listOf(c("todos", listOf("todos", "marcar"), admin = true), c("boasvindas", listOf("boasvindas"), admin = true), c("despedida", listOf("despedida"), admin = true),
            c("antilink", listOf("antilink"), admin = true), c("bloquear", listOf("bloquear"), admin = true), c("desbloquear", listOf("desbloquear", "liberar"), admin = true),
            c("banir", listOf("banir", "ban", "remover"), admin = true), c("promover", listOf("promover"), admin = true), c("rebaixar", listOf("rebaixar"), admin = true),
            c("advertir", listOf("advertir", "adv"), admin = true), c("perdoar", listOf("perdoar"), admin = true), c("fantasmas", listOf("fantasmas"), admin = true))),
        Pacote("diver", listOf(c("sorteio", listOf("sorteio")), c("ship", listOf("ship")), c("roleta", listOf("roleta")), c("aleatorio", listOf("aleatorio")), c("dado", listOf("dado")), c("moeda", listOf("moeda")))),
        Pacote("jogos", listOf(c("saldo", listOf("saldo")), c("diaria", listOf("diaria")), c("ranking", listOf("ranking")), c("apostas", listOf("apostar")), c("blackjack", listOf("blackjack", "bj", "pedir", "parar", "dobrar")), c("velha", listOf("velha")), c("transferir", listOf("transferir", "pix")), c("roubar", listOf("roubar")), c("termo", listOf("termo")))),
    )
    /** Chamadas (apelidos) usadas por mais de um comando: o bot só atende uma, então a pessoa precisa corrigir. Devolve chamada -> comandos. */
    fun conflitos(pacotes: List<Pacote>): Map<String, List<String>> =
        pacotes.flatMap { it.cmds }.flatMap { c -> c.aliases.map { it.lowercase() to c.k } }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinct() }.filter { it.value.size > 1 }
    fun padrao(k: String): List<String>? = pacotes.flatMap { it.cmds }.firstOrNull { it.k == k }?.aliases
    /** Comandos que o motor já executa de verdade. Os demais só aparecem na lista. */
    val implementados = setOf("s", "fs", "cs", "sa", "fsa", "csa", "midia", "dl", "t", "traduzir", "menu", "ping", "lembretes", "sorteio", "ship", "roleta", "dado", "moeda", "aleatorio", "todos", "boasvindas", "despedida", "antilink", "bloquear", "desbloquear", "saldo", "diaria", "ranking", "apostas", "blackjack", "termo", "banir", "promover", "rebaixar", "advertir", "perdoar", "fantasmas", "topativos", "regras", "velha", "transferir", "roubar")
}

/** Grupo do WhatsApp do usuário. O bot só responde nos grupos com ativo = true. */
data class GrupoWa(val id: String, val nome: String, val membros: Int, val ativo: Boolean)

/** Estados do bot. A forma da tela muda com o estado. */
enum class EstadoBot { CONECTADO, CONECTANDO, RECONECTANDO, DESCONECTADO, EXPIRADA, RECUSADA, PAUSADO }

/** Pessoa de um grupo, para a tela Prank. [nome] vem do que ela já escreveu nos grupos (ou do número). */
data class ParticipanteWa(val jid: String, val nome: String, val admin: Boolean, val numero: String = "")
