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
    BlocoApoio()
    // Lista simples, sem títulos de seção nem linhas: cada item já diz o que é.
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val nova by l.nova.collectAsState(); val verif by l.verificando.collectAsState(); val res by l.resultadoVerif.collectAsState()
    val temNova = l.novaVisivel(nova, null)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Linha(Icons.Rounded.SmartToy, t("aj.s.bot"), t("aj.d.bot"), aoClicar = { abrir("bot") })
        SeletorIdioma(l, bot = false)
        Linha(Icons.Rounded.Storage, t("aj.s.dados"), t("aj.d.dados"), aoClicar = { abrir("dados") })
        Linha(Icons.Rounded.Palette, t("aj.pers"), t("aj.d.app"), aoClicar = { abrir("app") })
        Linha(Icons.Rounded.SystemUpdate, t("up.verificar"),
            when { verif -> t("up.verificando"); res == "erro" -> t("up.erro"); temNova -> t("up.disponivel", nova!!.versao); res == "atual" -> t("up.atual", BuildConfig.VERSION_NAME); else -> t("up.sub", BuildConfig.VERSION_NAME) },
            aviso = temNova, aoClicar = { if (temNova) ir("novidades") else l.verificarAtualizacao(true) })
        val avisoAtu by l.avisoAtu.collectAsState()
        Linha(Icons.Rounded.NotificationsActive, t("up.avisoAtu"), t("up.avisoAtuD"), fim = { Interruptor(avisoAtu, t("up.avisoAtu"), { v -> l.mudarAvisoAtu(v) }) })
        Linha(Icons.Rounded.NewReleases, t("nv.linha"), t("nv.linhaD"), aoClicar = { ir("novidades") })
        Linha(Icons.Rounded.HelpOutline, t("aj.s.ajuda"), t("aj.d.ajuda"), aoClicar = { abrir("ajuda") })
        Linha(Icons.Rounded.Info, t("aj.s.sobre"), t("aj.d.sobre"), aoClicar = { abrir("sobre") })
        Linha(Icons.Rounded.WarningAmber, t("aj.s.risco"), perigo = true, aoClicar = { abrir("risco") })
    }
}

@Composable
private fun Bot(l: Loja, ir: (String) -> Unit, nada: () -> Unit) {
    val numero by l.motor.numero.collectAsState(); val bot by l.bot.collectAsState(); val bateria by l.bateriaOk.collectAsState()
    Grupo(t("aj.g.numero")) { Linha(Icons.Rounded.Phone, t("aj.numero"), numero ?: "—") }
    Grupo(t("aj.g.respostas")) {
        Linha(Icons.Rounded.Chat, t("aj.prefixo"), aoClicar = { ir("menu") }); Divisoria()
        SeletorIdioma(l, bot = true)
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
        Linha(Icons.Rounded.PhoneAndroid, t("aj.aparelho"), t("aj.aparelhoD"))
    }
    Grupo(t("aj.g.copia")) {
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
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { Text(t("aj.aparelhoD")); Text(t("aj.semMsgs")) } })
}

@Composable
private fun Sobre(nada: () -> Unit) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    Grupo(t("aj.s.sobre")) {
        Linha(Icons.Rounded.Code, "GitHub", studio.botcraft.dados.Atualizacao.REPO, aoClicar = { uri.openUri(studio.botcraft.dados.Atualizacao.LINK_REPO) }); Divisoria()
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
