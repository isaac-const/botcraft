package studio.botcraft.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import studio.botcraft.BuildConfig
import studio.botcraft.Loja
import studio.botcraft.dados.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Histórico das versões: o que mudou em cada uma, separado em novidades, melhorias, correções e avisos. */
@Composable
fun TelaNovidades(l: Loja) {
    val m = MaterialTheme.colorScheme
    val lista by l.historico.collectAsState(); val carregando by l.carregandoHistorico.collectAsState(); val erro by l.erroHistorico.collectAsState()
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    LaunchedEffect(Unit) { l.carregarHistorico() }
    val maisNovaDaLista = lista.firstOrNull()?.versao
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp, 8.dp, 18.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t("nv.intro", BuildConfig.VERSION_NAME), style = MaterialTheme.typography.bodyLarge, color = m.onSurfaceVariant)
                if (carregando) LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
                if (erro && !carregando) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CloudOff, null, Modifier.size(18.dp), tint = LocalExtras.current.warn)
                    Text(if (lista.isEmpty()) t("nv.erroVazio") else t("nv.erro"), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = LocalExtras.current.warn)
                    TextButton({ l.carregarHistorico() }) { Text(t("up.tentar")) }
                }
            }
        }
        if (lista.isEmpty() && !carregando && !erro) item { Text(t("nv.vazio"), style = MaterialTheme.typography.bodyMedium, color = m.onSurfaceVariant) }
        items(lista, key = { it.versao }) { v -> CartaoVersao(l, v, aberta = v.versao == maisNovaDaLista || v.versao == BuildConfig.VERSION_NAME || lista.indexOf(v) < 2) }
        item { TextButton({ uri.openUri(Atualizacao.LINK_REPO + "/releases") }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.OpenInNew, null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(t("nv.github")) } }
    }
}

@Composable
private fun CartaoVersao(l: Loja, v: Versao, aberta: Boolean) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    val instalada = v.versao == BuildConfig.VERSION_NAME
    val nova = Atualizacao.maisNova(v.versao, BuildConfig.VERSION_NAME)
    var aberto by rememberSaveable(v.versao) { mutableStateOf(aberta) }
    val fundo = if (nova) m.primaryContainer else e.surface2; val texto = if (nova) m.onPrimaryContainer else m.onSurface
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(fundo).animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable { aberto = !aberto }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("v" + v.versao, style = MaterialTheme.typography.titleLarge, color = texto)
                    if (instalada) Etiqueta(t("nv.instalada"), m.primary, m.onPrimary)
                    if (nova) Etiqueta(t("nv.nova"), m.onPrimaryContainer, m.primaryContainer)
                }
                val d = dataBonita(v.data); if (d != null) Text(d, style = MaterialTheme.typography.bodySmall, color = texto.copy(alpha = .7f))
            }
            Icon(if (aberto) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = texto.copy(alpha = .7f))
        }
        if (aberto) Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (v.secoes.isEmpty()) Text(t("nv.semNotas"), style = MaterialTheme.typography.bodyMedium, color = texto.copy(alpha = .7f))
            v.secoes.forEach { s -> BlocoNotas(s, texto, nova) }
            if (nova) AcaoAtualizar(l, v.nova(), m.onPrimaryContainer, m.primaryContainer, null, null)
        }
    }
}

@Composable
private fun BlocoNotas(s: SecaoNota, texto: Color, destaque: Boolean) {
    val m = MaterialTheme.colorScheme
    val (rotulo, cor) = when (s.tipo) {
        TipoNota.NOVO -> t("nv.novo") to m.primary; TipoNota.MELHORIA -> t("nv.melhorias") to m.tertiary
        TipoNota.CORRECAO -> t("nv.correcoes") to LocalExtras.current.warn; TipoNota.AVISO -> t("nv.avisos") to m.onSurfaceVariant; TipoNota.OUTRO -> t("nv.notas") to m.onSurfaceVariant
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(cor.copy(alpha = if (destaque) .28f else .18f)), contentAlignment = Alignment.Center) { Icon(iconeTipo(s.tipo), null, Modifier.size(16.dp), tint = if (destaque) texto else cor) }
            Text(rotulo, style = MaterialTheme.typography.titleSmall, color = texto)
        }
        s.itens.forEach { item ->
            Row(Modifier.padding(start = 34.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.padding(top = 8.dp).size(5.dp).clip(CircleShape).background(texto.copy(alpha = .5f)))
                Text(textoRico(item, texto), style = MaterialTheme.typography.bodyMedium, color = texto)
            }
        }
    }
}

@Composable
private fun Etiqueta(txt: String, fundo: Color, cor: Color) {
    Text(txt, Modifier.clip(RoundedCornerShape(10.dp)).background(fundo).padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, color = cor)
}

@Composable
private fun dataBonita(iso: String): String? {
    val loc = LocalConfiguration.current.locales[0]
    return runCatching { LocalDate.parse(iso.take(10)).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(loc)) }.getOrNull()
}
