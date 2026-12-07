package com.arthurbernardo.launcherrav4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val VMAX = 220f
// Mesma geometria do protótipo: caixa 400x330, arco de 270° começando em 135°.
private const val CX = 200f
private const val CY = 182f
private const val R = 150f
private const val A0 = 135f
private const val VARREDURA = 270f

private fun ponto(f: Float, r: Float): Offset {
    val a = ((A0 + VARREDURA * f) * PI / 180).toFloat()
    return Offset(CX + r * cos(a), CY + r * sin(a))
}

/**
 * Velocímetro da tela inicial. [vel] nulo = desconhecido (mostra "—").
 * Desenhado direto no Canvas: o chip da central é fraco.
 */
@Composable
fun Velocimetro(vel: Float?, lock4: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val medido = rememberTextMeasurer()
    // As mensagens chegam 10x por segundo; a animação linear de 100 ms deixa o ponteiro contínuo.
    val v by animateFloatAsState(vel ?: 0f, tween(110, easing = LinearEasing), label = "vel")
    val corArco by animateColorAsState(if (lock4) c.lock else c.ponteiro, tween(600), label = "cor")
    val corPonto by animateColorAsState(if (lock4) c.lock else c.destaque, tween(600), label = "ponto")
    val estiloRotulo = TextStyle(color = c.apagado, fontSize = 13.sp)
    val rotulos = remember(c) {
        (0..VMAX.toInt() step 20).map { it to medido.measure(it.toString(), estiloRotulo) }
    }
    val rotulo40 = remember(c) {
        medido.measure("40", estiloRotulo.copy(color = c.lock, fontWeight = FontWeight.Bold))
    }

    BoxWithConstraints(modifier) {
        val escala = min(constraints.maxWidth / 400f, constraints.maxHeight / 330f)
        val sobraX = (constraints.maxWidth - 400f * escala) / 2
        val sobraY = (constraints.maxHeight - 330f * escala) / 2

        Canvas(Modifier.fillMaxSize()) {
            translate(sobraX, sobraY) {
                scale(escala, escala, pivot = Offset.Zero) {
                    val caixa = Offset(CX - R, CY - R)
                    val tamanho = Size(2 * R, 2 * R)
                    drawArc(c.linha, A0, VARREDURA, false, caixa, tamanho, style = Stroke(8f, cap = StrokeCap.Round))
                    val f = (v / VMAX).coerceIn(0f, 1f)
                    drawArc(corArco, A0, VARREDURA * f.coerceAtLeast(0.002f), false, caixa, tamanho,
                        style = Stroke(8f, cap = StrokeCap.Round))

                    for (k in 0..VMAX.toInt() step 10) {
                        val fk = k / VMAX
                        val maior = k % 20 == 0
                        drawLine(c.apagado.copy(alpha = if (maior) .9f else .5f),
                            ponto(fk, R - 16), ponto(fk, R - if (maior) 30 else 22), if (maior) 2f else 1f)
                    }
                    rotulos.forEach { (k, t) ->
                        if (lock4 && k == 40) return@forEach
                        val p = ponto(k / VMAX, R - 46)
                        drawText(t, topLeft = Offset(p.x - t.size.width / 2, p.y - t.size.height / 2))
                    }

                    // Marca do 4WD LOCK: ele solta sozinho acima de 40 km/h.
                    if (lock4) {
                        val f40 = 40 / VMAX
                        val r8 = R + 8
                        drawArc(c.lock.copy(alpha = .55f), A0, VARREDURA * f40, false,
                            Offset(CX - r8, CY - r8), Size(2 * r8, 2 * r8), style = Stroke(3f))
                        drawLine(c.lock, ponto(f40, R + 12), ponto(f40, R - 34), 3f, StrokeCap.Round)
                        val p = ponto(f40, R - 46)
                        drawText(rotulo40, topLeft = Offset(p.x - rotulo40.size.width / 2, p.y - rotulo40.size.height / 2))
                    }

                    val pp = ponto(f, R)
                    drawCircle(c.painel, 10f, pp)
                    drawCircle(corPonto, 7f, pp)
                }
            }
        }

        // Número grande e unidade, centralizados no miolo do arco.
        val dens = constraints.maxWidth / maxWidth.value
        fun px(y: Float): Dp = ((sobraY + y * escala) / dens).dp
        val numero = if (vel == null) "—" else Math.round(v).toString()
        // Com 3 dígitos o número diminui para não encostar nos rótulos 60 e 160.
        val tamNumero = if (numero.length >= 3) 96f else 120f
        androidx.compose.material3.Text(
            numero,
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter).offset(y = px(100f + (120f - tamNumero) * .55f)),
            style = TextStyle(color = c.texto, fontSize = (tamNumero * escala / dens).sp, fontWeight = FontWeight.Light,
                letterSpacing = (-4 * escala / dens).sp),
        )
        androidx.compose.material3.Text(
            "KM/H",
            modifier = Modifier.align(androidx.compose.ui.Alignment.TopCenter).offset(y = px(232f)),
            style = TextStyle(color = c.apagado, fontSize = (16 * escala / dens).sp, letterSpacing = (2 * escala / dens).sp),
        )
    }
}
