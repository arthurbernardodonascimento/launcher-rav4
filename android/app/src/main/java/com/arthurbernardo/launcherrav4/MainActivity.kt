package com.arthurbernardo.launcherrav4

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import android.app.Activity
import android.view.WindowManager
import com.arthurbernardo.launcherrav4.ui.BoasVindas
import com.arthurbernardo.launcherrav4.ui.TelaVeiculo
import com.arthurbernardo.launcherrav4.ui.temaEfetivo
import java.util.Calendar
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.arthurbernardo.launcherrav4.data.RepositorioCarro
import com.arthurbernardo.launcherrav4.data.FonteDados
import com.arthurbernardo.launcherrav4.data.FonteUsb
import com.arthurbernardo.launcherrav4.data.FonteWifi
import com.arthurbernardo.launcherrav4.data.Simulador
import com.arthurbernardo.launcherrav4.data.TipoFonte
import com.arthurbernardo.launcherrav4.sistema.AppInstalado
import com.arthurbernardo.launcherrav4.sistema.AppsCentral
import com.arthurbernardo.launcherrav4.sistema.MidiaAtual
import com.arthurbernardo.launcherrav4.sistema.Sistema
import com.arthurbernardo.launcherrav4.ui.BarraInferior
import com.arthurbernardo.launcherrav4.ui.BarraStatus
import com.arthurbernardo.launcherrav4.ui.Icones
import com.arthurbernardo.launcherrav4.ui.ItemMenu
import com.arthurbernardo.launcherrav4.ui.LocalCores
import com.arthurbernardo.launcherrav4.ui.MenuLateral
import com.arthurbernardo.launcherrav4.ui.Pagina
import com.arthurbernardo.launcherrav4.ui.Tema
import com.arthurbernardo.launcherrav4.ui.TelaAjustes
import com.arthurbernardo.launcherrav4.ui.TelaApps
import com.arthurbernardo.launcherrav4.ui.TelaInicio
import com.arthurbernardo.launcherrav4.ui.TemaRav4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

class LauncherViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    val simulador = Simulador()
    private val usb by lazy { FonteUsb(app) }
    private val wifi by lazy { FonteWifi() }
    val carro = RepositorioCarro(viewModelScope)

    val tipoFonte = MutableStateFlow(
        runCatching { TipoFonte.valueOf(prefs.getString("fonte", "")!!) }.getOrDefault(TipoFonte.USB),
    )

    val brilhoNoite = MutableStateFlow(prefs.getInt("brilho_noite", 50))
    fun mudarBrilhoNoite(v: Int) { brilhoNoite.value = v; prefs.edit().putInt("brilho_noite", v).apply() }

    /** Boas-vindas quando a ignição liga (no máximo uma vez a cada 5 min, para quedas de conexão não repetirem). */
    val boasVindas = MutableStateFlow(false)
    private var ultimaIgn: Boolean? = null
    private var ultimasBoasVindas = 0L

    init {
        carro.conectar(fonte(tipoFonte.value))
        viewModelScope.launch {
            carro.estado.collect { e ->
                val ign = e.ign ?: return@collect
                val agora = android.os.SystemClock.elapsedRealtime()
                if (ign && ultimaIgn != true && (ultimasBoasVindas == 0L || agora - ultimasBoasVindas > 5 * 60_000)) {
                    ultimasBoasVindas = agora
                    boasVindas.value = true
                }
                ultimaIgn = ign
            }
        }
    }

    private fun fonte(t: TipoFonte): FonteDados = when (t) {
        TipoFonte.USB -> usb
        TipoFonte.WIFI -> wifi
        TipoFonte.SIMULADOR -> simulador
    }

    fun mudarFonte(t: TipoFonte) {
        if (t == tipoFonte.value) return
        tipoFonte.value = t
        prefs.edit().putString("fonte", t.name).apply()
        carro.conectar(fonte(t))
    }

    val pagina = MutableStateFlow(Pagina.INICIO)
    val tema = MutableStateFlow(Tema.valueOf(prefs.getString("tema", Tema.CLARO.name) ?: Tema.CLARO.name))
    val modoFoco = MutableStateFlow(prefs.getBoolean("modo_foco", true))
    val apps = MutableStateFlow<List<AppInstalado>?>(null)
    val midia = MidiaAtual(app)

    fun mudarTema(t: Tema) { tema.value = t; prefs.edit().putString("tema", t.name).apply() }
    fun mudarModoFoco(v: Boolean) { modoFoco.value = v; prefs.edit().putBoolean("modo_foco", v).apply() }

    fun recarregarApps() = viewModelScope.launch(Dispatchers.IO) {
        apps.value = Sistema.listarApps(getApplication())
    }
}

