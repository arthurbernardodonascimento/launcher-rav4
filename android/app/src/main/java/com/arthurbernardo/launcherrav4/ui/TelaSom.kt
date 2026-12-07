package com.arthurbernardo.launcherrav4.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthurbernardo.launcherrav4.sistema.AppsCentral
import com.arthurbernardo.launcherrav4.sistema.Sistema
import com.arthurbernardo.launcherrav4.sistema.Som
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/** Tela Som (aberta por Ajustes): equalizador do Android, volume e atalho para o som da central. */
@Composable
fun TelaSom(som: Som, voltar: () -> Unit) {
    val c = LocalCores.current
    val ctx = LocalContext.current
    val disponivel = remember { som.abrir() }
    val eq by som.estado.collectAsState()

    Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Cartao(Modifier.weight(1.35f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("‹ Ajustes", Modifier.clip(CircleShape).toque(voltar).padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
                        style = TextStyle(color = c.destaque, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
                    Text("EQUALIZADOR", style = estiloRotulo())
                }
                val e = eq
                if (!disponivel || e == null) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("A central não liberou o equalizador do Android. Use o app de som dela.",
                            style = TextStyle(color = c.apagado, fontSize = 17.sp))
                    }
                    return@Column
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    e.predefinicoes.forEachIndexed { i, nome -> PilulaSom(nome, e.predefinicao == i) { som.usarPredefinicao(i) } }
                    if (e.predefinicao == null) PilulaSom("Personalizado", true) {}
                }
                if (!e.controle) {
                    Text("O app de som da central está no comando do equalizador; mudanças aqui podem não valer.",
                        Modifier.padding(top = 8.dp), style = TextStyle(color = c.aviso, fontSize = 14.sp))
                }
                Row(Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    e.bandas.forEachIndexed { i, b ->
                        Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                            val db = b.nivelMb / 100f
                            Text((if (db > 0) "+" else "") + "%.0f dB".format(db), style = TextStyle(color = c.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                            BarraVertical(b.nivelMb, e.minMb, e.maxMb, Modifier.weight(1f).width(48.dp).padding(vertical = 10.dp)) {
                                som.mudarBanda(i, it)
                            }
                            Text(if (b.frequenciaHz >= 1000) "${(b.frequenciaHz / 100) / 10f}k".replace(".0k", "k") else "${b.frequenciaHz}",
                                style = TextStyle(color = c.apagado, fontSize = 14.sp))
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CartaoVolume(Modifier.fillMaxWidth())
            Cartao(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("BALANÇO, FADER E MAIS", style = estiloRotulo())
                    Text("Balanço, fader, loudness e subwoofer são do módulo de áudio da central e ficam no app de som dela.",
                        style = TextStyle(color = c.apagado, fontSize = 16.sp))
                    Spacer(Modifier.weight(1f))
                    Text("Abrir som da central", Modifier.clip(CircleShape).background(c.selecionado)
                        .toque { Sistema.abrir(ctx, AppsCentral.som, "Som da central") }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                        style = TextStyle(color = c.textoSelecionado, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}

@Composable
private fun CartaoVolume(modifier: Modifier) {
    val c = LocalCores.current
    val ctx = LocalContext.current
    var vol by remember { mutableStateOf(Sistema.volume(ctx)) }
    val max = remember { Sistema.volumeMax(ctx) }
    LaunchedEffect(Unit) { while (true) { vol = Sistema.volume(ctx); delay(700) } }
    Cartao(modifier) {
        Column(Modifier.padding(22.dp)) {
            Text("VOLUME DA MÍDIA", style = estiloRotulo())
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                BotaoRedondo(Icones.menos, 48.dp) { Sistema.mudarVolume(ctx, -1); vol = Sistema.volume(ctx) }
                Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(c.linha)) {
                    Box(Modifier.fillMaxWidth(if (max > 0) vol / max.toFloat() else 0f).fillMaxHeight().background(c.destaque))
                }
                BotaoRedondo(Icones.mais, 48.dp) { Sistema.mudarVolume(ctx, +1); vol = Sistema.volume(ctx) }
                Text("$vol", Modifier.width(40.dp), style = TextStyle(color = c.texto, fontSize = 22.sp, fontWeight = FontWeight.SemiBold))
            }
        }
    }
}

@Composable
private fun PilulaSom(txt: String, sel: Boolean, acao: () -> Unit) {
    val c = LocalCores.current
    Text(txt, Modifier.clip(CircleShape).background(if (sel) c.selecionado else if (c.classico) c.botao else SolidColor(c.painel2))
        .toque(acao).padding(horizontal = 15.dp, vertical = 8.dp),
        style = TextStyle(color = if (sel) c.textoSelecionado else c.texto, fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
}

/** Controle deslizante vertical (arrastar ou tocar). Envia no máximo um valor por gesto a cada mudança de 1 dB. */
@Composable
private fun BarraVertical(valor: Int, min: Int, max: Int, modifier: Modifier, mudar: (Int) -> Unit) {
    val c = LocalCores.current
    var local by remember(valor) { mutableStateOf(valor) }
    fun deY(y: Float, h: Float): Int {
        val f = 1f - (y / h).coerceIn(0f, 1f)
        return ((min + f * (max - min)) / 100f).roundToInt() * 100
    }
    Canvas(modifier
        .pointerInput(min, max) { detectTapGestures { p -> local = deY(p.y, size.height.toFloat()); mudar(local) } }
        .pointerInput(min, max) {
            detectVerticalDragGestures { ch, _ ->
                val v = deY(ch.position.y, size.height.toFloat())
                if (v != local) { local = v; mudar(v) }
            }
        }) {
        val x = size.width / 2
        val f = (local - min) / (max - min).toFloat()
        val meio = size.height * (1f - (0 - min) / (max - min).toFloat())
        val y = size.height * (1f - f)
        drawRoundRect(c.linha, Offset(x - 3f, 0f), Size(6f, size.height), CornerRadius(3f))
        drawRoundRect(c.destaque, Offset(x - 3f, minOf(y, meio)), Size(6f, kotlin.math.abs(meio - y)), CornerRadius(3f))
        drawLine(c.apagado, Offset(x - 12f, meio), Offset(x + 12f, meio), 2f)
        drawCircle(c.texto, 13f, Offset(x, y))
        drawCircle(c.destaque, 8f, Offset(x, y))
    }
}
