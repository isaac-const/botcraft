package studio.botcraft.dados

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.work.*
import studio.botcraft.BuildConfig
import studio.botcraft.MainActivity
import studio.botcraft.ui.tx
import java.util.concurrent.TimeUnit

/**
 * Verificação diária de versão nova em segundo plano (WorkManager, só com internet) e notificação avisando.
 * Funciona com o bot desligado e continua depois de reiniciar o celular.
 */
object AvisoAtualizacao {
    private const val TRABALHO = "aviso-atualizacao"
    const val CANAL = "atualizacao"
    const val EXTRA_IR = "ir"

    /** Liga ou desliga a verificação diária conforme a escolha do usuário. */
    fun agendar(ctx: Context, ligado: Boolean) {
        val wm = WorkManager.getInstance(ctx)
        if (!ligado) { wm.cancelUniqueWork(TRABALHO); return }
        val pedido = PeriodicWorkRequestBuilder<Verificador>(24, TimeUnit.HOURS, 6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES).build()
        wm.enqueueUniquePeriodicWork(TRABALHO, ExistingPeriodicWorkPolicy.KEEP, pedido)
    }

    /** Só a primeira frase de destaque das notas, sem a formatação (crases e negrito). */
    private fun destaque(notas: String): String? =
        Notas.ler(notas).firstOrNull()?.itens?.firstOrNull()?.replace("`", "")?.replace("**", "")?.let { t ->
            val frase = t.substringBefore(". ").substringBefore(": ").trim().trimEnd('.')
            if (frase.length <= 110) frase else frase.take(110).substringBeforeLast(' ') + "…"
        }

    fun notificar(ctx: Context, n: Nova) {
        if (android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANAL, tx(ctx, "up.canal"), NotificationManager.IMPORTANCE_DEFAULT))
        val abrir = PendingIntent.getActivity(ctx, 7, Intent(ctx, MainActivity::class.java).putExtra(EXTRA_IR, "novidades").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val texto = destaque(n.notas) ?: tx(ctx, "up.notifD")
        nm.notify(2, NotificationCompat.Builder(ctx, CANAL).setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(tx(ctx, "up.notifT", n.versao)).setContentText(texto).setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrir).setAutoCancel(true).build())
    }

    class Verificador(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
        override suspend fun doWork(): Result {
            val arm = Armazem(applicationContext)
            if (!arm.avisarAtualizacao) return Result.success()
            val n = try { Atualizacao.buscar() } catch (e: Exception) { return Result.retry() }
            arm.ultimaVerificacao = System.currentTimeMillis(); arm.novaVersao = n?.json()
            if (n != null && Atualizacao.maisNova(n.versao, BuildConfig.VERSION_NAME) && arm.versaoAvisada != n.versao && arm.versaoIgnorada != n.versao) {
                notificar(applicationContext, n); arm.versaoAvisada = n.versao
            }
            return Result.success()
        }
    }
}
