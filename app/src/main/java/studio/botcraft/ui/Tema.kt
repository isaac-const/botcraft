package studio.botcraft.ui

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.*
import studio.botcraft.dados.Acento
import studio.botcraft.dados.Config
import studio.botcraft.dados.TemaModo

/** Cores além do que o Material 3 já tem. Mesmos valores do protótipo (direção D). */
@Immutable
class Extras(
    val surface2: Color, val surface3: Color, val outlineS: Color,
    val danger: Color, val onDanger: Color, val dangerC: Color, val onDangerC: Color,
    val warn: Color, val onWarn: Color, val warnC: Color, val onWarnC: Color,
    val chatBg: Color, val coral: Pair<Color, Color>, val menta: Pair<Color, Color>, val rosa: Pair<Color, Color>, val neutro: Pair<Color, Color>,
)
val LocalExtras = staticCompositionLocalOf<Extras> { error("sem tema") }
val LocalDensidade = staticCompositionLocalOf { 1f }

private fun c(h: Long) = Color(0xFF000000 or h)

private val claro = Extras(c(0xEDEFF6), c(0xDFE3EE), c(0xD3D8E5), c(0xC23A24), c(0xFFFFFF), c(0xFFD3C7), c(0x4A1204), c(0x8A5A00), c(0xFFFFFF), c(0xFFD9A8), c(0x2B1A00),
    c(0xE3E7FA), c(0xFFD3C7) to c(0x4A1204), c(0xBDF0E6) to c(0x00201B), c(0xFFD8EA) to c(0x3D0026), c(0xDFE3EE) to c(0x16161D))
private val escuro = Extras(c(0x22262D), c(0x2E333C), c(0x363B45), c(0xFFB4A3), c(0x5A0F00), c(0x5E2A24), c(0xFFD9D2), c(0xFFC27A), c(0x3A2100), c(0x4F3A1E), c(0xFFD9A8),
    c(0x101216), c(0x5A2A22) to c(0xFFD9D2), c(0x1F4A43) to c(0xC8F1E8), c(0x59293F) to c(0xFFD8EA), c(0x2E333C) to c(0xEAEAF5))

private fun esquema(acento: Acento, dark: Boolean): ColorScheme {
    val (p, onP, pc, onPc) = when {
        acento == Acento.COBALTO && !dark -> listOf(0x2745C9, 0xFFFFFF, 0xDDE3FF, 0x0B1A66)
        acento == Acento.COBALTO -> listOf(0xB7C4FF, 0x0B1A66, 0x2B3866, 0xDDE3FF)
        !dark -> listOf(0x44795A, 0xFFFFFF, 0xE3F0E8, 0x10281A)
        else -> listOf(0xA9D3B8, 0x12301F, 0x27372F, 0xDCEDE2)
    }.map { c(it.toLong()) }
    val e = if (dark) escuro else claro
    return if (!dark) lightColorScheme(
        primary = p, onPrimary = onP, primaryContainer = pc, onPrimaryContainer = onPc,
        secondary = p, secondaryContainer = pc, onSecondaryContainer = onPc,
        background = c(0xF7F8FC), onBackground = c(0x16161D), surface = c(0xFFFFFF), onSurface = c(0x16161D), onSurfaceVariant = c(0x4B4D5C),
        surfaceVariant = e.surface2, surfaceContainer = e.surface2, surfaceContainerHigh = e.surface3, surfaceContainerHighest = e.surface3,
        outline = c(0x767889), outlineVariant = e.outlineS, error = e.danger, onError = e.onDanger, errorContainer = e.dangerC, onErrorContainer = e.onDangerC,
    ) else darkColorScheme(
        primary = p, onPrimary = onP, primaryContainer = pc, onPrimaryContainer = onPc,
        secondary = p, secondaryContainer = pc, onSecondaryContainer = onPc,
        background = c(0x15171C), onBackground = c(0xE5E7EC), surface = c(0x1B1E24), onSurface = c(0xE5E7EC), onSurfaceVariant = c(0xB3B8C4),
        surfaceVariant = e.surface2, surfaceContainer = e.surface2, surfaceContainerHigh = e.surface3, surfaceContainerHighest = e.surface3,
        outline = c(0x8B909D), outlineVariant = e.outlineS, error = e.danger, onError = e.onDanger, errorContainer = e.dangerC, onErrorContainer = e.onDangerC,
    )
}

private operator fun <T> List<T>.component4() = this[3]

@Composable
fun TemaBotCraft(cfg: Config, conteudo: @Composable () -> Unit) {
    val dark = when (cfg.tema) { TemaModo.CLARO -> false; TemaModo.ESCURO -> true; TemaModo.SISTEMA -> isSystemInDarkTheme() }
    val d = LocalDensity.current
    val fonte = when (cfg.texto) { "p" -> 0.92f; "g" -> 1.18f; else -> 1f }
    CompositionLocalProvider(
        LocalExtras provides (if (dark) escuro else claro),
        LocalDensidade provides (if (cfg.compacta) 0.78f else 1f),
        LocalDensity provides Density(d.density, d.fontScale * fonte),
    ) {
        MaterialTheme(colorScheme = esquema(cfg.acento, dark), typography = tipografia(), shapes = formas(), content = conteudo)
    }
}

/** Nunito (SIL OFL), a fonte arredondada do protótipo. Fonte variável: um arquivo para todos os pesos. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val Nunito = FontFamily(listOf(400, 500, 600, 700, 800, 900).map { w ->
    androidx.compose.ui.text.font.Font(studio.botcraft.R.font.nunito, FontWeight(w), variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(w)))
})

private fun tipografia(): Typography {
    val f = Nunito
    fun s(size: Int, w: FontWeight, lh: Int, ls: Double = 0.0) = TextStyle(fontFamily = f, fontSize = size.sp, fontWeight = w, lineHeight = lh.sp, letterSpacing = ls.sp)
    return Typography(
        displaySmall = s(36, FontWeight.Black, 40, -1.0), headlineMedium = s(26, FontWeight.Black, 30), headlineSmall = s(22, FontWeight.ExtraBold, 27),
        titleLarge = s(20, FontWeight.ExtraBold, 25), titleMedium = s(17, FontWeight.Bold, 22), titleSmall = s(15, FontWeight.Bold, 20),
        bodyLarge = s(16, FontWeight.Normal, 23), bodyMedium = s(14, FontWeight.Normal, 20), bodySmall = s(12, FontWeight.Normal, 17),
        labelLarge = s(15, FontWeight.Bold, 20), labelMedium = s(13, FontWeight.Bold, 18), labelSmall = s(11, FontWeight.Bold, 15, 0.4),
    )
}

private fun formas() = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(10.dp), small = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(22.dp), large = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(40.dp),
)
