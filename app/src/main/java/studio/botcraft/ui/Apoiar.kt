package studio.botcraft.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Chave Pix (aleatória) para doações ao BotCraft. */
const val CHAVE_PIX = "dc29dd63-69a2-4ba6-abea-94bfd1f9e904"

/** Página de apoio internacional (cartão), para quem não usa Pix. */
const val LINK_BMC = "https://buymeacoffee.com/botcraft"

/** Bloco no topo dos Ajustes: o app é grátis e vive de doações. Sem teste, limite ou assinatura. */
@Composable
fun BlocoApoio() {
    val m = MaterialTheme.colorScheme; val clip = LocalClipboardManager.current; val link = LocalUriHandler.current
    var copiada by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(m.primary).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(m.onPrimary), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Favorite, null, Modifier.size(18.dp), tint = m.primary) }
            Text(t("ap.h"), style = MaterialTheme.typography.titleLarge, color = m.onPrimary)
        }
        Text(t("ap.d"), style = MaterialTheme.typography.bodyMedium, color = m.onPrimary)
        Button({ clip.setText(AnnotatedString(CHAVE_PIX)); copiada = true }, Modifier.fillMaxWidth().heightIn(min = 40.dp), shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(containerColor = m.onPrimary, contentColor = m.primary)) {
            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(if (copiada) t("ap.copiada") else t("ap.copiar"), style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton({ link.openUri(LINK_BMC) }, Modifier.fillMaxWidth().heightIn(min = 40.dp), shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = m.onPrimary), border = androidx.compose.foundation.BorderStroke(1.dp, m.onPrimary)) {
            Icon(Icons.Rounded.Coffee, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            Text(t("ap.bmc"), style = MaterialTheme.typography.labelMedium)
        }
        Text(t("ap.uso"), style = MaterialTheme.typography.labelSmall, color = m.onPrimary.copy(alpha = .85f))
    }
}
