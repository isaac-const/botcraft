package studio.botcraft.motor

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Process
import studio.botcraft.MainActivity

/** Roda em outro processo (":reinicio"): abre o app de novo e mata o processo antigo, que é onde o Node vive (ele só sobe uma vez por processo). */
class Reinicio : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        val pid = intent.getIntExtra("pid", 0)
        finish()
        if (pid > 0) Process.killProcess(pid)
    }
}
