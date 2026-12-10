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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    var editando by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { l.visitou("menu") }
    fun nome(s: Secao) = s.nome.ifBlank { tx(ctx, "pk.${s.id}") }
    val aliasMenu = pacotes.flatMap { it.cmds }.first { it.k == "menu" }.aliases.first()

    Column(Modifier.fillMaxSize()) {
        // Prévia fixa no topo: o que o grupo vai ver.
        Column(Modifier.background(m.background).padding(horizontal = 18.dp).padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("menu.previa"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = m.onSurfaceVariant)
                FilledTonalButton({ ampla = !ampla }, shape = RoundedCornerShape(24.dp), contentPadding = PaddingValues(horizontal = 16.dp)) { Text(t(if (ampla) "menu.reduzir" else "menu.ampliar"), style = MaterialTheme.typography.labelMedium) }
            }
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(e.chatBg).animateContentSize().heightIn(max = if (ampla) 440.dp else 200.dp).verticalScrollCol().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(prefixo + aliasMenu, Modifier.align(Alignment.End).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 6.dp)).background(m.primary).padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodyMedium, color = m.onPrimary)
                Column(Modifier.fillMaxWidth(0.92f).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 22.dp)).background(m.surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(abertura, style = MaterialTheme.typography.bodyMedium)
                    secoes.filter { it.vis }.forEach { s ->
                        val cs = pacotes.first { it.id == s.id }.cmds.filter { it.on && it.k in Catalogo.implementados }
                        if (cs.isNotEmpty()) {
                            Text(nome(s).uppercase(), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall, color = m.primary, letterSpacing = 0.8.sp)
                            cs.forEach { c -> Text(androidx.compose.ui.text.buildAnnotatedString {
                                withStyle(androidx.compose.ui.text.SpanStyle(fontFamily = FontFamily.Monospace, background = m.onSurface.copy(alpha = .12f))) { append(prefixo + c.aliases.first()) }
                                append(" - " + t("m.${c.k}")) }, Modifier.fillMaxWidth().heightIn(min = 32.dp).clickable { editando = c.k }.wrapContentHeight(Alignment.CenterVertically),
                                style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                    Text(t("menu.chamar"), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
                    Text(t("menu.rodape") + "\n" + studio.botcraft.dados.Atualizacao.LINK_REPO, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
                }
            }
            Text(t("menu.toque"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
        }
        Column(Modifier.weight(1f).verticalScrollCol().padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(t("menu.prefixo"), style = MaterialTheme.typography.titleSmall)
                Segmentado(listOf("!", ".", "/").map { it to it }, prefixo, { l.prefixo(it) }, t("menu.prefixo"))
            }
            OutlinedTextField(aberturaS ?: abertura, { l.abertura(it.ifBlank { null }) }, Modifier.fillMaxWidth(), label = { Text(t("menu.abertura")) }, minLines = 2, shape = RoundedCornerShape(22.dp))
            Text(t("menu.secoes"), style = MaterialTheme.typography.titleSmall)
            Text(t("menu.arrastar"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
            ListaArrastavel(secoes, { l.secoes(it) }, ::nome)
            TextButton({ l.restaurarMenu() }) { Icon(Icons.Rounded.RestartAlt, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(t("menu.restaurar")) }
            Spacer(Modifier.height(8.dp))
        }
    }
    editando?.let { k -> pacotes.flatMap { it.cmds }.firstOrNull { it.k == k }?.let { FolhaComando(it, prefixo, l) { editando = null } } }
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
                val (kc, ko) = corPacote(s.id)
                Box(Modifier.size(36.dp).clip(androidx.compose.foundation.shape.CircleShape).background(kc), contentAlignment = Alignment.Center) { Icon(iconeDe(s.id), null, Modifier.size(20.dp), tint = ko) }
                Spacer(Modifier.width(10.dp))
                androidx.compose.foundation.text.BasicTextField(nome(s), { v -> aoMudar(itens.map { if (it.id == s.id) it.copy(nome = v) else it }) }, Modifier.weight(1f).semantics { contentDescription = nome(s) },
                    singleLine = true, textStyle = MaterialTheme.typography.titleSmall.copy(color = m.onSurface), cursorBrush = androidx.compose.ui.graphics.SolidColor(m.primary))
                Interruptor(s.vis, t("menu.mostrar"), { v -> aoMudar(itens.map { if (it.id == s.id) it.copy(vis = v) else it }) })
            }
        }
    }
}
