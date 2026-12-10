package studio.botcraft.dados

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Em que ponto está a atualização feita dentro do app. */
sealed interface EstadoAtu {
    data object Ocioso : EstadoAtu
    /** [feito] e [total] em bytes (total 0 = tamanho desconhecido); [velocidade] em bytes por segundo. */
    data class Baixando(val feito: Long, val total: Long, val velocidade: Long) : EstadoAtu
    data class Pronto(val arquivo: File) : EstadoAtu
    /** O Android pede para liberar "instalar apps desta fonte" antes da primeira instalação. */
    data object Permissao : EstadoAtu
    data object Instalando : EstadoAtu
    /** [chave] é uma chave de texto (up.erro...); [detalhe] vem do Android, quando há. */
    data class Erro(val chave: String, val detalhe: String? = null) : EstadoAtu
}

/**
 * Baixa o APK do release e o instala pelo PackageInstaller, sem sair do app.
 * O estado fica num objeto único porque o resultado da instalação chega por um receiver, fora das telas.
 */
class Atualizador(private val ctx: Context) {
    companion object {
        val estado = MutableStateFlow<EstadoAtu>(EstadoAtu.Ocioso)
        /** Vive com o processo: o download continua mesmo se a tela for fechada e reaberta. */
        private val escopo: CoroutineScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
        private var tarefa: Job? = null
        /** Versão que o usuário mandou instalar (guardada enquanto ele libera a permissão na tela do Android). */
        private var pendente: Nova? = null
        const val ACAO = "studio.botcraft.INSTALACAO"
    }
    val estadoPublico: StateFlow<EstadoAtu> = estado
    private val pasta get() = File(ctx.cacheDir, "atualizacao").also { it.mkdirs() }

    /** Apaga instaladores de versões antigas (o cache pode guardar dezenas de MB). */
    fun limparAntigos(versaoAtual: String) {
        if (estado.value is EstadoAtu.Baixando || estado.value is EstadoAtu.Instalando) return
        runCatching { pasta.listFiles()?.forEach {
            val v = it.name.removePrefix("botcraft-").removeSuffix(".apk").removeSuffix(".part")
            if (it.name.endsWith(".part") || !Atualizacao.maisNova(v, versaoAtual)) it.delete() // fica só o instalador de uma versão ainda mais nova
        } }
    }

    /** Botão "Atualizar agora": libera a permissão se faltar, baixa o APK e entrega ao instalador do Android. */
    fun atualizar(n: Nova) {
        if (n.apk == null) return
        pendente = n
        if (!podeInstalar()) { pedirPermissao(); return }
        baixar(n)
    }

    private fun baixar(n: Nova) {
        val link = n.apk ?: return
        if (estado.value is EstadoAtu.Baixando || estado.value is EstadoAtu.Instalando) return
        val destino = File(pasta, "botcraft-${n.versao}.apk")
        if (destino.exists() && destino.length() > 1_000_000) { estado.value = EstadoAtu.Pronto(destino); instalar(destino); return }
        estado.value = EstadoAtu.Baixando(0, 0, 0)
        tarefa = escopo.launch(Dispatchers.IO) {
            val parcial = File(pasta, destino.name + ".part")
            try {
                val c = URL(link).openConnection() as HttpURLConnection
                c.connectTimeout = 15_000; c.readTimeout = 20_000; c.instanceFollowRedirects = true
                c.setRequestProperty("User-Agent", "BotCraft-Studio")
                if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
                val total = c.contentLengthLong.coerceAtLeast(0)
                var feito = 0L; var marca = System.currentTimeMillis(); var desdeMarca = 0L; var vel = 0L
                c.inputStream.use { i -> parcial.outputStream().use { o ->
                    val buf = ByteArray(64 * 1024)
                    while (isActive) {
                        val k = i.read(buf); if (k < 0) break
                        o.write(buf, 0, k); feito += k; desdeMarca += k
                        val agora = System.currentTimeMillis()
                        if (agora - marca >= 400) { vel = desdeMarca * 1000 / (agora - marca); marca = agora; desdeMarca = 0; estado.value = EstadoAtu.Baixando(feito, total, vel) }
                    }
                } }
                if (!isActive) { parcial.delete(); return@launch }
                if (total > 0 && parcial.length() != total) throw java.io.IOException("incompleto")
                if (!eApk(parcial)) throw java.io.IOException("arquivo inválido")
                destino.delete(); parcial.renameTo(destino)
                estado.value = EstadoAtu.Pronto(destino)
                instalar(destino)
            } catch (e: Exception) {
                parcial.delete()
                if (isActive) estado.value = EstadoAtu.Erro("up.erroBaixar", e.message)
            }
        }
    }

    fun cancelar() { tarefa?.cancel(); pasta.listFiles()?.forEach { if (it.name.endsWith(".part")) it.delete() }; estado.value = EstadoAtu.Ocioso }
    fun zerar() { if (estado.value is EstadoAtu.Erro) estado.value = EstadoAtu.Ocioso }

    /** Um APK é um zip: começa com "PK". Evita tentar instalar uma página de erro baixada por engano. */
    private fun eApk(f: File) = runCatching { f.inputStream().use { it.read() == 'P'.code && it.read() == 'K'.code } }.getOrDefault(false)

    private fun podeInstalar() = Build.VERSION.SDK_INT < 26 || ctx.packageManager.canRequestPackageInstalls()

    /** Abre a tela do Android onde o usuário libera a instalação por este app. */
    fun pedirPermissao() {
        estado.value = EstadoAtu.Permissao
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Ao voltar para o app depois de liberar a permissão, continua sozinho. */
    fun retomar() {
        val e = estado.value
        if (e is EstadoAtu.Permissao && podeInstalar()) { val n = pendente; if (n != null) baixar(n) else estado.value = EstadoAtu.Ocioso }
    }

    private fun instalar(arquivo: File) {
        if (!podeInstalar()) { pedirPermissao(); return }
        estado.value = EstadoAtu.Instalando
        escopo.launch(Dispatchers.IO) {
            try {
                val pi = ctx.packageManager.packageInstaller
                val p = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply { setAppPackageName(ctx.packageName) }
                val id = pi.createSession(p)
                pi.openSession(id).use { s ->
                    arquivo.inputStream().use { i -> s.openWrite("botcraft", 0, arquivo.length()).use { o -> i.copyTo(o); s.fsync(o) } }
                    val intent = Intent(ctx, ResultadoInstalacao::class.java).setAction(ACAO).setPackage(ctx.packageName)
                    s.commit(PendingIntent.getBroadcast(ctx, id, intent, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT).intentSender)
                }
            } catch (e: Exception) { estado.value = EstadoAtu.Erro("up.erroInstalar", e.message?.take(80)) }
        }
    }
}

/** Recebe o resultado do PackageInstaller: abre a confirmação do Android ou mostra o erro. */
class ResultadoInstalacao : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        when (val st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") val conf = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else i.getParcelableExtra(Intent.EXTRA_INTENT)
                if (conf != null) c.startActivity(conf.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            PackageInstaller.STATUS_SUCCESS -> Atualizador.estado.value = EstadoAtu.Ocioso
            PackageInstaller.STATUS_FAILURE_ABORTED -> Atualizador.estado.value = EstadoAtu.Ocioso // o usuário recusou na tela do Android
            else -> Atualizador.estado.value = EstadoAtu.Erro(
                if (st == PackageInstaller.STATUS_FAILURE_CONFLICT || st == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE) "up.erroAssinatura" else "up.erroInstalar",
                i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)?.take(80))
        }
    }
}
