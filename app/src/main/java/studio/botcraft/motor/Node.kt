package studio.botcraft.motor

object Node {
    init { System.loadLibrary("node"); System.loadLibrary("botcraftnode") }
    /** Só pode ser chamada uma vez por processo (limite do Node embutido). Bloqueia até o Node terminar. */
    external fun start(args: Array<String>): Int
}
