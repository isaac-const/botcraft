package studio.botcraft.ui

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Valores entre chaves ainda não foram decididos (preço, recursos do Pro, forma de pagamento). */
@Composable
fun TelaPlano() {
    val m = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().verticalScrollCol().padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Cartao {
            Tag(t("pl.teste"))
            Text(t("pl.restam", "{dias}"), style = MaterialTheme.typography.headlineMedium)
        }
        Cartao(cor = m.primary) {
            Text(t("pl.pro"), style = MaterialTheme.typography.headlineMedium, color = m.onPrimary)
            Text(t("pl.preco", "{preço}"), style = MaterialTheme.typography.titleMedium, color = m.onPrimary)
            (1..3).forEach { n -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Rounded.Check, null, Modifier.size(22.dp), tint = m.onPrimary); Text(t("pl.r$n", "{recurso}"), color = m.onPrimary) } }
            Text(t("pl.pagar"), style = MaterialTheme.typography.labelLarge, color = m.onPrimary)
            Text(t("pl.pagarD", "{forma de pagamento}"), style = MaterialTheme.typography.bodyMedium, color = m.onPrimary)
        }
        Botao(t("pl.assinar"), {}, Modifier.fillMaxWidth(), ativo = false)
        Text(t("pl.breve"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
        Text(t("pl.nota"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
    }
}
