package studio.botcraft.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import studio.botcraft.BuildConfig
import studio.botcraft.Loja
import studio.botcraft.dados.*

/** Subtelas dos Ajustes: null = lista principal. */
@Composable
fun TelaAjustes(l: Loja, sub: String?, abrir: (String?) -> Unit, ir: (String) -> Unit, aviso: (String) -> Unit) {
    val naoExiste = t("aj.naoConstruido")
    val nada = { aviso(naoExiste) }
    Column(Modifier.fillMaxSize().verticalScrollCol().padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
        when (sub) {
            null -> Raiz(l, abrir, ir, nada)
            "bot" -> Bot(l, ir, nada)
            "dados" -> Dados(nada)
            "app" -> Aparencia(l)
            "ajuda" -> Ajuda(nada)
            "sobre" -> Sobre(nada)
            "risco" -> Risco(l)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun Raiz(l: Loja, abrir: (String?) -> Unit, ir: (String) -> Unit, nada: () -> Unit) {
    val conectado by l.motor.conectado.collectAsState()
    Grupo(t("aj.s.conta")) {
        Linha(Icons.Rounded.Mail, t("aj.email"), "{e-mail}", aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.Star, t("aj.plano"), t("aj.planoD", "{dias}"), aoClicar = { ir("plano") })
    }
    Grupo(t("aj.s.bot")) { Linha(Icons.Rounded.SmartToy, t("aj.s.bot"), t("aj.d.bot"), aoClicar = { abrir("bot") }) }
    Grupo(t("aj.s.dados")) { Linha(Icons.Rounded.Storage, t("aj.s.dados"), t("aj.d.dados"), aoClicar = { abrir("dados") }) }
    Grupo(t("aj.s.app")) { Linha(Icons.Rounded.Palette, t("aj.pers"), t("aj.d.app"), aoClicar = { abrir("app") }) }
    Grupo(t("aj.s.ajuda")) { Linha(Icons.Rounded.HelpOutline, t("aj.s.ajuda"), t("aj.d.ajuda"), aoClicar = { abrir("ajuda") }); Divisoria(); Linha(Icons.Rounded.Info, t("aj.s.sobre"), t("aj.d.sobre"), aoClicar = { abrir("sobre") }) }
    Grupo { Linha(Icons.Rounded.WarningAmber, t("aj.s.risco"), perigo = true, aoClicar = { abrir("risco") }) }
}

@Composable
private fun Bot(l: Loja, ir: (String) -> Unit, nada: () -> Unit) {
    val numero by l.motor.numero.collectAsState(); val bot by l.bot.collectAsState(); val bateria by l.bateriaOk.collectAsState()
    Grupo(t("aj.g.numero")) { Linha(Icons.Rounded.Phone, t("aj.numero"), numero ?: "—") }
    Grupo(t("aj.g.respostas")) {
        Linha(Icons.Rounded.Chat, t("aj.prefixo"), aoClicar = { ir("menu") }); Divisoria()
        Linha(Icons.Rounded.Language, t("aj.idiomaBot"), t("aj.idiomaBotD")); Divisoria()
        Linha(Icons.Rounded.StickyNote2, t("aj.limite"), if (bot.limite == 0) t("aj.semLimite") else t("aj.limiteN", bot.limite)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ l.mudarBot { it.copy(limite = maxOf(0, it.limite - 5)) } }) { Icon(Icons.Rounded.Remove, t("aj.menos")) }
                IconButton({ l.mudarBot { it.copy(limite = it.limite + 5) } }) { Icon(Icons.Rounded.Add, t("aj.mais")) }
            }
        }
    }
    Grupo(t("aj.g.avisos")) {
        Linha(Icons.Rounded.BedtimeOff, t("aj.silencio"), t("aj.silencioD"), fim = { Interruptor(bot.silencio, t("aj.silencio"), { v -> l.mudarBot { it.copy(silencio = v) } }) }); Divisoria()
        Linha(Icons.Rounded.Notifications, t("aj.notif"), t("aj.notifD")); Divisoria()
        Linha(Icons.Rounded.BatteryChargingFull, t("aj.bateria"), if (bateria) t("aj.bateriaOk") else t("ini.bateriaT"), aviso = !bateria, aoClicar = { ir("home") })
    }
}

@Composable
private fun Dados(nada: () -> Unit) {
    Grupo(t("aj.g.local")) {
        Linha(Icons.Rounded.PhoneAndroid, t("aj.aparelho"), t("aj.aparelhoD")); Divisoria()
        Linha(Icons.Rounded.Cloud, t("aj.nuvem"), t("aj.nuvemD") + " (" + t("aj.naoConstruido").lowercase() + ")")
    }
    Grupo(t("aj.g.copia")) {
        Linha(Icons.Rounded.Sync, t("aj.sync"), t("aj.syncD", "—"), aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.FileUpload, t("aj.exportar"), t("aj.exportarD"), aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.FileDownload, t("aj.importar"), t("aj.importarD"), aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.Info, t("aj.backupAviso"), aviso = true)
    }
}

