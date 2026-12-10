package studio.botcraft

import androidx.compose.runtime.saveable.rememberSaveable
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
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        enableEdgeToEdge()
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        // Só em build de depuração: permite subir o motor por adb (am start --ez motor true).
        if (BuildConfig.DEBUG && intent.getBooleanExtra("motor", false)) studio.botcraft.motor.Servico.iniciar(this)
        // Só em depuração: --ez demo true usa dados de exemplo (nada fala com o WhatsApp).
        if (BuildConfig.DEBUG && intent.hasExtra("demo")) loja.motor = studio.botcraft.motor.MotorFalso(loja.viewModelScope, intent.getStringExtra("demo") != "off")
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
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    val snack = remember { SnackbarHostState() }; val escopo = rememberCoroutineScope()

    // A bateria é lida do Android toda vez que o app volta para a frente.
    val dono = LocalLifecycleOwner.current
    DisposableEffect(dono) {
        val o = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_RESUME) l.bateriaResolvida(ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)) }
        dono.lifecycle.addObserver(o); onDispose { dono.lifecycle.removeObserver(o) }
    }
    val ir: (String) -> Unit = { t -> tela = t; sub = null }
    BackHandler(enabled = tela == "ajustes" || tela == "conectar" || tela == "grupos") { if (tela == "ajustes" && sub != null) sub = null else tela = if (tela == "conectar" && !ciente) "boas" else "home" }

    if (tela == "boas") { Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) { TelaBoas(ciente, { if (it) l.ciente() }, { tela = if (conectado) "home" else "conectar" }) }; return }
    val atencao = (if (conectado && estado != EstadoBot.CONECTADO && estado != EstadoBot.DESCONECTADO) 1 else 0) + (if (!bateriaOk) 1 else 0)
    val titulo = when (tela) { "conectar" -> t("con.titulo"); "grupos" -> t("gr.titulo"); "ajustes" -> if (sub == null) t("aj.titulo") else t(when (sub) { "bot" -> "aj.s.bot"; "dados" -> "aj.s.dados"; "app" -> "aj.pers"; "ajuda" -> "aj.s.ajuda"; "sobre" -> "aj.s.sobre"; else -> "aj.s.risco" }); else -> t("app.nome") }
    val semBarra = tela == "conectar" || tela == "grupos"
    val seta = semBarra || (tela == "ajustes" && sub != null)
    Scaffold(
        topBar = { TopAppBar(title = {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (tela == "home" || tela == "comandos" || tela == "menu") LogoMarca()
                    Text(titulo, style = MaterialTheme.typography.titleLarge)
                } },
            navigationIcon = { if (seta) IconButton({ if (tela == "ajustes" && sub != null) sub = null else tela = "home" }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, t("voltar")) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)) },
        bottomBar = { if (!semBarra) NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
            listOf(Triple("home", Icons.Outlined.Home, "nav.inicio"), Triple("comandos", Icons.Outlined.GridView, "nav.comandos"), Triple("menu", Icons.Outlined.ChatBubbleOutline, "nav.menu"), Triple("ajustes", Icons.Outlined.Settings, "aj.titulo")).forEach { (id, ico, k) ->
                NavigationBarItem(tela == id, { ir(id) }, { BadgedBox({ if (id == "home" && atencao > 0) Badge { Text("$atencao") } }) { Icon(ico, null) } }, label = { Text(t(k)) })
            } } },
        snackbarHost = { SnackbarHost(snack) }, containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Box(Modifier.padding(pad).consumeWindowInsets(pad)) {
            when (tela) {
                "conectar" -> TelaConectar(l.motor) { tela = "home" }
                "home" -> TelaInicio(l, ir)
                "comandos" -> TelaComandos(l)
                "grupos" -> TelaGrupos(l)
                "menu" -> TelaMenu(l)
                "ajustes" -> TelaAjustes(l, sub, { sub = it }, ir) { msg -> escopo.launch { snack.showSnackbar(msg) } }
            }
        }
    }
}

/** A marca do app (o bot em forma de figurinha) em um quadrado na cor de destaque do tema. */
@Composable
private fun LogoMarca() {
    val m = MaterialTheme.colorScheme
    Box(Modifier.size(34.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).background(m.primary), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_marca), null, Modifier.size(width = 17.dp, height = 20.dp), tint = m.onPrimary)
    }
}
