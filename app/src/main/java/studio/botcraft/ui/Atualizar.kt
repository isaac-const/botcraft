package studio.botcraft.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import studio.botcraft.BuildConfig
import studio.botcraft.Loja
import studio.botcraft.dados.*
import java.util.Locale

/** Texto simples com `código` e **negrito** desenhados (as notas dos releases usam isso). */
@Composable
fun textoRico(s: String, corCodigo: androidx.compose.ui.graphics.Color): androidx.compose.ui.text.AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < s.length) {
        when {
            s[i] == '`' && s.indexOf('`', i + 1) > i -> { val f = s.indexOf('`', i + 1); withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = corCodigo.copy(alpha = .14f))) { append(s.substring(i + 1, f)) }; i = f + 1 }
            s.startsWith("**", i) && s.indexOf("**", i + 2) > i -> { val f = s.indexOf("**", i + 2); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(s.substring(i + 2, f)) }; i = f + 2 }
            else -> { append(s[i]); i++ }
        }
    }
}

private fun mb(b: Long) = String.format(Locale.getDefault(), "%.1f", b / 1_048_576.0)

/** Cartão de versão nova na tela Início: o que mudou em resumo e o botão que baixa e instala sem sair do app. */
@Composable
fun CartaoAtualizacao(l: Loja, n: Nova, aoVer: () -> Unit, ignorar: () -> Unit) {
    val m = MaterialTheme.colorScheme
    val secoes = remember(n.notas) { Notas.ler(n.notas) }
    val resumo = remember(secoes) { secoes.filter { it.tipo == TipoNota.NOVO || it.tipo == TipoNota.CORRECAO || it.tipo == TipoNota.MELHORIA }.flatMap { s -> s.itens.map { s.tipo to it } }.take(3) }
    val mais = remember(secoes) { secoes.sumOf { it.itens.size } - resumo.size }
    val est by Atualizador.estado.collectAsState()
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(m.primaryContainer).padding(20.dp).animateContentSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconeProgresso(est)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(t("up.titulo", n.versao), style = MaterialTheme.typography.titleLarge, color = m.onPrimaryContainer)
                Text(t("up.de", BuildConfig.VERSION_NAME, n.versao), style = MaterialTheme.typography.bodySmall, color = m.onPrimaryContainer.copy(alpha = .75f))
            }
        }
        if (est is EstadoAtu.Ocioso && resumo.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                resumo.forEach { (tipo, txt) ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        Icon(iconeTipo(tipo), null, Modifier.size(18.dp).padding(top = 2.dp), tint = m.onPrimaryContainer)
                        Text(textoRico(txt, m.onPrimaryContainer), style = MaterialTheme.typography.bodyMedium, color = m.onPrimaryContainer, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                if (mais > 0) Text(t("up.maisItens", mais), style = MaterialTheme.typography.labelMedium, color = m.onPrimaryContainer.copy(alpha = .75f), modifier = Modifier.padding(start = 26.dp))
            }
        }
        AcaoAtualizar(l, n, m.onPrimaryContainer, m.primaryContainer, aoVer, ignorar)
    }
}

/** Círculo com o ícone da atualização; durante o download vira um anel que enche. */
@Composable
private fun IconeProgresso(est: EstadoAtu) {
    val m = MaterialTheme.colorScheme
    val alvo = if (est is EstadoAtu.Baixando && est.total > 0) est.feito.toFloat() / est.total else 0f
    val p by animateFloatAsState(alvo, label = "down")
    Box(Modifier.size(56.dp).clip(CircleShape).background(m.primary), contentAlignment = Alignment.Center) {
        when (est) {
            is EstadoAtu.Baixando -> {
                if (est.total > 0) CircularProgressIndicator({ p }, Modifier.size(56.dp), color = m.onPrimary, trackColor = m.onPrimary.copy(alpha = .25f), strokeWidth = 4.dp)
                else CircularProgressIndicator(Modifier.size(56.dp), color = m.onPrimary, strokeWidth = 4.dp)
                Icon(Icons.Rounded.ArrowDownward, null, tint = m.onPrimary)
            }
            is EstadoAtu.Instalando, is EstadoAtu.Pronto -> { CircularProgressIndicator(Modifier.size(56.dp), color = m.onPrimary, strokeWidth = 4.dp); Icon(Icons.Rounded.SystemUpdate, null, tint = m.onPrimary) }
            is EstadoAtu.Erro -> Icon(Icons.Rounded.ErrorOutline, null, tint = m.onPrimary)
            else -> Icon(Icons.Rounded.SystemUpdate, null, tint = m.onPrimary)
        }
    }
}

