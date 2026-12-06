package studio.botcraft.spike

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import java.io.File

/** Serviço em primeiro plano que hospeda o Node com o Baileys. */
class Servico : Service() {
    companion object { @Volatile var node = false }
    private var trava: PowerManager.WakeLock? = null

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("bot", "Bot ligado", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "bot").setContentTitle("BotCraft ligado")
            .setContentText("Teste de viabilidade").setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, Tela::class.java), PendingIntent.FLAG_IMMUTABLE)).build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        if (!node) {
            node = true
            val base = File(filesDir, "nodeapp")
            Preparo.copiar(this, base)
            val status = File(filesDir, "status.log")
            Thread {
                val work = File(filesDir, "work").also { it.mkdirs() }
                Figurinhas(work).start()
                Node.start(arrayOf("node", File(base, "main.js").path, File(filesDir, "auth").path, status.path, work.path))
                node = false
            }.apply { name = "node"; start() }
        }
        return START_STICKY
    }
}
