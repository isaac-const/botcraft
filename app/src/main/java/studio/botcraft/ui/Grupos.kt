package studio.botcraft.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import studio.botcraft.Loja
import studio.botcraft.dados.EstadoBot
import studio.botcraft.dados.GrupoWa

/** Escolha dos grupos onde o bot responde. Em conversa privada ele sempre funciona; em grupo só onde estiver ligado aqui (ou com !ativar). */
@Composable
fun TelaGrupos(l: Loja) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    val grupos by l.real.grupos.collectAsState(); val erro by l.real.gruposErro.collectAsState()
    val conectado by l.motor.conectado.collectAsState(); val estado by l.motor.estado.collectAsState()
    var busca by rememberSaveable { mutableStateOf("") }
    var confirmar by remember { mutableStateOf(false) }
    val ativos = grupos.count { it.ativo }
    val lista = grupos.filter { busca.isBlank() || it.nome.contains(busca, true) }
    val prefixo by l.prefixo.collectAsState()

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        item {
            Cartao {
                Text(t("gr.intro"), style = MaterialTheme.typography.bodyLarge)
                Text(t("gr.dica", prefixo + t("an.ativar").substringBefore(","), prefixo + t("an.desativar").substringBefore(",")), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
            }
        }
        if (!conectado) item { Aviso(t("gr.semConexao")) }
        else {
            if (estado != EstadoBot.CONECTADO) item { Aviso(t("gr.botOff")) }
            if (erro) item { Aviso(t("gr.erro")) }
            item {
                OutlinedTextField(busca, { busca = it }, Modifier.fillMaxWidth(), placeholder = { Text(t("gr.busca")) }, leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    trailingIcon = { if (busca.isNotEmpty()) IconButton({ busca = "" }) { Icon(Icons.Rounded.Close, t("fechar")) } }, singleLine = true, shape = RoundedCornerShape(28.dp))
            }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(t("gr.contagem", ativos, grupos.size), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    if (ativos > 0) TextButton({ confirmar = true }) { Text(t("gr.desligarTodos")) }
                    IconButton({ l.real.atualizarGrupos() }) { Icon(Icons.Rounded.Refresh, t("gr.atualizar")) }
                }
            }
            if (grupos.isEmpty()) item { Text(t("gr.vazio"), style = MaterialTheme.typography.bodyMedium, color = m.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp)) }
            else if (lista.isEmpty()) item { Text(t("gr.semResultado"), style = MaterialTheme.typography.bodyMedium, color = m.onSurfaceVariant, modifier = Modifier.padding(vertical = 12.dp)) }
            items(lista, key = { it.id }) { g -> LinhaGrupo(g) { l.real.ligarGrupo(g.id, it) } }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
    if (confirmar) AlertDialog(onDismissRequest = { confirmar = false },
        title = { Text(t("gr.desligarTodos")) }, text = { Text(t("gr.desligarTodosD", ativos)) },
        confirmButton = { TextButton({ l.real.desligarTodosGrupos(); confirmar = false }) { Text(t("gr.desligarTodos")) } },
        dismissButton = { TextButton({ confirmar = false }) { Text(t("con.cancelar")) } })
}

@Composable
fun Aviso(texto: String) {
    val e = LocalExtras.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(e.warnC).padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.Info, null, tint = e.onWarnC); Text(texto, style = MaterialTheme.typography.bodyMedium, color = e.onWarnC)
    }
}

@Composable
private fun LinhaGrupo(g: GrupoWa, aoMudar: (Boolean) -> Unit) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    val nome = g.nome.ifBlank { t("gr.semNome") }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(if (g.ativo) m.primaryContainer else e.surface2).clickable { aoMudar(!g.ativo) }.padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(if (g.ativo) m.primary else e.surface3), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Groups, null, Modifier.size(24.dp), tint = if (g.ativo) m.onPrimary else m.onSurfaceVariant)
        }
        Column(Modifier.weight(1f)) {
            Text(nome, style = MaterialTheme.typography.titleSmall, color = if (g.ativo) m.onPrimaryContainer else m.onSurface, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(if (g.ativo) t("gr.ligado", g.membros) else t("gr.membros", g.membros), style = MaterialTheme.typography.bodySmall, color = if (g.ativo) m.onPrimaryContainer else m.onSurfaceVariant)
        }
        Interruptor(g.ativo, t("gr.interruptor", nome), aoMudar)
    }
}
