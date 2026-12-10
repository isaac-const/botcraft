package studio.botcraft.motor

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import org.json.JSONObject
import studio.botcraft.MainActivity
import studio.botcraft.R
import studio.botcraft.ui.tx
import java.io.File

/**
 * Serviço em primeiro plano que hospeda o Node com o Baileys. O Android exige a notificação fixa.
 * A notificação mostra o estado real (lido de work/estado.json a cada 2 s) e o serviço se encerra sozinho
 * quando o bot está desligado, para a notificação nunca ficar dizendo uma coisa e o app outra.
 */
class Servico : Service() {
    companion object {
        @Volatile var node = false
        /** Até quando o serviço não se encerra sozinho: o Node ainda está subindo ou recebendo um pedido de pareamento. */
        @Volatile private var graca = 0L
        fun iniciar(c: Context) { graca = System.currentTimeMillis() + 25_000; c.startForegroundService(Intent(c, Servico::class.java)) }
        /** Pausou: não há mais motivo para esperar, o serviço se encerra assim que o Node fechar a conexão. */
        fun semGraca() { graca = 0 }
        /** Tira a notificação (o Node continua no processo, mas desconectado). */
        fun parar(c: Context) { c.stopService(Intent(c, Servico::class.java)) }
    }

    private val h = Handler(Looper.getMainLooper())
    private var chave = ""
    private val work by lazy { File(filesDir, "work") }
    private val vigia = object : Runnable { override fun run() { checar(); h.postDelayed(this, 2000) } }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i == null) graca = System.currentTimeMillis() + 25_000 // o Android recriou o serviço depois de matar o processo
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("bot", tx(this, "ini.notif"), NotificationManager.IMPORTANCE_LOW))
        chave = chaveAtual()
        startForeground(1, notificacao(chave), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        if (!node) {
            node = true
            val base = File(filesDir, "nodeapp"); Preparo.copiar(this, base)
            work.mkdirs()
            Figurinhas(work).start()
            Thread {
                Node.start(arrayOf("node", File(base, "main.js").path, filesDir.path))
                node = false
            }.apply { name = "node"; start() }
        }
        h.removeCallbacks(vigia); h.postDelayed(vigia, 2000)
        return START_STICKY
    }

    override fun onDestroy() { h.removeCallbacks(vigia); super.onDestroy() }

    private fun estado(): String = runCatching { JSONObject(File(work, "estado.json").readText()).optString("estado") }.getOrDefault("")
    private fun ligado(): Boolean = runCatching { JSONObject(File(work, "cfg.json").readText()).optBoolean("ligado") }.getOrDefault(false)

    /** Chave do texto da notificação para o estado atual do Node. */
    private fun chaveAtual(): String = when (estado()) {
        "conectado" -> "servico.conectado"
        "reconectando" -> "servico.reconectando"
        "desconectado", "expirada", "recusada" -> "servico.desconectado"
        else -> "servico.conectando" // ainda subindo (estado.json ainda não existe)
    }

    private fun checar() {
        val e = estado()
        val semUso = e == "expirada" || e == "recusada" || (e == "desconectado" && !ligado())
        if (semUso && System.currentTimeMillis() > graca) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); return }
        val k = chaveAtual()
        if (k != chave) { chave = k; getSystemService(NotificationManager::class.java).notify(1, notificacao(k)) }
    }

    private fun notificacao(k: String) = Notification.Builder(this, "bot").setContentTitle("BotCraft Studio").setContentText(tx(this, k))
        .setSmallIcon(R.drawable.ic_notificacao).setOngoing(true)
        .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build()
}
