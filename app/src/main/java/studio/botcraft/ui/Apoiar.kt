package studio.botcraft.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Chave Pix (aleatória) para doações ao BotCraft. */
const val CHAVE_PIX = "dc29dd63-69a2-4ba6-abea-94bfd1f9e904"

/** Bloco no topo dos Ajustes: o app é grátis e vive de doações. Sem teste, limite ou assinatura. */
@Composable
fun BlocoApoio() {
    val m = MaterialTheme.colorScheme; val clip = LocalClipboardManager.current
    var copiada by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(m.primary).padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(m.onPrimary), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Favorite, null, Modifier.size(24.dp), tint = m.primary) }
            Text(t("ap.h"), style = MaterialTheme.typography.headlineSmall, color = m.onPrimary)
        }
        Text(t("ap.d"), style = MaterialTheme.typography.bodyLarge, color = m.onPrimary)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(m.onPrimary.copy(alpha = .16f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(t("ap.pix"), style = MaterialTheme.typography.labelMedium, color = m.onPrimary)
            Text(CHAVE_PIX, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = m.onPrimary)
        }
        Button({ clip.setText(AnnotatedString(CHAVE_PIX)); copiada = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = m.onPrimary, contentColor = m.primary)) {
            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
            Text(if (copiada) t("ap.copiada") else t("ap.copiar"), style = MaterialTheme.typography.labelLarge)
        }
        Text(t("ap.uso"), style = MaterialTheme.typography.bodySmall, color = m.onPrimary.copy(alpha = .85f))
    }
}