class MainActivity : ComponentActivity() {
    private val vm: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        telaCheia()
        // Launcher: o botão voltar leva ao Início e nunca fecha o app.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { vm.pagina.value = Pagina.INICIO }
        })
        setContent { Launcher(vm) }
    }

    // Botão HOME (ou HOME do volante) com o launcher já aberto: volta para o Início.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.pagina.value = Pagina.INICIO
    }

    // Ao voltar para o launcher (por exemplo, depois de dar a permissão de notificações).
    override fun onResume() {
        super.onResume()
        vm.midia.iniciar()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) telaCheia()
    }

    private fun telaCheia() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}

@Composable
private fun Launcher(vm: LauncherViewModel) {
    val ctx = LocalContext.current
    val tema by vm.tema.collectAsStateWithLifecycle()
    val pagina by vm.pagina.collectAsStateWithLifecycle()
    val estado by vm.carro.estado.collectAsStateWithLifecycle()
    val conexao by vm.carro.conexao.collectAsStateWithLifecycle()
    val modoFoco by vm.modoFoco.collectAsStateWithLifecycle()
    val apps by vm.apps.collectAsStateWithLifecycle()
    val sim by vm.simulador.controles.collectAsStateWithLifecycle()
    val info by vm.carro.info.collectAsStateWithLifecycle()
    val falhas by vm.carro.falhas.collectAsStateWithLifecycle()
    val tipoFonte by vm.tipoFonte.collectAsStateWithLifecycle()
    val fonteAtual by vm.carro.fonte.collectAsStateWithLifecycle()
    val situacao by (fonteAtual?.situacao ?: flowOf("")).collectAsStateWithLifecycle("")
    val musicaPermitida by vm.midia.permitido.collectAsStateWithLifecycle()
    val brilhoNoite by vm.brilhoNoite.collectAsStateWithLifecycle()
    val boasVindas by vm.boasVindas.collectAsStateWithLifecycle()
    var hora by remember { mutableStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) } }

    // Faróis acesos: baixa o brilho da tela enquanto o launcher está na frente.
    val farolAceso = estado.farol != null && estado.farol != "off"
    LaunchedEffect(farolAceso, brilhoNoite) {
        val janela = (ctx as? Activity)?.window ?: return@LaunchedEffect
        janela.attributes = janela.attributes.apply {
            screenBrightness = if (farolAceso) brilhoNoite / 100f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }
    }

    LaunchedEffect(pagina) { if (pagina == Pagina.APPS) vm.recarregarApps() }

    val menu = listOf(
        ItemMenu("Início", Icones.inicio, Pagina.INICIO),
        ItemMenu("Mapa", Icones.mapa) { Sistema.abrir(ctx, AppsCentral.mapa, "Mapa") },
        ItemMenu("Mídia", Icones.musica) { Sistema.abrir(ctx, AppsCentral.musica, "Música") },
        ItemMenu("Rádio", Icones.radio) { Sistema.abrir(ctx, AppsCentral.radio, "Rádio") },
        ItemMenu("Telefone", Icones.telefone) { Sistema.abrir(ctx, AppsCentral.telefone, "Telefone") },
        ItemMenu("Veículo", Icones.carro, Pagina.VEICULO),
        ItemMenu("Apps", Icones.apps, Pagina.APPS),
        ItemMenu("Ajustes", Icones.ajustes, Pagina.AJUSTES),
    )
    val projecao = ItemMenu("Projeção", Icones.projecao) { Sistema.abrir(ctx, AppsCentral.projecao, "CarLink") }

    TemaRav4(temaEfetivo(tema, estado.farol, hora)) {
        val c = LocalCores.current
        Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize().background(c.fundo)) {
            MenuLateral(menu, projecao, pagina) { item ->
                item.pagina?.let { vm.pagina.value = it }
                item.acao?.invoke()
            }
            Column(Modifier.weight(1f)) {
                BarraStatus(conexao, estado.ign)
                Crossfade(pagina, Modifier.weight(1f), animationSpec = tween(250), label = "pagina") { p ->
                    when (p) {
                        Pagina.INICIO -> TelaInicio(estado, modoFoco, vm.midia)
                        Pagina.VEICULO -> TelaVeiculo(estado, falhas)
                        Pagina.APPS -> TelaApps(apps)
                        Pagina.AJUSTES -> TelaAjustes(
                            tema, vm::mudarTema, modoFoco, vm::mudarModoFoco,
                            tipoFonte, vm::mudarFonte, situacao,
                            sim, vm.simulador::alterar, info, falhas,
                            musicaPermitida, { vm.midia.pedirPermissao(ctx) },
                            brilhoNoite, vm::mudarBrilhoNoite,
                        )
                    }
                }
                BarraInferior(estado)
            }
        }
        if (boasVindas) BoasVindas { vm.boasVindas.value = false }
        }
    }
}
