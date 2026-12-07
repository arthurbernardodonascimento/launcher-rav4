package com.arthurbernardo.launcherrav4.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthurbernardo.launcherrav4.data.EstadoCarro
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arthurbernardo.launcherrav4.sistema.Midia
import com.arthurbernardo.launcherrav4.sistema.Bussola
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.DisposableEffect
import com.arthurbernardo.launcherrav4.sistema.MidiaAtual
import com.arthurbernardo.launcherrav4.sistema.Sistema
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** O que a tela inicial precisa da bússola. */
class OpcoesBussola(val ligada: Boolean, val bussola: Bussola, val pedirPermissao: () -> Unit)

@Composable
fun TelaInicio(e: EstadoCarro, modoFoco: Boolean, midia: MidiaAtual, bussola: OpcoesBussola) {
    // Modo foco: acima de 80 km/h a mídia some e o velocímetro ocupa a tela (volta abaixo de 70).
    var foco by remember { mutableStateOf(false) }
    val vel = e.vel ?: 0f
    if (!modoFoco) foco = false else if (vel > 80) foco = true else if (vel < 70) foco = false

    Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PainelVelocidade(e, bussola, Modifier.weight(1.45f).fillMaxHeight())
        AnimatedVisibility(!foco, Modifier.weight(1f).fillMaxHeight(),
            enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
            CartaoMidia(midia, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun PainelVelocidade(e: EstadoCarro, op: OpcoesBussola, modifier: Modifier) {
    // Bússola no 4WD LOCK abaixo de 40 km/h, como no protótipo (no mato o que importa é a direção).
    val mostrarBussola = op.ligada && e.lock4 == true && (e.vel ?: 0f) < 40f
    val temPermissao = remember(mostrarBussola) { op.bussola.temPermissao() }
    if (mostrarBussola) DisposableEffect(temPermissao) {
        op.bussola.ligar(); onDispose { op.bussola.desligar() }
    }
    val direcao by op.bussola.direcao.collectAsStateWithLifecycle()
    val c = LocalCores.current
    val lock = e.lock4 == true
    val brilho by animateColorAsState(if (lock) c.lock.copy(alpha = .22f) else Color.Transparent, tween(800), label = "brilho")
    val contorno by animateColorAsState(if (lock) c.lock.copy(alpha = .45f) else Color.Transparent, tween(600), label = "contorno")

    Cartao(modifier.border(1.dp, contorno, RoundedCornerShape(RaioCartao))) {
        Box(Modifier.fillMaxSize().drawBehind {
            if (brilho.alpha > 0f) drawRect(Brush.radialGradient(listOf(brilho, Color.Transparent),
                center = center, radius = size.minDimension * .75f))
        })
        Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (mostrarBussola) "BÚSSOLA" else "VELOCIDADE", style = estiloRotulo())
                Spacer(Modifier.weight(1f))
                if (lock) SeloLock()
            }
            Alertas(e)
            Crossfade(mostrarBussola, Modifier.weight(1f).fillMaxWidth(), animationSpec = tween(500), label = "bussola") { b ->
                if (!b) Velocimetro(e.vel, lock, Modifier.fillMaxSize())
                else if (!temPermissao) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Permitir GPS para a bússola", Modifier.clip(CircleShape).background(c.lock)
                        .toque(op.pedirPermissao).padding(horizontal = 20.dp, vertical = 12.dp),
                        style = TextStyle(color = Color(0xFF1A1200), fontSize = 18.sp, fontWeight = FontWeight.Bold))
                }
                else BussolaTela(direcao, e.vel, Modifier.fillMaxSize())
            }
            Marchas(e.cambio, e.marcha)
        }
    }
}

@Composable
private fun SeloLock() {
    val c = LocalCores.current
    Row(Modifier.clip(CircleShape).background(c.lock).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icones.lock4, null, Modifier.size(16.dp), tint = Color(0xFF1A1200))
        Spacer(Modifier.width(6.dp))
        Text("4WD LOCK", style = TextStyle(color = Color(0xFF1A1200), fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp))
    }
}

private enum class TipoAlerta { PERIGO, AVISO, LOCK }

