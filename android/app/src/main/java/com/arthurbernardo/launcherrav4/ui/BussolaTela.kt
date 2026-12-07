package com.arthurbernardo.launcherrav4.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val PONTOS = listOf("N", "NE", "L", "SE", "S", "SO", "O", "NO")

/** Bússola do protótipo (caixa 400x330): a rosa gira e o triângulo âmbar marca a frente do carro. */
@Composable
fun BussolaTela(direcao: Float?, vel: Float?, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val medir = rememberTextMeasurer()
    // Gira pelo caminho mais curto (de 350° para 10° passa pelo norte).
    val giro = remember { Animatable(direcao ?: 0f) }
    LaunchedEffect(direcao) {
        val alvo = direcao ?: return@LaunchedEffect
        var d = (alvo - giro.value) % 360f
        if (d > 180f) d -= 360f; if (d < -180f) d += 360f
        giro.animateTo(giro.value + d, tween(300))
    }
    val rotulos = remember(c) {
        PONTOS.mapIndexed { i, p ->
            val grande = i % 2 == 0
            medir.measure(p, TextStyle(color = if (i == 0) c.lock else if (grande) c.texto else c.apagado,
                fontSize = if (grande) 20.sp else 13.sp, fontWeight = if (grande) FontWeight.SemiBold else FontWeight.Normal))
        }
    }

    BoxWithConstraints(modifier) {
        val esc = min(maxWidth.value / 400f, maxHeight.value / 330f)
        val sobraY = (maxHeight.value - 330f * esc) / 2
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / maxWidth.value * esc
            translate((size.width - 400f * k) / 2, (size.height - 330f * k) / 2) {
                scale(k, k, pivot = Offset.Zero) {
                    val centro = Offset(200f, 168f); val r = 142f
                    drawCircle(c.linha, r, centro, style = Stroke(2f))
                    rotate(-giro.value, centro) {
                        for (a in 0 until 360 step 5) {
                            val maior = a % 30 == 0
                            val rad = Math.toRadians((a - 90).toDouble())
                            val r1 = r - 6; val r2 = r - if (maior) 22 else 13
                            drawLine(if (a == 0) c.lock else c.apagado.copy(alpha = if (maior) 1f else .55f),
                                Offset(centro.x + r1 * cos(rad).toFloat(), centro.y + r1 * sin(rad).toFloat()),
                                Offset(centro.x + r2 * cos(rad).toFloat(), centro.y + r2 * sin(rad).toFloat()),
                                if (maior) 2f else 1f)
                        }
                        rotulos.forEachIndexed { i, t ->
                            val a = i * 45f
                            val rad = Math.toRadians((a - 90).toDouble())
                            val p = Offset(centro.x + (r - 42) * cos(rad).toFloat(), centro.y + (r - 42) * sin(rad).toFloat())
                            rotate(a, p) { drawText(t, topLeft = Offset(p.x - t.size.width / 2, p.y - t.size.height / 2)) }
                        }
                    }
                    drawPath(Path().apply {
                        moveTo(200f, 168f - r + 4); lineTo(190f, 168f - r - 16); lineTo(210f, 168f - r - 16); close()
                    }, c.lock)
                }
            }
        }
        val h = direcao?.roundToInt()?.let { (it % 360 + 360) % 360 }
        Column(Modifier.align(Alignment.TopCenter).offset(y = (sobraY + 118f * esc).dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (h == null) "—" else "$h°", style = TextStyle(color = c.texto, fontSize = (70f * esc).sp, fontWeight = FontWeight.ExtraLight))
            Text(if (h == null) "Aguardando GPS" else PONTOS[((h + 22) / 45) % 8],
                style = TextStyle(color = c.lock, fontSize = (22f * esc).sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp))
            Text(vel?.let { "${it.roundToInt()} km/h" } ?: "", style = TextStyle(color = c.apagado, fontSize = (15f * esc).sp))
        }
    }
}
