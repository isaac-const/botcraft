package studio.botcraft.spike

import android.content.Context
import java.io.File

object Preparo {
    /** Copia os arquivos do Node (assets/nodeapp) para o armazenamento do app, uma vez por versão do app. */
    fun copiar(c: Context, destino: File) {
        val marca = File(destino, ".ok-" + c.packageManager.getPackageInfo(c.packageName, 0).lastUpdateTime)
        if (marca.exists()) return
        destino.deleteRecursively(); destino.mkdirs()
        fun rec(rel: String) {
            val filhos = c.assets.list(rel) ?: emptyArray()
            if (filhos.isEmpty()) {
                File(destino, rel.removePrefix("nodeapp/")).also { it.parentFile?.mkdirs() }
                    .outputStream().use { o -> c.assets.open(rel).use { it.copyTo(o) } }
            } else filhos.forEach { rec("$rel/$it") }
        }
        rec("nodeapp"); marca.createNewFile()
    }
}