fun iconeTipo(t: TipoNota) = when (t) {
    TipoNota.NOVO -> Icons.Rounded.AutoAwesome; TipoNota.MELHORIA -> Icons.Rounded.Tune; TipoNota.CORRECAO -> Icons.Rounded.BugReport
    TipoNota.AVISO -> Icons.Rounded.Info; TipoNota.OUTRO -> Icons.Rounded.Notes
}

/** Botões e andamento da atualização: serve para o cartão da Início e para a tela Novidades. */
@Composable
fun AcaoAtualizar(l: Loja, n: Nova, cor: androidx.compose.ui.graphics.Color, fundo: androidx.compose.ui.graphics.Color, aoVer: (() -> Unit)?, ignorar: (() -> Unit)?) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val est by Atualizador.estado.collectAsState()
    val cheio = ButtonDefaults.buttonColors(containerColor = cor, contentColor = fundo)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        when (val e = est) {
            is EstadoAtu.Baixando -> {
                val p by animateFloatAsState(if (e.total > 0) e.feito.toFloat() / e.total else 0f, label = "barra")
                if (e.total > 0) LinearProgressIndicator({ p }, Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), color = cor, trackColor = cor.copy(alpha = .2f), strokeCap = androidx.compose.ui.graphics.StrokeCap.Round)
                else LinearProgressIndicator(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), color = cor, trackColor = cor.copy(alpha = .2f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (e.total > 0) t("up.baixando", "${(p * 100).toInt()}%", mb(e.feito), mb(e.total)) else t("up.baixandoSem", mb(e.feito)), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = cor)
                    if (e.velocidade > 0) Text(t("up.vel", mb(e.velocidade)), style = MaterialTheme.typography.labelMedium, color = cor.copy(alpha = .75f))
                }
                TextButton({ l.atualizador.cancelar() }) { Text(t("con.cancelar"), color = cor) }
            }
            is EstadoAtu.Pronto, is EstadoAtu.Instalando -> {
                LinearProgressIndicator(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), color = cor, trackColor = cor.copy(alpha = .2f))
                Text(t("up.instalando"), style = MaterialTheme.typography.bodyMedium, color = cor)
            }
            is EstadoAtu.Permissao -> {
                Text(t("up.permissao"), style = MaterialTheme.typography.bodyMedium, color = cor)
                Button({ l.atualizador.atualizar(n) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(28.dp), colors = cheio) { Icon(Icons.Rounded.Settings, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(t("up.permitir"), style = MaterialTheme.typography.labelLarge) }
            }
            is EstadoAtu.Erro -> {
                Text(t(e.chave, e.detalhe ?: ""), style = MaterialTheme.typography.bodyMedium, color = cor)
                Button({ l.atualizador.zerar(); l.atualizador.atualizar(n) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(28.dp), colors = cheio) { Icon(Icons.Rounded.Refresh, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(t("up.tentar"), style = MaterialTheme.typography.labelLarge) }
                if (n.apk != null) TextButton({ uri.openUri(n.link) }) { Text(t("up.abrirSite"), color = cor) }
            }
            is EstadoAtu.Ocioso -> {
                Button({ if (n.apk != null) l.atualizador.atualizar(n) else uri.openUri(n.link) }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(28.dp), colors = cheio) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(t(if (n.apk != null) "up.atualizar" else "up.baixar"), style = MaterialTheme.typography.labelLarge)
                }
                if (aoVer != null || ignorar != null) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (aoVer != null) TextButton(aoVer) { Icon(Icons.Rounded.NewReleases, null, Modifier.size(18.dp), tint = cor); Spacer(Modifier.width(6.dp)); Text(t("up.verNovidades"), color = cor) }
                    if (ignorar != null) TextButton(ignorar) { Text(t("up.ignorar"), color = cor.copy(alpha = .8f)) }
                }
            }
        }
    }
}