@Composable
private fun Aparencia(l: Loja) {
    val cfg by l.cfg.collectAsState()
    Cartao(cor = androidx.compose.ui.graphics.Color.Transparent) {
        Text(t("p.tema"), style = MaterialTheme.typography.titleSmall)
        Segmentado(listOf("SISTEMA" to t("p.sistema"), "CLARO" to t("p.claro"), "ESCURO" to t("p.escuro")), cfg.tema.name, { v -> l.mudarCfg { it.copy(tema = TemaModo.valueOf(v)) } }, t("p.tema"))
        Text(t("p.cor"), style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Acento.entries.forEach { a ->
                FilterChip(cfg.acento == a, { l.mudarCfg { it.copy(acento = a) } }, { Text(t("cor." + a.name.lowercase())) }, Modifier.heightIn(min = 48.dp),
                    leadingIcon = { Icon(if (cfg.acento == a) Icons.Rounded.Check else Icons.Rounded.Circle, null, Modifier.size(18.dp)) })
            }
        }
        Text(t("p.texto"), style = MaterialTheme.typography.titleSmall)
        Segmentado(listOf("p" to t("tx.p"), "m" to t("tx.m"), "g" to t("tx.g")), cfg.texto, { v -> l.mudarCfg { it.copy(texto = v) } }, t("p.texto"))
        Text(t("p.dens"), style = MaterialTheme.typography.titleSmall)
        Segmentado(listOf("c" to t("p.conf"), "k" to t("p.comp")), if (cfg.compacta) "k" else "c", { v -> l.mudarCfg { it.copy(compacta = v == "k") } }, t("p.dens"))
        Text(t("p.cmds"), style = MaterialTheme.typography.titleSmall)
        Segmentado(listOf("l" to t("p.lista"), "g" to t("p.grade")), if (cfg.grade) "g" else "l", { v -> l.mudarCfg { it.copy(grade = v == "g") } }, t("p.cmds"))
        Text(t("p.mov"), style = MaterialTheme.typography.titleSmall)
        Segmentado(listOf("n" to t("p.normal"), "r" to t("p.reduz")), if (cfg.reduzirMov) "r" else "n", { v -> l.mudarCfg { it.copy(reduzirMov = v == "r") } }, t("p.mov"))
    }
    Grupo(t("p.inicio")) {
        Linha(Icons.Rounded.Checklist, t("b.checklist"), fim = { Interruptor(cfg.blocoChecklist, t("b.checklist"), { v -> l.mudarCfg { it.copy(blocoChecklist = v) } }) }); Divisoria()
        Linha(Icons.Rounded.History, t("b.recentes"), fim = { Interruptor(cfg.blocoRecentes, t("b.recentes"), { v -> l.mudarCfg { it.copy(blocoRecentes = v) } }) })
    }
    Linha(Icons.Rounded.Language, t("p.idioma"), t("p.idiomaD"))
    TextButton({ l.mudarCfg { Config() } }) { Icon(Icons.Rounded.RestartAlt, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(t("p.restaurar")) }
}

@Composable
private fun Ajuda(nada: () -> Unit) {
    var priv by remember { mutableStateOf(false) }
    Grupo(t("aj.g.suporte")) {
        Linha(Icons.Rounded.HelpOutline, t("aj.central"), aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.BugReport, t("aj.reportar"), t("aj.reportarD"), aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.PrivacyTip, t("aj.privacidade"), t("aj.privacidadeD"), aoClicar = { priv = true })
    }
    if (priv) AlertDialog({ priv = false }, confirmButton = { TextButton({ priv = false }) { Text(t("fechar")) } }, title = { Text(t("aj.privacidade")) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(t("aj.aparelhoD")); Text(t("aj.nuvemD")); Text(t("aj.semMsgs")) } })
}

@Composable
private fun Sobre(nada: () -> Unit) {
    Grupo(t("aj.s.sobre")) {
        Linha(Icons.Rounded.Info, t("aj.versao"), BuildConfig.VERSION_NAME); Divisoria()
        Linha(Icons.Rounded.Description, t("aj.termos"), aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.Mail, t("aj.contato"), aoClicar = nada); Divisoria()
        Linha(Icons.Rounded.Code, t("aj.licencas"), aoClicar = nada)
    }
    Text(t("app.aviso"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Risco(l: Loja) {
    var conf by remember { mutableStateOf<String?>(null) }
    Grupo(t("aj.g.sessao")) { Linha(Icons.Rounded.LinkOff, t("aj.desconectar"), t("aj.desconectarD"), perigo = true, aoClicar = { conf = "d" }) }
    Grupo(t("aj.g.apagar")) { Linha(Icons.Rounded.DeleteForever, t("aj.apagar"), t("aj.apagarD"), perigo = true, aoClicar = { conf = "a" }) }
    conf?.let { c ->
        val tudo = c == "a"
        AlertDialog({ conf = null },
            confirmButton = { TextButton({ if (tudo) l.apagarTudo() else l.motor.desconectar(); conf = null }) { Text(t(if (tudo) "aj.apagarB" else "aj.desconectarB"), color = LocalExtras.current.danger) } },
            dismissButton = { TextButton({ conf = null }) { Text(t("con.cancelar")) } },
            title = { Text(t(if (tudo) "aj.apagarQ" else "aj.desconectarQ")) }, text = { Text(t(if (tudo) "aj.apagarC" else "aj.desconectarC")) })
    }
}
