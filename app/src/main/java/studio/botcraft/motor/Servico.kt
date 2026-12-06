package studio.botcraft.motor

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import studio.botcraft.MainActivity
import studio.botcraft.R
import studio.botcraft.ui.tx
import java.io.File

/** Serviço em primeiro plano que hospeda o Node com o Baileys. O Android exige a notificação fixa. */
class Servico : Service() {
    companion object {
        @Volatile var node = false
        fun iniciar(c: Context) = c.startForegroundService(Intent(c, Servico::class.java))
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("bot", tx(this, "ini.notif"), NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "bot").setContentTitle(tx(this, "ini.notifT")).setContentText(tx(this, "servico.texto"))
            .setSmallIcon(R.drawable.ic_notificacao).setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)).build()
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        if (!node) {
            node = true
            val base = File(filesDir, "nodeapp"); Preparo.copiar(this, base)
            val work = File(filesDir, "work").also { it.mkdirs() }
            Figurinhas(work).start()
            Thread {
                Node.start(arrayOf("node", File(base, "main.js").path, filesDir.path))
                node = false
            }.apply { name = "node"; start() }
        }
        return START_STICKY
    }
}