/** Avisos que só aparecem quando acontecem. Os limites são do launcher (docs/dados-do-carro.md). */
@Composable
private fun Alertas(e: EstadoCarro) {
    val lista = buildList {
        val abertas = e.portas?.abertas ?: 0
        if (abertas == 1) add(Triple(TipoAlerta.PERIGO, Icones.porta, "Porta aberta"))
        if (abertas > 1) add(Triple(TipoAlerta.PERIGO, Icones.porta, "$abertas portas abertas"))
        if (e.capo == true) add(Triple(TipoAlerta.PERIGO, Icones.capo, "Capô aberto"))
        if (e.lock4 == true && (e.vel ?: 0f) >= 32) add(Triple(TipoAlerta.LOCK, Icones.lock4, "4WD LOCK solta acima de 40 km/h"))
        e.tempMotor?.let { if (it > 105) add(Triple(TipoAlerta.PERIGO, Icones.temp, "Motor quente ${it.roundToInt()}°C")) }
        e.comb?.let { if (it < 12) add(Triple(TipoAlerta.AVISO, Icones.combustivel, "Reserva · ${it.roundToInt()}%")) }
        e.bateria?.let { if (it < 11.8f && (e.rpm ?: 0) > 0) add(Triple(TipoAlerta.AVISO, Icones.bateria, "Bateria ${"%.1f".format(it).replace('.', ',')} V")) }
        if (e.freioMao == true && (e.vel ?: 0f) > 5) add(Triple(TipoAlerta.PERIGO, Icones.porta, "Freio de mão puxado"))
    }
    Row(Modifier.height(34.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        lista.forEach { (tipo, icone, txt) -> Alerta(tipo, icone, txt) }
    }
}

@Composable
private fun Alerta(tipo: TipoAlerta, icone: ImageVector, txt: String) {
    val c = LocalCores.current
    val (fundo, frente) = when (tipo) {
        TipoAlerta.PERIGO -> c.perigo to Color.White
        TipoAlerta.AVISO -> c.aviso to Color(0xFF1A1200)
        TipoAlerta.LOCK -> Color.Transparent to c.lock
    }
    Row(
        Modifier.clip(CircleShape).background(fundo)
            .then(if (tipo == TipoAlerta.LOCK) Modifier.border(1.5.dp, c.lock, CircleShape) else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icone, null, Modifier.size(16.dp), tint = frente)
        Spacer(Modifier.width(6.dp))
        Text(txt, style = TextStyle(color = frente, fontSize = 14.sp, fontWeight = FontWeight.Bold))
    }
}

/** Câmbio automático do RAV4: P R N D S, com o número da marcha em D e S. */
@Composable
private fun Marchas(cambio: Char?, marcha: Int?) {
    val c = LocalCores.current
    Row(Modifier.clip(RoundedCornerShape(16.dp)).background(c.painel2).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        "PRNDS".forEach { k ->
            val ativo = k == cambio
            val fundo = when { ativo && k == 'R' -> androidx.compose.ui.graphics.SolidColor(c.perigo); ativo -> c.selecionado
                else -> androidx.compose.ui.graphics.SolidColor(Color.Transparent) }
            val frente = when { ativo && k == 'R' -> Color.White; ativo -> c.textoSelecionado; else -> c.apagado }
            Row(Modifier.widthIn(min = 56.dp).height(48.dp).clip(RoundedCornerShape(12.dp)).background(fundo)
                .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(k.toString(), style = TextStyle(color = frente, fontSize = 24.sp, fontWeight = FontWeight.SemiBold))
                if (ativo && (k == 'D' || k == 'S') && marcha != null) {
                    Text("$marcha", Modifier.padding(start = 2.dp, top = 10.dp),
                        style = TextStyle(color = frente, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

/**
 * Cartão de mídia: mostra o que está tocando em qualquer player (MediaSession).
 * Sem a permissão de acesso às notificações, funciona como na v0.1 (só os botões).
 */
@Composable
private fun CartaoMidia(midiaAtual: MidiaAtual, modifier: Modifier) {
    val c = LocalCores.current
    val ctx = LocalContext.current
    val midia by midiaAtual.midia.collectAsStateWithLifecycle()
    val permitido by midiaAtual.permitido.collectAsStateWithLifecycle()
    // Sem permissão não há como saber se está tocando além do AudioManager.
    var tocandoSistema by remember { mutableStateOf(false) }
    LaunchedEffect(midia == null) { while (midia == null) { tocandoSistema = Sistema.tocando(ctx); delay(1000) } }
    val tocando = midia?.tocando ?: tocandoSistema

    Cartao(modifier) {
        Column(Modifier.fillMaxSize().padding(26.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(240.dp).clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(c.arteA, c.arteB)))
                    .toque { midiaAtual.abrirApp(ctx) },
                contentAlignment = Alignment.Center,
            ) {
                val capa = midia?.capa
                if (capa != null) {
                    val img = remember(capa) { capa.asImageBitmap() }
                    Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Icones.musica, null, Modifier.size(76.dp), tint = Color.White.copy(alpha = .9f))
                }
            }
            Spacer(Modifier.height(20.dp))
            Text((midia?.app ?: "Mídia").uppercase(), style = estiloRotulo(), maxLines = 1)
            Spacer(Modifier.height(6.dp))
            Text(midia?.titulo ?: if (permitido) "Nada tocando" else "Toque na capa para abrir a Música",
                style = TextStyle(color = c.texto, fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            midia?.artista?.let {
                Text(it, style = TextStyle(color = c.apagado, fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            midia?.let { m -> if (m.duracaoMs != null) BarraProgresso(m) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
                BotaoRedondo(Icones.anterior) { midiaAtual.anterior() }
                BotaoRedondo(if (tocando) Icones.pausa else Icones.play, 64.dp, cheio = true) {
                    midiaAtual.tocarPausar(); if (midia == null) tocandoSistema = !tocandoSistema
                }
                BotaoRedondo(Icones.proxima) { midiaAtual.proxima() }
            }
            if (!permitido) {
                Spacer(Modifier.height(12.dp))
                Text("Mostrar a música tocando", Modifier.clip(CircleShape).background(c.painel2)
                    .toque { midiaAtual.pedirPermissao(ctx) }.padding(horizontal = 14.dp, vertical = 7.dp),
                    style = TextStyle(color = c.destaque, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun BarraProgresso(m: Midia) {
    val c = LocalCores.current
    var agora by remember(m) { mutableStateOf(m.posicaoAgora() ?: 0L) }
    LaunchedEffect(m) { while (m.tocando) { delay(1000); agora = m.posicaoAgora() ?: 0L } }
    val dur = m.duracaoMs ?: return
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(c.linha)) {
            Box(Modifier.fillMaxWidth((agora.toFloat() / dur).coerceIn(0f, 1f)).height(4.dp).background(c.texto))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(tempo(agora), style = TextStyle(color = c.apagado, fontSize = 13.sp))
            Spacer(Modifier.weight(1f))
            Text(tempo(dur), style = TextStyle(color = c.apagado, fontSize = 13.sp))
        }
    }
}

private fun tempo(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
