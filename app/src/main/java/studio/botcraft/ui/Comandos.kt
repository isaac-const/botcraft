package studio.botcraft.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gitems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import studio.botcraft.Loja
import studio.botcraft.dados.*

@Composable
fun TelaComandos(l: Loja) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    val pacotes by l.pacotes.collectAsState(); val cfg by l.cfg.collectAsState(); val prefixo by l.prefixo.collectAsState()
    var pacote by rememberSaveable { mutableStateOf("fig") }
    var busca by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf("todos") }
    var editando by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { l.visitou("cmds") }

    val abas = listOf(Pacote("todos", pacotes.flatMap { it.cmds })) + pacotes
    val pk = abas.firstOrNull { it.id == pacote } ?: abas[1]
    val lista = (if (busca.isBlank()) pk.cmds else pacotes.flatMap { it.cmds }.filter { c -> tx(l.getApplication(), "c.${c.k}").contains(busca, true) || c.aliases.any { it.contains(busca, true) } })
        .filter { filtro == "todos" || (filtro == "on") == it.on }
    val dens = if (cfg.compacta) 4.dp else 8.dp
    val conflitos = remember(pacotes) { Catalogo.conflitos(pacotes) }
    val emConflito = remember(conflitos) { conflitos.values.flatten().toSet() }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(busca, { busca = it }, Modifier.fillMaxWidth(), placeholder = { Text(t("cmd.busca")) }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = { if (busca.isNotEmpty()) IconButton({ busca = "" }) { Icon(Icons.Rounded.Close, t("fechar")) } }, singleLine = true, shape = RoundedCornerShape(28.dp))
            if (conflitos.isNotEmpty()) {
                val (chamada, donos) = conflitos.entries.first()
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(m.errorContainer).clickable { editando = donos.first() }.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = m.onErrorContainer)
                    Column(Modifier.weight(1f)) {
                        Text(t("cmd.conflitoT"), style = MaterialTheme.typography.titleSmall, color = m.onErrorContainer)
                        Text(t("cmd.conflitoD", prefixo + chamada, donos.joinToString(", ") { prefixo + (pacotes.flatMap { p -> p.cmds }.first { c -> c.k == it }.aliases.first()) }), style = MaterialTheme.typography.bodySmall, color = m.onErrorContainer)
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(abas, key = { it.id }) { p ->
                    val (kc, ko) = corPacote(p.id); val sel = p.id == pacote
                    Row(Modifier.heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp)).background(if (sel) kc else e.surface2).then(if (!sel) Modifier.border(1.dp, e.outlineS, RoundedCornerShape(26.dp)) else Modifier)
                        .clickable { pacote = p.id; busca = "" }.padding(start = 8.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(36.dp).clip(CircleShape).background(if (sel) ko else kc), contentAlignment = Alignment.Center) { Icon(iconeDe(p.id), null, Modifier.size(20.dp), tint = if (sel) kc else ko) }
                        Text(t("pk.${p.id}"), style = MaterialTheme.typography.labelLarge, color = if (sel) ko else m.onSurface, maxLines = 1)
                        Tag("${p.cmds.count { it.on }}", if (sel) ko.copy(alpha = .15f) else e.surface3, if (sel) ko else m.onSurfaceVariant)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { Segmentado(listOf("todos" to t("cmd.f.todos"), "on" to t("cmd.f.on"), "off" to t("cmd.f.off")), filtro, { filtro = it }, t("cmd.f.todos")) }
                IconButton({ l.mudarCfg { it.copy(grade = !it.grade) } }, Modifier.size(48.dp)) { Icon(if (cfg.grade) Icons.Rounded.ViewList else Icons.Rounded.GridView, t("cmd.view")) }
            }
        }
        Spacer(Modifier.height(8.dp))
        val cab: @Composable () -> Unit = {
            if (busca.isBlank()) {
                val (kc, ko) = corPacote(pk.id); val todosOn = pk.cmds.all { it.on }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(kc).padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("pk.${pk.id}"), style = MaterialTheme.typography.titleLarge, color = ko)
                        Text(t("cmd.ligadosN", pk.cmds.count { it.on }, pk.cmds.size), style = MaterialTheme.typography.bodySmall, color = ko)
                    }
                    Text(t("cmd.pacoteTudo"), Modifier.widthIn(max = 70.dp).padding(end = 8.dp), style = MaterialTheme.typography.labelSmall, color = ko)
                    Interruptor(todosOn, t("cmd.pacoteTudo"), { l.ligarPacote(pk.id, it) })
                }
            }
        }
        if (lista.isEmpty()) Text(t("cmd.nenhum"), Modifier.padding(24.dp), color = m.onSurfaceVariant)
        else if (cfg.grade) LazyVerticalGrid(GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp, 0.dp, 18.dp, 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) }) { cab() }
            gitems(lista, key = { it.k }) { c -> CmdCard(c, pacotes.first { p -> p.cmds.any { it.k == c.k } }.id, prefixo, corPacote(pacotes.first { p -> p.cmds.any { it.k == c.k } }.id), true, c.k in emConflito, { l.ligarComando(c.k, it) }) { editando = c.k } }
        } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp, 0.dp, 18.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(dens)) {
            item { cab() }
            items(lista, key = { it.k }) { c -> CmdCard(c, pacotes.first { p -> p.cmds.any { it.k == c.k } }.id, prefixo, corPacote(pacotes.first { p -> p.cmds.any { it.k == c.k } }.id), false, c.k in emConflito, { l.ligarComando(c.k, it) }) { editando = c.k } }
        }
    }
    editando?.let { k -> pacotes.flatMap { it.cmds }.firstOrNull { it.k == k }?.let { FolhaComando(it, prefixo, l) { editando = null } } }
}

