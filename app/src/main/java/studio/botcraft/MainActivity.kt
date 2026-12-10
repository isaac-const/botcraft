package studio.botcraft

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewModelScope
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.launch
import studio.botcraft.dados.EstadoBot
import studio.botcraft.ui.*

class MainActivity : ComponentActivity() {
    private val loja: Loja by viewModels()
    override fun onNewIntent(i: Intent) { super.onNewIntent(i); i.getStringExtra(studio.botcraft.dados.AvisoAtualizacao.EXTRA_IR)?.let { loja.abrirTela.value = it } }
    /** Aplica o idioma escolhido (também define a direção do texto, para árabe e similares). */
    override fun attachBaseContext(b: android.content.Context) { super.attachBaseContext(Idiomas.contexto(b, Idiomas.efetivoApp(b))) }
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        enableEdgeToEdge()
        intent.getStringExtra(studio.botcraft.dados.AvisoAtualizacao.EXTRA_IR)?.let { loja.abrirTela.value = it }
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        // Só em build de depuração: permite subir o motor por adb (am start --ez motor true).
        if (BuildConfig.DEBUG && intent.getBooleanExtra("motor", false)) studio.botcraft.motor.Servico.iniciar(this)
        // Só em depuração: --ez verificarAgora true roda a verificação em segundo plano (notificação de versão nova) na hora.
        if (BuildConfig.DEBUG && intent.getBooleanExtra("verificarAgora", false)) androidx.work.WorkManager.getInstance(this).enqueue(androidx.work.OneTimeWorkRequestBuilder<studio.botcraft.dados.AvisoAtualizacao.Verificador>().build())
        // Só em depuração: --ez demo true usa dados de exemplo (nada fala com o WhatsApp).
        if (BuildConfig.DEBUG && intent.hasExtra("demo")) {
            loja.motor = studio.botcraft.motor.MotorFalso(loja.viewModelScope, intent.getStringExtra("demo") != "off")
            loja.real.demo = true
            loja.real.grupos.value = listOf(
                studio.botcraft.dados.GrupoWa("g1@g.us", "Família Silva", 14, true), studio.botcraft.dados.GrupoWa("g2@g.us", "Turma de Design 2025", 52, false),
                studio.botcraft.dados.GrupoWa("g3@g.us", "Futebol de quinta", 23, true), studio.botcraft.dados.GrupoWa("g4@g.us", "Viagem Floripa", 8, false), studio.botcraft.dados.GrupoWa("g5@g.us", "Amigos do prédio", 31, false))
            loja.real.gruposEm.value = System.currentTimeMillis()
            loja.bateriaResolvida(true); loja.ciente()
            val agora = System.currentTimeMillis()
            loja.real.usos.value = listOf(Triple(agora - 4 * 60_000, "s", "Futebol de quinta"), Triple(agora - 27 * 60_000, "sa", "Família Silva"), Triple(agora - 3 * 3_600_000, "dado", ""))
            loja.real.participantes.value = "g3@g.us" to listOf(
                studio.botcraft.dados.ParticipanteWa("p1@s.whatsapp.net", "Bruno", false), studio.botcraft.dados.ParticipanteWa("p2@s.whatsapp.net", "Carla Mendes", true),
                studio.botcraft.dados.ParticipanteWa("p3@s.whatsapp.net", "Diego", false), studio.botcraft.dados.ParticipanteWa("p4@s.whatsapp.net", "Marcos Lima", false))
        }
        setContent {
            val cfg by loja.cfg.collectAsState()
            TemaBotCraft(cfg) { Raiz(loja) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Raiz(l: Loja) {
    val ctx = LocalContext.current
    val ciente by l.ciente.collectAsState(); val conectado by l.motor.conectado.collectAsState(); val estado by l.motor.estado.collectAsState(); val bateriaOk by l.bateriaOk.collectAsState()
    var tela by rememberSaveable { mutableStateOf(if (!l.ciente.value) "boas" else "home") }
    val pedida by l.abrirTela.collectAsState()
    LaunchedEffect(pedida) { pedida?.let { if (l.ciente.value) tela = it; l.abrirTela.value = null } }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    val snack = remember { SnackbarHostState() }; val escopo = rememberCoroutineScope()

    // A bateria é lida do Android toda vez que o app volta para a frente.
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val o = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_RESUME && !l.real.demo) { l.verificarAtualizacao(false); l.atualizador.retomar() }
            if (ev == Lifecycle.Event.ON_RESUME && !l.real.demo) l.bateriaResolvida(ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)) }
        dono.lifecycle.addObserver(o); onDispose { dono.lifecycle.removeObserver(o) }
    }
    val ir: (String) -> Unit = { t -> tela = t; sub = null }
    BackHandler(enabled = tela == "ajustes" || tela == "conectar" || tela == "grupos" || tela == "prank" || tela == "novidades") { if (tela == "ajustes" && sub != null) sub = null else tela = if (tela == "conectar" && !ciente) "boas" else "home" }

    if (tela == "boas") { Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) { TelaBoas(ciente, { if (it) l.ciente() }, { tela = if (conectado) "home" else "conectar" }) }; return }
    val atencao = (if (conectado && estado != EstadoBot.CONECTADO && estado != EstadoBot.DESCONECTADO) 1 else 0) + (if (!bateriaOk) 1 else 0)
    val titulo = when (tela) { "conectar" -> t("con.titulo"); "grupos" -> t("gr.titulo"); "prank" -> t("pr.titulo"); "novidades" -> t("nv.titulo"); "ajustes" -> if (sub == null) t("aj.titulo") else t(when (sub) { "bot" -> "aj.s.bot"; "dados" -> "aj.s.dados"; "app" -> "aj.pers"; "ajuda" -> "aj.s.ajuda"; "sobre" -> "aj.s.sobre"; else -> "aj.s.risco" }); else -> t("app.nome") }
    val tecladoAberto = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0 // com o teclado aberto, a barra de baixo sai da frente
    val semBarra = tela == "conectar" || tela == "grupos" || tela == "prank" || tela == "novidades"
    val seta = semBarra || (tela == "ajustes" && sub != null)
    Scaffold(
        topBar = { TopAppBar(title = {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (tela == "home" || tela == "comandos" || tela == "menu") LogoMarca()
                    Text(titulo, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 5.dp))
                } },
            navigationIcon = { if (seta) IconButton({ if (tela == "ajustes" && sub != null) sub = null else tela = "home" }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, t("voltar")) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)) },
        bottomBar = { if (!semBarra && !tecladoAberto) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            listOf(Triple("home", Icons.Outlined.Home, "nav.inicio"), Triple("comandos", Icons.Outlined.GridView, "nav.comandos"), Triple("menu", Icons.Outlined.ChatBubbleOutline, "nav.menu"), Triple("ajustes", Icons.Outlined.Settings, "aj.titulo")).forEach { (id, ico, k) ->
                NavigationBarItem(tela == id, { ir(id) }, { BadgedBox({ if (id == "home" && atencao > 0) Badge { Text("$atencao") } }) { Icon(ico, null) } }, label = { Text(t(k)) })
            } } },
        snackbarHost = { SnackbarHost(snack) }, containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Box(Modifier.padding(pad).consumeWindowInsets(pad).imePadding()) { // sobe junto com o teclado
            when (tela) {
                "conectar" -> TelaConectar(l.motor) { tela = "home" }
                "home" -> TelaInicio(l, ir)
                "comandos" -> TelaComandos(l)
                "grupos" -> TelaGrupos(l)
                "novidades" -> TelaNovidades(l)
                "prank" -> TelaPrank(l) { msg -> escopo.launch { snack.showSnackbar(msg) } }
                "menu" -> TelaMenu(l)
                "ajustes" -> TelaAjustes(l, sub, { sub = it }, ir) { msg -> escopo.launch { snack.showSnackbar(msg) } }
            }
        }
    }
}

/** A marca do app (o bot em forma de figurinha), sem fundo, na cor de destaque do tema. */
@Composable
private fun LogoMarca() {
    Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_marca), null, Modifier.size(width = 25.dp, height = 30.dp), tint = MaterialTheme.colorScheme.primary)
}
