package studio.botcraft.ui

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.botcraft.dados.EstadoBot

/** Texto por chave, como no protótipo: t("ini.titulo"). Argumentos entram em %1$s, %2$s... */
@Composable
fun t(k: String, vararg a: Any): String = tx(LocalContext.current, k, *a)
fun tx(c: Context, k: String, vararg a: Any): String = txl(c, studio.botcraft.Idiomas.efetivoApp(c), k, *a)
/** Texto no idioma [cod] (o bot pode responder num idioma diferente do app). */
fun txl(c: Context, cod: String, k: String, vararg a: Any): String {
    val cc = studio.botcraft.Idiomas.contexto(c, cod)
    val id = cc.resources.getIdentifier(k.replace('.', '_'), "string", c.packageName)
    if (id == 0) return k
    return if (a.isEmpty()) cc.getString(id) else cc.getString(id, *a)
}

val Int.dens: Float @Composable get() = this * LocalDensidade.current

fun iconeDe(nome: String): ImageVector = when (nome) {
    "fig" -> Icons.Rounded.StickyNote2; "midia" -> Icons.Rounded.PermMedia; "grupo" -> Icons.Rounded.Groups; "mod" -> Icons.Rounded.Shield
    "diver" -> Icons.Rounded.Casino; "jogos" -> Icons.Rounded.Paid; "alertas" -> Icons.Rounded.NotificationsActive; "todos" -> Icons.Rounded.Apps
    else -> Icons.Rounded.Bolt
}

/** Cores de cada pacote: (fundo, texto). */
@Composable
fun corPacote(id: String): Pair<Color, Color> {
    val e = LocalExtras.current; val m = MaterialTheme.colorScheme
    return when (id) {
        "fig", "midia" -> m.primaryContainer to m.onPrimaryContainer
        "grupo", "mod" -> e.coral; "diver" -> e.menta; "jogos" -> e.rosa; else -> e.neutro
    }
}

@Composable
fun Cartao(modifier: Modifier = Modifier, cor: Color = LocalExtras.current.surface2, forma: Int = 28, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(forma.dp)).background(cor).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = conteudo)
}

@Composable
fun Secao(texto: String, modifier: Modifier = Modifier) =
    Text(texto.uppercase(), modifier.padding(start = 4.dp, top = 6.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, letterSpacing = 0.9.sp)


/** Círculo do estado, na cor que diz se está tudo bem. */
@Composable
fun Selo(estado: EstadoBot, tamanho: Int = 84, icone: ImageVector? = null) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    val (bg, fg, icone0) = when (estado) {
        EstadoBot.CONECTADO -> Triple(m.primary, m.onPrimary, Icons.Rounded.Check)
        EstadoBot.CONECTANDO, EstadoBot.RECONECTANDO -> Triple(m.primaryContainer, m.onPrimaryContainer, Icons.Rounded.Sync)
        EstadoBot.DESCONECTADO -> Triple(e.surface3, m.onSurfaceVariant, Icons.Rounded.Pause)
        EstadoBot.PAUSADO -> Triple(e.warnC, e.onWarnC, Icons.Rounded.BatteryAlert)
        else -> Triple(e.dangerC, e.onDangerC, Icons.Rounded.WarningAmber)
    }
    Box(Modifier.size(tamanho.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icone ?: icone0, null, Modifier.size((tamanho * 0.5f).dp), tint = fg)
    }
}

@Composable
fun Interruptor(on: Boolean, label: String, aoMudar: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Switch(on, aoMudar, modifier.semantics { contentDescription = label })
}

/** Linha de lista plana, sem fundo: ícone, título, descrição e, no fim, seta ou interruptor. */
@Composable
fun Linha(icone: ImageVector, titulo: String, desc: String? = null, aviso: Boolean = false, perigo: Boolean = false, aoClicar: (() -> Unit)? = null, fim: @Composable (() -> Unit)? = null) {
    val e = LocalExtras.current; val m = MaterialTheme.colorScheme
    val corIc = when { perigo -> e.danger; aviso -> e.warn; else -> m.onSurfaceVariant }
    Row(
        Modifier.fillMaxWidth().then(if (aoClicar != null) Modifier.clickable(onClick = aoClicar) else Modifier).heightIn(min = 60.dp).padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icone, null, Modifier.size(24.dp), tint = corIc)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleSmall, color = if (perigo) e.danger else m.onSurface)
            if (desc != null) Text(desc, style = MaterialTheme.typography.bodySmall, color = if (aviso) e.warn else m.onSurfaceVariant)
        }
        if (fim != null) fim() else if (aoClicar != null) Icon(Icons.Rounded.ChevronRight, null, tint = m.onSurfaceVariant)
    }
}

@Composable
fun Grupo(titulo: String? = null, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (titulo != null) Secao(titulo)
        HorizontalDivider(color = LocalExtras.current.outlineS)
        Column { conteudo() }
    }
}

@Composable
fun Divisoria() = HorizontalDivider(color = LocalExtras.current.outlineS)

@Composable
fun Botao(texto: String, aoClicar: () -> Unit, modifier: Modifier = Modifier, ativo: Boolean = true, perigo: Boolean = false, icone: ImageVector? = null, cores: ButtonColors? = null) {
    val e = LocalExtras.current
    Button(aoClicar, modifier.heightIn(min = 52.dp), enabled = ativo, shape = RoundedCornerShape(28.dp),
        colors = cores ?: if (perigo) ButtonDefaults.buttonColors(containerColor = e.danger, contentColor = e.onDanger) else ButtonDefaults.buttonColors()) {
        if (icone != null) { Icon(icone, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun BotaoSuave(texto: String, aoClicar: () -> Unit, modifier: Modifier = Modifier, icone: ImageVector? = null) {
    FilledTonalButton(aoClicar, modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(28.dp)) {
        if (icone != null) { Icon(icone, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun Segmentado(opcoes: List<Pair<String, String>>, atual: String, aoMudar: (String) -> Unit, desc: String) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().semantics { contentDescription = desc }) {
        opcoes.forEachIndexed { i, (v, rot) ->
            SegmentedButton(atual == v, { aoMudar(v) }, SegmentedButtonDefaults.itemShape(i, opcoes.size), Modifier.heightIn(min = 48.dp)) { Text(rot, maxLines = 1, style = if (opcoes.size > 2) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge) }
        }
    }
}

@Composable
fun Tag(texto: String, cor: Color = MaterialTheme.colorScheme.primaryContainer, sobre: Color = MaterialTheme.colorScheme.onPrimaryContainer) {
    Text(texto, Modifier.clip(RoundedCornerShape(10.dp)).background(cor).padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = sobre)
}

@Composable
fun Modifier.verticalScrollCol(): Modifier = this.verticalScroll(rememberScrollState())