@Composable
private fun CmdCard(c: Comando, pacoteId: String, prefixo: String, cor: Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color>, grade: Boolean, conflito: Boolean, aoLigar: (Boolean) -> Unit, abrir: () -> Unit) {
    val e = LocalExtras.current; val m = MaterialTheme.colorScheme
    val futuro = c.k !in Catalogo.implementados
    val corpo: @Composable () -> Unit = {
        Text(prefixo + c.aliases.first(), style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace))
        Text(t("c.${c.k}"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant, maxLines = if (grade) 3 else 2)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { if (conflito) Tag(t("cmd.conflito"), m.error, m.onError); if (c.admin) Tag(t("cmd.admins")); if (futuro) Tag(t("cmd.futuro"), e.surface3, m.onSurfaceVariant) }
    }
    val ic: @Composable () -> Unit = { Box(Modifier.size(44.dp).clip(RoundedCornerShape(16.dp)).background(cor.first), contentAlignment = Alignment.Center) { Icon(iconeDe(pacoteId), null, Modifier.size(22.dp), tint = cor.second) } }
    if (grade) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(e.surface2).clickable(onClick = abrir).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { ic(); Spacer(Modifier.weight(1f)); Interruptor(c.on, c.aliases.first(), aoLigar) }
        corpo()
    } else Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(e.surface2).clickable(onClick = abrir).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ic(); Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { corpo() }; Interruptor(c.on, c.aliases.first(), aoLigar)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun FolhaComando(c: Comando, prefixo: String, l: Loja, fechar: () -> Unit) {
    val m = MaterialTheme.colorScheme
    var novo by remember { mutableStateOf("") }
    val todos by l.pacotes.collectAsState()
    val conflitos = Catalogo.conflitos(todos)
    // outro comando que já usa a chamada digitada (a mesma chamada em dois comandos deixa o bot sem saber qual atender)
    val dono = todos.flatMap { it.cmds }.firstOrNull { x -> x.k != c.k && novo.isNotBlank() && novo in x.aliases.map { it.lowercase() } }
    ModalBottomSheet(fechar, shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(prefixo + c.aliases.first(), style = MaterialTheme.typography.headlineSmall.copy(fontFamily = FontFamily.Monospace))
            Text(t("c.${c.k}"), style = MaterialTheme.typography.bodyLarge, color = m.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) { Text(t("cmd.ligado"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall); Interruptor(c.on, t("cmd.ligado"), { l.ligarComando(c.k, it) }) }
            Text(t("cmd.quem"), style = MaterialTheme.typography.titleSmall)
            Segmentado(listOf("todos" to t("cmd.todos"), "admin" to t("cmd.admins")), if (c.admin) "admin" else "todos", { v -> l.editar { x -> if (x.k == c.k) x.copy(admin = v == "admin") else x } }, t("cmd.quem"))
            Text(t("cmd.apelidos"), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                c.aliases.forEach { a -> InputChip(false, { if (c.aliases.size > 1) l.editar { x -> if (x.k == c.k) x.copy(aliases = x.aliases - a) else x } }, { Text(prefixo + a, color = if (conflitos.containsKey(a.lowercase())) m.error else m.onSurface) },
                    trailingIcon = { if (c.aliases.size > 1) Icon(Icons.Rounded.Close, t("cmd.remover"), Modifier.size(18.dp)) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(novo, { novo = it.lowercase().filter { ch -> ch.isLetterOrDigit() }.take(16) }, Modifier.weight(1f), label = { Text(t("cmd.novoApelido")) }, singleLine = true, shape = RoundedCornerShape(22.dp), isError = dono != null,
                    supportingText = { if (dono != null) Text(t("cmd.apelidoUsado", prefixo + dono.aliases.first())) })
                BotaoSuave(t("cmd.add"), { if (novo.isNotBlank() && novo !in c.aliases && dono == null) { l.editar { x -> if (x.k == c.k) x.copy(aliases = x.aliases + novo) else x }; novo = "" } })
            }
        }
    }
}
