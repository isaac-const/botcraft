package studio.botcraft.dados

import org.json.JSONArray
import org.json.JSONObject

/** Tipos de seção das notas de uma versão. */
enum class TipoNota { NOVO, MELHORIA, CORRECAO, AVISO, OUTRO }

/** Uma seção das notas (por exemplo "Correções") com os itens em texto simples (crases e negrito ficam, a tela desenha). */
class SecaoNota(val tipo: TipoNota, val itens: List<String>)

/** Uma versão publicada: número, data (AAAA-MM-DD), as notas em Markdown, o link do release e o instalador. */
class Versao(val versao: String, val data: String, val notas: String, val link: String, val apk: String?) {
    val secoes: List<SecaoNota> by lazy { Notas.ler(notas) }
    fun nova() = Nova(versao, notas, link, apk)

    companion object {
        fun lista(s: String?): List<Versao> = runCatching {
            val a = JSONArray(s!!)
            List(a.length()) { a.getJSONObject(it).let { o -> Versao(o.getString("v"), o.optString("d"), o.optString("n"), o.optString("l"), o.optString("a").ifBlank { null }) } }
        }.getOrDefault(emptyList())
        fun json(l: List<Versao>): String = JSONArray().also { a -> l.forEach { a.put(JSONObject().put("v", it.versao).put("d", it.data).put("n", it.notas).put("l", it.link).put("a", it.apk ?: "")) } }.toString()
    }
}

object Notas {
    /** Lê as notas de um release (Markdown simples: títulos com #, itens com - ou *) e separa por tipo de seção. */
    fun ler(md: String): List<SecaoNota> {
        val saida = ArrayList<SecaoNota>()
        var tipo = TipoNota.OUTRO; var itens = ArrayList<String>()
        fun fechar() { if (itens.isNotEmpty()) saida.add(SecaoNota(tipo, itens)); itens = ArrayList() }
        for (cru in md.lines()) {
            val l = cru.trim(); if (l.isEmpty()) continue
            if (l.startsWith("#")) { fechar(); tipo = tipoDe(l.trimStart('#', ' ')); continue }
            if (l.startsWith("- ") || l.startsWith("* ")) itens.add(l.drop(2).trim())
            else if (cru.startsWith("  ") && itens.isNotEmpty()) itens[itens.lastIndex] = itens.last() + " " + l // continuação do item anterior
            else itens.add(l)
        }
        fechar()
        // Une seções do mesmo tipo e põe na ordem: novidades, melhorias, correções, avisos.
        return TipoNota.entries.mapNotNull { t -> saida.filter { it.tipo == t }.flatMap { it.itens }.takeIf { it.isNotEmpty() }?.let { SecaoNota(t, it) } }
    }

    private fun tipoDe(t: String): TipoNota {
        val x = t.lowercase()
        return when {
            listOf("novidade", "adicionado", "added", "novo", "new").any { x.contains(it) } -> TipoNota.NOVO
            listOf("melhoria", "alterado", "changed", "mudan").any { x.contains(it) } -> TipoNota.MELHORIA
            listOf("correç", "correc", "corrigido", "fixed", "fix").any { x.contains(it) } -> TipoNota.CORRECAO
            listOf("limite", "observa", "aviso", "nota", "atenç", "atenc").any { x.contains(it) } -> TipoNota.AVISO
            else -> TipoNota.OUTRO
        }
    }
}
