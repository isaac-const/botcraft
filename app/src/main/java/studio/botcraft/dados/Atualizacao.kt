package studio.botcraft.dados

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Versão nova publicada nos releases do GitHub. [apk] é o link direto do instalador, se o release tiver um. */
class Nova(val versao: String, val notas: String, val link: String, val apk: String?) {
    fun json() = JSONObject().put("v", versao).put("n", notas).put("l", link).put("a", apk ?: "").toString()
    companion object {
        fun de(s: String?): Nova? = runCatching { JSONObject(s!!).let { Nova(it.getString("v"), it.getString("n"), it.getString("l"), it.optString("a").ifBlank { null }) } }.getOrNull()
    }
}

object Atualizacao {
    const val REPO = "isaac-const/botcraft"
    const val LINK_REPO = "https://github.com/$REPO"
    private const val API = "https://api.github.com/repos/$REPO/releases/latest"

    /** Último release publicado, ou null se o repositório ainda não tem nenhum. Lança exceção se a internet falhar. */
    fun buscar(): Nova? {
        val c = URL(API).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000; c.readTimeout = 10_000
            c.setRequestProperty("Accept", "application/vnd.github+json"); c.setRequestProperty("User-Agent", "BotCraft-Studio")
            if (c.responseCode == 404) return null
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            val j = JSONObject(c.inputStream.bufferedReader().readText())
            val a = j.optJSONArray("assets")
            var apk: String? = null
            if (a != null) for (i in 0 until a.length()) { val o = a.getJSONObject(i); if (o.optString("name").endsWith(".apk")) { apk = o.optString("browser_download_url"); break } }
            return Nova(j.getString("tag_name").removePrefix("v"), j.optString("body"), j.optString("html_url", LINK_REPO), apk)
        } finally { c.disconnect() }
    }

    /** Todos os releases publicados (do mais novo ao mais antigo). Lança exceção se a internet falhar. */
    fun listar(): List<Versao> {
        val c = URL("https://api.github.com/repos/$REPO/releases?per_page=30").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000; c.readTimeout = 10_000
            c.setRequestProperty("Accept", "application/vnd.github+json"); c.setRequestProperty("User-Agent", "BotCraft-Studio")
            if (c.responseCode != 200) throw java.io.IOException("HTTP ${c.responseCode}")
            val a = org.json.JSONArray(c.inputStream.bufferedReader().readText())
            val l = ArrayList<Versao>()
            for (i in 0 until a.length()) {
                val j = a.getJSONObject(i); if (j.optBoolean("draft")) continue
                var apk: String? = null; val ass = j.optJSONArray("assets")
                if (ass != null) for (k in 0 until ass.length()) { val o = ass.getJSONObject(k); if (o.optString("name").endsWith(".apk")) { apk = o.optString("browser_download_url"); break } }
                l.add(Versao(j.getString("tag_name").removePrefix("v"), j.optString("published_at").take(10), j.optString("body"), j.optString("html_url", LINK_REPO), apk))
            }
            return l.sortedWith { x, y -> if (maisNova(x.versao, y.versao)) -1 else if (maisNova(y.versao, x.versao)) 1 else 0 }
        } finally { c.disconnect() }
    }

    /** true se [a] é uma versão maior que [b] (compara os números: 0.10.0 > 0.9.2). */
    fun maisNova(a: String, b: String): Boolean {
        val x = a.split(".", "-").map { it.toIntOrNull() ?: 0 }; val y = b.split(".", "-").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(x.size, y.size)) { val p = x.getOrElse(i) { 0 }; val q = y.getOrElse(i) { 0 }; if (p != q) return p > q }
        return false
    }

    /** Deixa as notas do release (Markdown) legíveis: sem títulos com #, com marcadores. */
    fun limpar(notas: String): String = notas.lines().map { it.trim() }.filter { it.isNotEmpty() }
        .joinToString("\n") { l -> when { l.startsWith("#") -> l.trimStart('#', ' '); l.startsWith("- ") || l.startsWith("* ") -> "• " + l.drop(2); else -> l } }
        .replace("`", "").replace("**", "")
}
