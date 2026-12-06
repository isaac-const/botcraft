package studio.botcraft.ui

import androidx.compose.ui.draw.clip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.collectLatest
import studio.botcraft.motor.Motor

@Composable
fun TelaConectar(motor: Motor, aoPronto: () -> Unit) {
    val m = MaterialTheme.colorScheme
    val codigo by motor.codigo.collectAsState(); val conectado by motor.conectado.collectAsState(); val erro by motor.erro.collectAsState()
    var numero by rememberSaveable { mutableStateOf("") }
    var ddi by rememberSaveable { mutableStateOf("55") }
    fun completo() = ddi + numero
    var pediu by rememberSaveable { mutableStateOf(false) }
    val passo = when { conectado -> 3; pediu && (codigo != null || erro == null) -> 2; else -> 1 }
    LaunchedEffect(erro) { if (erro != null) pediu = false }
    val clip = LocalClipboardManager.current
    var copiado by remember { mutableStateOf(false) }
    var digitei by remember(codigo) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScrollCol().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(t("con.passo", passo), style = MaterialTheme.typography.labelMedium, color = m.onSurfaceVariant)
        Passos(passo)
        when (passo) {
            1 -> {
                Text(t("con.p1"), style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(ddi, { ddi = it.filter { c -> c.isDigit() }.take(3) }, Modifier.width(96.dp), label = { Text(t("con.pais")) },
                        singleLine = true, shape = RoundedCornerShape(22.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), prefix = { Text("+") })
                    OutlinedTextField(numero, { numero = it.filter { c -> c.isDigit() }.take(13) }, Modifier.weight(1f), label = { Text(t("con.numero")) },
                        placeholder = { Text("86 99999 8888") }, singleLine = true, shape = RoundedCornerShape(22.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
                }
                if (erro != null) {
                    Text(t("con.erroCodigo"), color = LocalExtras.current.danger, style = MaterialTheme.typography.bodyMedium)
                    val motivo = erro!!.substringAfter("codigo:", "")
                    if (motivo.isNotBlank()) Text(motivo, color = m.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
                Botao(t("con.gerar"), { pediu = true; motor.gerarCodigo(completo()) }, Modifier.fillMaxWidth(), ativo = ddi.isNotEmpty() && numero.length >= if (ddi == "55") 10 else 6)
            }
            2 -> {
                Text(t("con.p2"), style = MaterialTheme.typography.headlineSmall)
                if (codigo == null) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp); Text(t("est.conectandoD")) }
                else {
                    val c = codigo!!
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                        c.forEachIndexed { i, ch ->
                            if (i == 4) Text("-", style = MaterialTheme.typography.headlineSmall, color = m.onSurfaceVariant)
                            Box(Modifier.width(34.dp).height(52.dp).clip(RoundedCornerShape(12.dp)).background(m.primaryContainer), contentAlignment = Alignment.Center) {
                                Text(ch.toString(), fontSize = 26.sp, fontFamily = FontFamily.Monospace, color = m.onPrimaryContainer)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BotaoSuave(if (copiado) t("con.copiado") else t("con.copiar"), { clip.setText(AnnotatedString(c)); copiado = true }, Modifier.weight(1f), Icons.Rounded.ContentCopy)
                        BotaoSuave(t("con.novo"), { copiado = false; motor.gerarCodigo(completo()) }, Modifier.weight(1f), Icons.Rounded.Refresh)
                    }
                    Cartao { listOf("con.s1", "con.s2", "con.s3", "con.s4").forEachIndexed { i, k ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(26.dp).clip(CircleShape).background(m.primary), contentAlignment = Alignment.Center) { Text("${i + 1}", color = m.onPrimary, style = MaterialTheme.typography.labelMedium) }
                            Text(t(k), style = MaterialTheme.typography.bodyLarge)
                        } } }
                    if (digitei) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp); Text(t("est.conectandoD"), style = MaterialTheme.typography.bodyMedium) }
                    else Botao(t("con.digitei"), { digitei = true }, Modifier.fillMaxWidth())
                    Text(t("con.dica"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
                }
                TextButton({ pediu = false; motor.desconectar() }) { Text(t("con.cancelar")) }
            }
            else -> {
                Selo(studio.botcraft.dados.EstadoBot.CONECTADO, 96)
                Text(t("con.pronto"), style = MaterialTheme.typography.displaySmall)
                Text(t("con.prontoD"), style = MaterialTheme.typography.bodyLarge, color = m.onSurfaceVariant)
                Botao(t("con.irInicio"), aoPronto, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Passos(atual: Int) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    Row(Modifier.fillMaxWidth()) {
        listOf("con.st1", "con.st2", "con.st3").forEachIndexed { i, k ->
            val n = i + 1; val feito = n < atual; val ag = n == atual
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(3.dp).background(if (i == 0) androidx.compose.ui.graphics.Color.Transparent else if (n <= atual) m.primary else e.surface3))
                    Box(Modifier.size(38.dp).clip(CircleShape).background(if (feito) m.primary else if (ag) m.primaryContainer else e.surface3)
                        .then(if (ag) Modifier.border(3.dp, m.primary, CircleShape) else Modifier), contentAlignment = Alignment.Center) {
                        if (feito) Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), tint = m.onPrimary) else Text("$n", style = MaterialTheme.typography.labelLarge, color = if (ag) m.onPrimaryContainer else m.onSurfaceVariant)
                    }
                    Box(Modifier.weight(1f).height(3.dp).background(if (i == 2) androidx.compose.ui.graphics.Color.Transparent else if (n < atual) m.primary else e.surface3))
                }
                Text(t(k), style = MaterialTheme.typography.labelMedium, color = if (ag) m.onSurface else m.onSurfaceVariant)
            }
        }
    }
}
