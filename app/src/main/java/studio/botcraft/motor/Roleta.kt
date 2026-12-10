package studio.botcraft.motor

import android.graphics.*
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * !roleta: desenha uma roleta girando e parando no vencedor que o Node já sorteou, como figurinha animada (WebP 512x512).
 * Entrada em work/in: <id>.rol com {"itens":["Ana","Bia"],"i":1}. Saída em work/out: <id>.webp e <id>.fim (escrito por último).
 */
class Roleta(private val dir: File) {
    companion object {
        private const val LIMITE_BYTES = 600 * 1024
        private val CORES = intArrayOf(0xFFE5484D.toInt(), 0xFF3E63DD.toInt(), 0xFF30A46C.toInt(), 0xFFF5A524.toInt(), 0xFF8E4EC6.toInt(), 0xFF12A594.toInt(), 0xFFE93D82.toInt(), 0xFF5B6B79.toInt())
        // (quadros, qualidade WebP): o primeiro que couber em 600 KB vale.
        private val ESCADA = listOf(40 to 70, 40 to 50, 32 to 40, 26 to 30, 20 to 22)
    }

    fun processar(f: File) {
        val id = f.nameWithoutExtension; val out = File(dir, "out")
        try {
            val j = JSONObject(f.readText()); val a = j.getJSONArray("itens")
            val itens = List(a.length()) { a.getString(it) }; val vencedor = j.getInt("i")
            require(itens.size in 2..12 && vencedor in itens.indices) { "dados inválidos" }
            val jitter = (Math.random() - 0.5) * 0.7 // para parar em qualquer ponto da fatia, não sempre no meio
            var webp = ByteArray(0)
            for ((n, q) in ESCADA) { webp = montar(itens, vencedor, jitter, n, q); if (webp.size <= LIMITE_BYTES) break }
            File(out, "$id.webp.tmp").apply { writeBytes(webp); renameTo(File(out, "$id.webp")) }
            File(out, "$id.fim.tmp").apply { writeText("""{"ok":true}"""); renameTo(File(out, "$id.fim")) }
        } catch (t: Throwable) {
            File(out, "$id.fim.tmp").apply { writeText("""{"ok":false,"erro":"${(t.message ?: t.javaClass.simpleName).replace('"', '\'').take(80)}"}"""); renameTo(File(out, "$id.fim")) }
        }
    }

    private fun montar(itens: List<String>, vencedor: Int, jitter: Double, n: Int, qualidade: Int): ByteArray {
        val fatia = 360.0 / itens.size
        // a seta fica no topo: o centro da fatia vencedora precisa terminar lá (ângulos em graus, no sentido horário a partir do topo)
        val voltas = 4 * 360.0; val total = voltas - (vencedor + 0.5 + jitter) * fatia
        val quadros = ArrayList<ByteArray>(n); val tela = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        for (i in 0 until n) {
            val t = i / (n - 1.0)
            val giro = total * (1 - (1 - t).pow(3)) // desacelera até parar
            desenhar(Canvas(tela.also { it.eraseColor(Color.TRANSPARENT) }), itens, giro, if (i == n - 1) vencedor else -1)
            val bos = ByteArrayOutputStream(24_000); tela.compress(Bitmap.CompressFormat.WEBP_LOSSY, qualidade, bos); quadros.add(bos.toByteArray())
        }
        tela.recycle()
        // quadros a ~14 por segundo; o último fica parado 3 s antes de a figurinha repetir
        return WebpAnimado.montar(quadros, List(n) { if (it == n - 1) 3000 else 70 })
    }

    private fun desenhar(c: Canvas, itens: List<String>, giro: Double, destaque: Int) {
        val cx = 256f; val cy = 272f; val r = 226f; val fatia = 360f / itens.size
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.save(); c.rotate(giro.toFloat(), cx, cy)
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        for ((i, nome) in itens.withIndex()) {
            val ini = -90f + i * fatia
            p.style = Paint.Style.FILL; p.color = CORES[i % CORES.size]
            c.drawArc(oval, ini, fatia, true, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = Color.WHITE; c.drawArc(oval, ini, fatia, true, p)
            // nome na direção do raio, do centro para a borda
            c.save(); c.rotate(ini + fatia / 2, cx, cy)
            val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.RIGHT; setShadowLayer(3f, 0f, 1f, 0x99000000.toInt()) }
            val espaco = r - 70f; val altura = (2 * Math.PI * (r * 0.6) / itens.size).toFloat() * 0.8f
            t.textSize = min(34f, altura)
            val texto = if (nome.length > 14) nome.take(13) + "…" else nome
            while (t.measureText(texto) > espaco && t.textSize > 14f) t.textSize -= 1f
            c.drawText(texto, cx + r - 16f, cy + t.textSize * 0.35f, t)
            c.restore()
        }
        c.restore()
        p.style = Paint.Style.STROKE; p.strokeWidth = 8f; p.color = Color.WHITE; c.drawCircle(cx, cy, r, p)
        p.style = Paint.Style.FILL; p.color = Color.WHITE; c.drawCircle(cx, cy, 26f, p)
        p.color = 0xFF2B2F3A.toInt(); c.drawCircle(cx, cy, 14f, p)
        // seta no topo (fixa)
        val seta = Path().apply { moveTo(cx - 24f, 6f); lineTo(cx + 24f, 6f); lineTo(cx, 58f); close() }
        p.style = Paint.Style.FILL; p.color = 0xFF2B2F3A.toInt(); c.drawPath(seta, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = Color.WHITE; c.drawPath(seta, p)
    }
}
