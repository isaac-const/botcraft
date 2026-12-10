package studio.botcraft.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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

/**
 * Prank: o bot responde num grupo ou numa conversa privada citando uma mensagem que a pessoa escolhida nunca escreveu.
 * Você escolhe o grupo (ou a conversa privada) e a pessoa, escreve o que ela "disse" e a sua resposta; o Node manda a resposta citando a frase falsa.
 */
@Composable
fun TelaPrank(l: Loja, aoMensagem: (String) -> Unit) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    val grupos by l.real.grupos.collectAsState(); val part by l.real.participantes.collectAsState(); val partErro by l.real.participantesErro.collectAsState()
    val resultado by l.real.prankResultado.collectAsState()
    val conectado by l.motor.conectado.collectAsState(); val estado by l.motor.estado.collectAsState()
    var grupoId by rememberSaveable { mutableStateOf<String?>(null) }
    var pessoaJid by rememberSaveable { mutableStateOf<String?>(null) }
    var falsa by rememberSaveable { mutableStateOf("") }
    var resposta by rememberSaveable { mutableStateOf("") }
    var confirmar by remember { mutableStateOf(false) }
    var pedido by remember { mutableStateOf<String?>(null) }
    var numero by rememberSaveable { mutableStateOf("") }
    val privado = grupoId == PRIVADO
    val grupo = grupos.firstOrNull { it.id == grupoId }
    val nomeConversa = if (privado) t("pr.privado") else grupo?.nome
    val pessoas = part?.takeIf { it.first == grupoId }?.second.orEmpty()
    // Na conversa privada dá para digitar um número (DDD + número; sem o código do país, entra o 55).
    val digitos = numero.filter { it.isDigit() }
    val jidNumero = if (privado && digitos.length in 10..13) (if (digitos.length <= 11) "55$digitos" else digitos) + "@s.whatsapp.net" else null
    val pessoa = if (jidNumero != null) studio.botcraft.dados.ParticipanteWa(jidNumero, "+" + jidNumero.substringBefore('@'), false) else pessoas.firstOrNull { it.jid == pessoaJid }
    val pronto = (grupo != null || privado) && pessoa != null && falsa.isNotBlank() && resposta.isNotBlank() && estado == EstadoBot.CONECTADO
    val ok = t("pr.enviado"); val falhou = t("pr.falhou")

    LaunchedEffect(resultado) {
        val r = resultado ?: return@LaunchedEffect
        if (r.first != pedido) return@LaunchedEffect
        pedido = null
        if (r.second == null) { aoMensagem(ok); falsa = ""; resposta = "" } else aoMensagem(falhou + " " + r.second)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Cartao {
            Text(t("pr.intro"), style = MaterialTheme.typography.bodyLarge)
            Text(t("pr.dica"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
        }
        if (!conectado) { Aviso(t("gr.semConexao")); return@Column }
        if (estado != EstadoBot.CONECTADO) Aviso(t("gr.botOff"))

        Seletor(t("pr.grupo"), nomeConversa ?: "", t("pr.escolherGrupo"), Icons.Rounded.Groups, listOf(PRIVADO to t("pr.privado")) + grupos.map { it.id to it.nome }, grupoId) { id ->
            if (id != grupoId) { grupoId = id; pessoaJid = null; numero = ""; l.real.pedirParticipantes(id) }
        }
        if (grupo != null || privado) {
            val carregando = pessoas.isEmpty() && !partErro && part?.first != grupoId
            Seletor(t("pr.pessoa"), pessoa?.nome ?: "", if (carregando) t("pr.carregando") else t("pr.escolherPessoa"), Icons.Rounded.Person,
                pessoas.map { it.jid to (if (it.admin) it.nome + " · " + t("pr.admin") else it.nome) }, pessoaJid, habilitado = pessoas.isNotEmpty()) { pessoaJid = it; numero = "" }
            if (partErro) Aviso(t("pr.erroPessoas"))
            if (privado) {
                if (pessoas.isEmpty() && !carregando) Text(t("pr.semContatos"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
                OutlinedTextField(numero, { numero = it.filter { c -> c.isDigit() || c in "+ ()-" }.take(20); if (numero.isNotBlank()) pessoaJid = null }, Modifier.fillMaxWidth(),
                    label = { Text(t("pr.numero")) }, placeholder = { Text(t("pr.numeroEx")) }, singleLine = true, shape = RoundedCornerShape(28.dp), leadingIcon = { Icon(Icons.Rounded.Phone, null) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone))
            }
        }
        OutlinedTextField(falsa, { if (it.length <= 500) falsa = it }, Modifier.fillMaxWidth(), label = { Text(t("pr.falsa")) }, placeholder = { Text(t("pr.falsaEx")) },
            minLines = 2, shape = RoundedCornerShape(20.dp), supportingText = { Text("${falsa.length}/500") })
        OutlinedTextField(resposta, { if (it.length <= 500) resposta = it }, Modifier.fillMaxWidth(), label = { Text(t("pr.resposta")) }, placeholder = { Text(t("pr.respostaEx")) },
            minLines = 2, shape = RoundedCornerShape(20.dp), supportingText = { Text("${resposta.length}/500") })

        if (falsa.isNotBlank()) {
            Secao(t("pr.previa"))
            Previa(pessoa?.nome ?: t("pr.pessoa"), falsa, resposta)
        }
        Button({ confirmar = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = pronto && pedido == null, shape = RoundedCornerShape(28.dp)) {
            if (pedido != null) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = m.onPrimary)
            else { Icon(Icons.Rounded.Send, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Text(t("pr.enviar")) }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (confirmar && (grupo != null || privado) && pessoa != null) AlertDialog({ confirmar = false }, title = { Text(t("pr.confirmarT")) },
        text = { Text(if (privado) t("pr.confirmarPv", pessoa.nome) else t("pr.confirmarD", grupo!!.nome, pessoa.nome)) },
        confirmButton = { TextButton({ confirmar = false; pedido = l.real.enviarPrank(if (privado) pessoa.jid else grupo!!.id, pessoa.jid, falsa.trim(), resposta.trim()) }) { Text(t("pr.enviar")) } },
        dismissButton = { TextButton({ confirmar = false }) { Text(t("con.cancelar")) } })
}

/** Id que representa "conversa privada" na lista de conversas (o Node trata como caso especial). */
private const val PRIVADO = "privado"

/** Como vai aparecer na conversa: a frase falsa citada e a sua resposta embaixo. */
@Composable
private fun Previa(nome: String, falsa: String, resposta: String) {
    val m = MaterialTheme.colorScheme; val e = LocalExtras.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(e.surface2).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(m.primaryContainer.copy(alpha = .35f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(nome, style = MaterialTheme.typography.labelLarge, color = m.primary)
            Text(falsa, style = MaterialTheme.typography.bodyMedium)
        }
        Text(resposta.ifBlank { "…" }, style = MaterialTheme.typography.bodyLarge, color = if (resposta.isBlank()) m.onSurfaceVariant else m.onSurface, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

/** Campo que abre uma lista com busca para escolher um item (os grupos podem ser dezenas). */
@Composable
private fun Seletor(rotulo: String, valor: String, dica: String, icone: androidx.compose.ui.graphics.vector.ImageVector, itens: List<Pair<String, String>>, escolhido: String?, habilitado: Boolean = true, aoEscolher: (String) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        OutlinedTextField(valor, {}, Modifier.fillMaxWidth(), readOnly = true, enabled = false, label = { Text(rotulo) }, placeholder = { Text(dica) },
            leadingIcon = { Icon(icone, null) }, trailingIcon = { Icon(Icons.Rounded.ArrowDropDown, null) }, singleLine = true, shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(disabledTextColor = MaterialTheme.colorScheme.onSurface, disabledBorderColor = MaterialTheme.colorScheme.outline, disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant, disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant, disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant))
        Box(Modifier.matchParentSize().clip(RoundedCornerShape(28.dp)).then(if (habilitado) Modifier.clickable { aberto = true } else Modifier))
    }
    if (aberto) {
        var busca by remember { mutableStateOf("") }
        val lista = itens.filter { busca.isBlank() || it.second.contains(busca, true) }
        AlertDialog({ aberto = false }, title = { Text(rotulo) }, confirmButton = { TextButton({ aberto = false }) { Text(t("fechar")) } },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(busca, { busca = it }, Modifier.fillMaxWidth(), placeholder = { Text(t("gr.busca")) }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, singleLine = true, shape = RoundedCornerShape(28.dp))
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(lista, key = { it.first }) { (id, nome) ->
                            Row(Modifier.fillMaxWidth().clickable { aoEscolher(id); aberto = false }.padding(vertical = 12.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (id == escolhido) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary) else Spacer(Modifier.width(24.dp))
                                Text(nome, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            })
    }
}
