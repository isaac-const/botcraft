package studio.botcraft.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import studio.botcraft.Loja
import studio.botcraft.dados.*
import kotlin.math.roundToInt

@Composable
fun TelaMenu(l: Loja) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current; val ctx = LocalContext.current
    val secoes by l.secoes.collectAsState(); val pacotes by l.pacotes.collectAsState(); val prefixo by l.prefixo.collectAsState(); val aberturaS by l.abertura.collectAsState()
    val abertura = aberturaS ?: t("menu.padrao")
    var ampla by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { l.visitou("menu") }
    fun nome(s: Secao) = s.nome.ifBlank { tx(ctx, "pk.${s.id}") }

    Column(Modifier.fillMaxSize().verticalScrollCol().padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // prévia do que o grupo vai ver
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("menu.previa"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton({ ampla = !ampla }) { Icon(if (ampla) Icons.Rounded.UnfoldLess else Icons.Rounded.UnfoldMore, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(t(if (ampla) "menu.reduzir" else "menu.ampliar")) }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomEnd = 22.dp, bottomStart = 22.dp)).background(e.chatBg).padding(14.dp)
            .animateContentSize().heightIn(max = if (ampla) 460.dp else 190.dp).verticalScrollCol(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(abertura, style = MaterialTheme.typography.bodyMedium)
            secoes.filter { it.vis }.forEach { s ->
                val cs = pacotes.first { it.id == s.id }.cmds.filter { it.on }
                if (cs.isNotEmpty()) {
                    Text(nome(s), style = MaterialTheme.typography.labelLarge, color = m.primary)
                    Text(cs.joinToString("  ") { prefixo + it.aliases.first() }, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace))
                }
            }
            Text(t("menu.chamar"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
        }

        OutlinedTextField(prefixo, { if (it.length <= 2) l.prefixo(it.ifBlank { "!" }) }, Modifier.fillMaxWidth(), label = { Text(t("menu.prefixo")) }, singleLine = true, shape = RoundedCornerShape(22.dp))
        OutlinedTextField(aberturaS ?: "", { l.abertura(it.ifBlank { null }) }, Modifier.fillMaxWidth(), label = { Text(t("menu.abertura")) }, placeholder = { Text(t("menu.padrao")) }, minLines = 2, shape = RoundedCornerShape(22.dp))

        Secao(t("menu.secoes"))
        Text(t("menu.arrastar"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
        ListaArrastavel(secoes, { l.secoes(it) }, ::nome)
        TextButton({ l.restaurarMenu() }) { Icon(Icons.Rounded.RestartAlt, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(t("menu.restaurar")) }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ListaArrastavel(itens: List<Secao>, aoMudar: (List<Secao>) -> Unit, nome: (Secao) -> String) {
    val e = LocalExtras.current; val m = MaterialTheme.colorScheme
    val subir = t("menu.subir"); val descer = t("menu.descer")
    var alturaPx by remember { mutableIntStateOf(0) }
    var arrastando by remember { mutableIntStateOf(-1) }
    var deslocamento by remember { mutableFloatStateOf(0f) }
    val espaco = with(LocalDensity.current) { 8.dp.toPx() }
    val passo = alturaPx + espaco
    val alvo = if (arrastando >= 0 && passo > 0) (arrastando + (deslocamento / passo).roundToInt()).coerceIn(0, itens.lastIndex) else -1

    fun mover(de: Int, para: Int) { if (de != para && para in itens.indices) aoMudar(itens.toMutableList().apply { add(para, removeAt(de)) }) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        itens.forEachIndexed { i, s ->
            val desloc = when {
                i == arrastando -> deslocamento
                arrastando >= 0 && arrastando < alvo && i in (arrastando + 1)..alvo -> -passo
                arrastando >= 0 && arrastando > alvo && i in alvo until arrastando -> passo
                else -> 0f
            }
            Row(Modifier.fillMaxWidth().onSizeChanged { if (i == 0) alturaPx = it.height }.zIndex(if (i == arrastando) 1f else 0f)
                .offset { IntOffset(0, desloc.roundToInt()) }
                .then(if (i == arrastando) Modifier.shadow(10.dp, RoundedCornerShape(28.dp)) else Modifier)
                .clip(RoundedCornerShape(28.dp)).background(if (i == arrastando) m.surface else e.surface2).padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp)
                .semantics { customActions = listOf(
                    CustomAccessibilityAction(subir) { mover(i, i - 1); true },
                    CustomAccessibilityAction(descer) { mover(i, i + 1); true }) },
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).pointerInput(itens.size, i) {
                    detectDragGestures(onDragStart = { arrastando = i; deslocamento = 0f },
                        onDrag = { c, d: Offset -> c.consume(); deslocamento += d.y },
                        onDragEnd = { mover(i, alvo.coerceAtLeast(0)); arrastando = -1; deslocamento = 0f },
                        onDragCancel = { arrastando = -1; deslocamento = 0f })
                }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.DragIndicator, t("menu.arrastar"), tint = m.onSurfaceVariant) }
                Text(nome(s), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                IconButton({ mover(i, i - 1) }, enabled = i > 0) { Icon(Icons.Rounded.KeyboardArrowUp, t("menu.subir")) }
                IconButton({ mover(i, i + 1) }, enabled = i < itens.lastIndex) { Icon(Icons.Rounded.KeyboardArrowDown, t("menu.descer")) }
                Interruptor(s.vis, t("menu.mostrar"), { v -> aoMudar(itens.map { if (it.id == s.id) it.copy(vis = v) else it }) })
            }
        }
    }
}
