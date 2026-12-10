package studio.botcraft.ui

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import studio.botcraft.Idiomas
import studio.botcraft.Loja

/** Linha de Ajustes que abre a lista de idiomas. [bot] = idioma das respostas; senão, idioma do app. */
@Composable
fun SeletorIdioma(l: Loja, bot: Boolean) {
    val ctx = LocalContext.current
    val atual by (if (bot) l.idiomaBot else l.idiomaApp).collectAsState()
    var aberto by remember { mutableStateOf(false) }
    val auto = if (bot) t("idioma.igual") else t("idioma.auto")
    val nome = if (atual in Idiomas.lista.map { it.cod }) Idiomas.nome(atual) else auto
    Linha(Icons.Rounded.Language, t(if (bot) "aj.idiomaBot" else "p.idioma"), nome, aoClicar = { aberto = true })
    if (aberto) {
        val opcoes = listOf(Idiomas.AUTO to auto) + Idiomas.lista.map { it.cod to it.nome }
        AlertDialog({ aberto = false },
            title = { Text(t(if (bot) "aj.idiomaBot" else "p.idioma")) },
            text = {
                Column {
                Text(t(if (bot) "aj.idiomaBotD" else "p.idiomaD"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 8.dp))
                LazyColumn {
                    items(opcoes) { (cod, rotulo) ->
                        Row(Modifier.fillMaxWidth().clickable {
                            aberto = false
                            if (cod != atual) { if (bot) l.mudarIdiomaBot(cod) else { l.mudarIdiomaApp(cod); (ctx as? Activity)?.recreate() } }
                        }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(cod == atual, null); Spacer(Modifier.width(12.dp)); Text(rotulo, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                }
            },
            confirmButton = {}, dismissButton = { TextButton({ aberto = false }) { Text(t("con.cancelar")) } })
    }
}
