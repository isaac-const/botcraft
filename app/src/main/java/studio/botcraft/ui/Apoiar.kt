package studio.botcraft.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Endereço da página de doação (Pix, Buy Me a Coffee ou similar). Vazio: o botão fica desligado até o Isaac definir. */
const val LINK_APOIO = ""

/** O app é grátis e vive de doações. Sem teste, limite ou assinatura. */
@Composable
fun TelaApoiar() {
    val m = MaterialTheme.colorScheme; val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().verticalScrollCol().padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Cartao(cor = m.primary, forma = 40) {
            Text(t("ap.h"), style = MaterialTheme.typography.headlineMedium, color = m.onPrimary)
            Text(t("ap.d"), style = MaterialTheme.typography.bodyLarge, color = m.onPrimary)
        }
        Botao(t("ap.b"), { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LINK_APOIO))) }, Modifier.fillMaxWidth(), ativo = LINK_APOIO.isNotBlank(), icone = Icons.Rounded.Favorite)
        if (LINK_APOIO.isBlank()) Text(t("ap.breve"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
        Text(t("ap.uso"), style = MaterialTheme.typography.bodyMedium, color = m.onSurfaceVariant)
        Text(t("ap.risco"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
    }
}
