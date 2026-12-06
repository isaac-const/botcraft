package studio.botcraft.ui

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import studio.botcraft.dados.EstadoBot

@Composable
fun TelaBoas(ciente: Boolean, aoCiente: (Boolean) -> Unit, aoSeguir: () -> Unit) {
    val e = LocalExtras.current; val m = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Spacer(Modifier.height(12.dp))
        Selo(EstadoBot.CONECTADO, 84, Icons.Rounded.Bolt)
        Text(t("boas.titulo"), style = MaterialTheme.typography.displaySmall)
        Text(t("boas.sub"), style = MaterialTheme.typography.bodyLarge, color = m.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            (1..3).forEach { n ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(22.dp), tint = m.primary)
                    Text(t("boas.f$n"), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(e.warnC).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, null, tint = e.onWarnC); Text(t("boas.riscoT"), style = MaterialTheme.typography.titleMedium, color = e.onWarnC)
            }
            Text(t("boas.riscoD"), style = MaterialTheme.typography.bodyMedium, color = e.onWarnC)
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(ciente, role = Role.Checkbox, onValueChange = aoCiente), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Checkbox(ciente, null); Text(t("boas.ok"), style = MaterialTheme.typography.labelLarge, color = e.onWarnC)
            }
        }
        Botao(t("boas.seguir"), aoSeguir, Modifier.fillMaxWidth(), ativo = ciente)
        Text(t("app.aviso"), style = MaterialTheme.typography.bodySmall, color = m.onSurfaceVariant)
    }
}
