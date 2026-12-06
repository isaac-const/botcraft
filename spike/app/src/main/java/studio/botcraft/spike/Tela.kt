package studio.botcraft.spike

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.widget.*
import java.io.File

class Tela : Activity() {
    private lateinit var txt: TextView
    private val h = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            val f = File(filesDir, "status.log")
            val pm = getSystemService(PowerManager::class.java)
            txt.text = "Node ativo: ${Servico.node}\nBateria sem restrição: ${pm.isIgnoringBatteryOptimizations(packageName)}\n\n" +
                (if (f.exists()) f.readLines().takeLast(25).joinToString("\n") else "(sem status ainda)")
            h.postDelayed(this, 1500)
        }
    }
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(24, 160, 24, 24) }
        col.addView(Button(this).apply { text = "Ligar bot"; setOnClickListener { startForegroundService(Intent(this@Tela, Servico::class.java)) } })
        col.addView(Button(this).apply { text = "Liberar bateria"; setOnClickListener {
            startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))) } })
        txt = TextView(this).apply { textSize = 12f; typeface = android.graphics.Typeface.MONOSPACE }
        col.addView(ScrollView(this).apply { addView(txt) })
        setContentView(col)
    }
    override fun onResume() { super.onResume(); h.post(tick) }
    override fun onPause() { super.onPause(); h.removeCallbacks(tick) }
}
