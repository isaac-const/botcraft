package studio.botcraft.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import studio.botcraft.Loja
import studio.botcraft.dados.*

@Composable
fun TelaInicio(l: Loja, ir: (String) -> Unit) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    val estado by l.motor.estado.collectAsState(); val conectado by l.motor.conectado.collectAsState(); val numero by l.motor.numero.collectAsState()
    val bateriaOk by l.bateriaOk.collectAsState(); val cfg by l.cfg.collectAsState(); val pacotes by l.pacotes.collectAsState()
    val visto by l.vistoCmds.collectAsState(); val vistoMenu by l.vistoMenu.collectAsState()
    var folhaBateria by remember { mutableStateOf(false) }
    val todos = pacotes.flatMap { it.cmds }; val ligados = todos.count { it.on }
    val grupos by l.real.grupos.collectAsState(); val gruposAtivos = grupos.count { it.ativo }
    val passos = listOf(
        Triple("ck.conectar", conectado) { ir("conectar") }, Triple("ck.bateria", bateriaOk) { folhaBateria = true },
        Triple("ck.grupos", gruposAtivos > 0) { ir("grupos") },
        Triple("ck.comandos", visto) { ir("comandos") }, Triple("ck.menu", vistoMenu) { ir("menu") },
    )
    val feitos = passos.count { it.second }

    Column(Modifier.fillMaxSize().verticalScrollCol().padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // estado
        val ek = estado.name.lowercase()
        val corCartao = when (estado) { EstadoBot.CONECTADO -> m.primaryContainer; EstadoBot.PAUSADO -> e.warnC; EstadoBot.EXPIRADA, EstadoBot.RECUSADA -> e.dangerC; else -> e.surface2 }
        val corTexto = when (estado) { EstadoBot.CONECTADO -> m.onPrimaryContainer; EstadoBot.PAUSADO -> e.onWarnC; EstadoBot.EXPIRADA, EstadoBot.RECUSADA -> e.onDangerC; else -> m.onSurface }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(44.dp)).background(corCartao).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Selo(estado, 88)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t("est.$ek"), style = MaterialTheme.typography.displaySmall, color = corTexto)
                Text(if (estado == EstadoBot.CONECTADO) t("con.prontoD") else t("est.${ek}D"), style = MaterialTheme.typography.bodyLarge, color = corTexto)
            }
            val rotulo = t("est.${ek}A")
            if (conectado || estado == EstadoBot.EXPIRADA) Botao(rotulo, {
                when (estado) {
                    EstadoBot.CONECTADO, EstadoBot.CONECTANDO, EstadoBot.RECONECTANDO -> l.motor.pausar()
                    EstadoBot.EXPIRADA -> ir("conectar")
                    else -> l.motor.ligar()
                } }, Modifier.heightIn(min = 56.dp), cores = ButtonDefaults.buttonColors(containerColor = corTexto, contentColor = corCartao))
            else Botao(t("ck.conectar"), { ir("conectar") }, Modifier.heightIn(min = 56.dp))
            if (conectado && estado in listOf(EstadoBot.CONECTADO, EstadoBot.CONECTANDO, EstadoBot.RECONECTANDO)) {
                OutlinedButton({ l.motor.reiniciar() }, Modifier.heightIn(min = 52.dp), shape = RoundedCornerShape(28.dp), border = BorderStroke(1.5.dp, corTexto.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = corTexto)) {
                    Icon(Icons.Rounded.RestartAlt, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(t("ini.reiniciar"), style = MaterialTheme.typography.labelLarge)
                }
            }
            if (numero != null) Text(t("ini.numero") + ": " + numero, style = MaterialTheme.typography.bodySmall, color = corTexto)
        }

        val nova by l.nova.collectAsState(); val ign by l.ignorada.collectAsState()
        if (l.novaVisivel(nova, ign)) CartaoAtualizacao(nova!!, { l.ignorarNova() })

        if (!bateriaOk && conectado) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(e.warnC).clickable { folhaBateria = true }.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.BatteryAlert, null, tint = e.onWarnC); Text(t("ini.bateriaT"), style = MaterialTheme.typography.titleMedium, color = e.onWarnC) }
                Text(t("ini.bateriaD"), style = MaterialTheme.typography.bodyMedium, color = e.onWarnC)
                Text(t("ini.bateriaA"), style = MaterialTheme.typography.labelLarge, color = e.onWarnC)
            }
        }

        if (cfg.blocoChecklist && feitos < passos.size) {
            Cartao(forma = 44) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Anel(feitos, passos.size)
                    Column { Text(t("ck.titulo"), style = MaterialTheme.typography.titleLarge); Text(t("ck.n", feitos, passos.size), style = MaterialTheme.typography.bodyMedium, color = m.onSurfaceVariant) }
                }
                passos.forEach { (k, feito, acao) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(22.dp)).background(m.surface).clickable(enabled = !feito, onClick = acao).padding(6.dp, 6.dp, 12.dp, 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(if (feito) m.primary else m.primaryContainer), contentAlignment = Alignment.Center) {
                            Icon(if (feito) Icons.Rounded.Check else when (k) { "ck.conectar" -> Icons.Rounded.Link; "ck.bateria" -> Icons.Rounded.BatteryChargingFull; "ck.grupos" -> Icons.Rounded.Groups; "ck.comandos" -> Icons.Rounded.GridView; else -> Icons.Rounded.ChatBubble }, null, Modifier.size(22.dp), tint = if (feito) m.onPrimary else m.onPrimaryContainer)
                        }
                        Text(t(k), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = if (feito) m.onSurfaceVariant else m.onSurface)
                        if (feito) Text(t("ck.feito"), style = MaterialTheme.typography.labelMedium, color = m.onSurfaceVariant) else Icon(Icons.Rounded.ChevronRight, null, tint = m.onSurfaceVariant)
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Cartao(Modifier.weight(1f).clickable { ir("comandos") }) {
                Text(ligados.toString(), style = MaterialTheme.typography.displaySmall)
                Text(t("ini.comandos"), style = MaterialTheme.typography.labelLarge)
                Text("${t("ini.de")} ${todos.size}", style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
            }
            Cartao(Modifier.weight(1f).clickable { ir("grupos") }) {
                Text(if (conectado) gruposAtivos.toString() else "—", style = MaterialTheme.typography.displaySmall)
                Text(t("ini.grupos"), style = MaterialTheme.typography.labelLarge)
                Text(t("ini.gruposDica"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
            }
        }
        Cartao(Modifier.clickable { ir("prank") }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Rounded.TheaterComedy, null, tint = m.primary)
                Column(Modifier.weight(1f)) {
                    Text(t("pr.titulo"), style = MaterialTheme.typography.titleMedium)
                    Text(t("pr.cartaoD"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
                }
                Icon(Icons.Rounded.ChevronRight, null, tint = m.onSurfaceVariant)
            }
        }
        if (cfg.blocoRecentes && conectado) {
            val usos by l.real.usos.collectAsState(); val prefixo by l.prefixo.collectAsState(); val ctx = LocalContext.current
            Secao(t("ini.recentes"))
            if (usos.isEmpty()) Text(t("ini.recentesVazio", prefixo + "s"), style = MaterialTheme.typography.bodyMedium, color = m.onSurfaceVariant)
            else usos.forEach { (quando, k, onde) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Bolt, null, tint = m.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Text(if (onde.isBlank()) t("cmd.usouPriv", prefixo + k) else t("cmd.usouEm", prefixo + k, onde), style = MaterialTheme.typography.titleSmall)
                        Text(android.text.format.DateUtils.getRelativeTimeSpanString(quando, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString(), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (folhaBateria) FolhaBateria({ folhaBateria = false }, { l.bateriaResolvida(true); folhaBateria = false })
}

@Composable
private fun Anel(feitos: Int, total: Int) {
    val p = MaterialTheme.colorScheme.primary; val tr = LocalExtras.current.surface3
    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().rotate(-90f)) {
            val s = Stroke(6.dp.toPx(), cap = StrokeCap.Round); val i = 3.dp.toPx()
            val tam = androidx.compose.ui.geometry.Size(size.width - 2 * i, size.height - 2 * i); val off = androidx.compose.ui.geometry.Offset(i, i)
            drawArc(tr, 0f, 360f, false, off, tam, style = s)
            drawArc(p, 0f, 360f * feitos / total, false, off, tam, style = s)
        }
        Text("$feitos/$total", style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaBateria(fechar: () -> Unit, feito: () -> Unit) {
    val ctx = LocalContext.current
    ModalBottomSheet(fechar, shape = RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp)) {
        Column(Modifier.padding(horizontal = 22.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(t("ini.bateriaT"), style = MaterialTheme.typography.headlineSmall)
            Text(t("ini.bateriaD"), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Botao(t("aj.bateria"), {
                runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))) }
                    .onFailure { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                fechar()
            }, Modifier.fillMaxWidth(), icone = Icons.Rounded.BatteryChargingFull)
            TextButton(feito, Modifier.fillMaxWidth()) { Text(t("ini.bateriaOk")) }
        }
    }
}

/** Aviso de versão nova: número, novidades do release e o botão de baixar. */
@Composable
private fun CartaoAtualizacao(n: studio.botcraft.dados.Nova, ignorar: () -> Unit) {
    val m = MaterialTheme.colorScheme; val uri = androidx.compose.ui.platform.LocalUriHandler.current
    var aberto by remember { mutableStateOf(false) }
    val notas = studio.botcraft.dados.Atualizacao.limpar(n.notas)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(m.primaryContainer).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.SystemUpdate, null, tint = m.onPrimaryContainer)
            Text(t("up.titulo", n.versao), style = MaterialTheme.typography.titleMedium, color = m.onPrimaryContainer)
        }
        if (notas.isNotBlank()) {
            Text(t("up.novidades"), style = MaterialTheme.typography.labelLarge, color = m.onPrimaryContainer)
            Text(notas, Modifier.clickable { aberto = !aberto }, style = MaterialTheme.typography.bodyMedium, color = m.onPrimaryContainer, maxLines = if (aberto) Int.MAX_VALUE else 5, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button({ uri.openUri(n.apk ?: n.link) }, Modifier.heightIn(min = 44.dp), colors = ButtonDefaults.buttonColors(containerColor = m.onPrimaryContainer, contentColor = m.primaryContainer)) { Text(t("up.baixar")) }
            TextButton(ignorar) { Text(t("up.ignorar"), color = m.onPrimaryContainer) }
        }
    }
}
