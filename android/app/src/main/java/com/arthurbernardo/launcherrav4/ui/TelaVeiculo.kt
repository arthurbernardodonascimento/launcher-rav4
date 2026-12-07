package com.arthurbernardo.launcherrav4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthurbernardo.launcherrav4.data.EstadoCarro
import com.arthurbernardo.launcherrav4.data.Portas
import kotlin.math.min
import kotlin.math.roundToInt

/** Tela Veículo: portas no desenho do carro, conta-giros, 4WD LOCK e o resto que o leitor informa. */
@Composable
fun TelaVeiculo(e: EstadoCarro, falhas: List<String>) {
    Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CartaoPortas(e.portas, Modifier.width(330.dp).fillMaxHeight())
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Cartao(Modifier.weight(1f).fillMaxWidth()) {
                Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 12.dp)) {
                    Text("ROTAÇÃO", style = estiloRotulo())
                    ContaGiros(e.rpm, Modifier.weight(1f).fillMaxWidth())
                }
            }
            CartaoLock(e.lock4, e.vel)
        }
        Cartao(Modifier.width(330.dp).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("TOYOTA RAV4 · 2013", style = estiloRotulo())
                Spacer(Modifier.height(2.dp))
                Info("Ignição", when (e.ign) { true -> "ligada"; false -> "desligada"; null -> null })
                Info("Velocidade", e.vel?.let { "${it.roundToInt()} km/h" })
                Info("Câmbio", e.cambio?.let { k -> if ((k == 'D' || k == 'S') && e.marcha != null) "$k · ${e.marcha}ª" else "$k" })
                Info("Faróis", e.farol?.let { mapOf("off" to "apagados", "lanterna" to "lanterna", "baixo" to "baixo", "alto" to "alto")[it] ?: it })
                Info("Freio de mão", e.freioMao?.let { if (it) "puxado" else "solto" }, alerta = e.freioMao == true)
                Info("Combustível", e.comb?.let { "${it.roundToInt()}%" }, alerta = (e.comb ?: 100f) < 12)
                Info("Temp. do motor", e.tempMotor?.let { "${it.roundToInt()} °C" }, alerta = (e.tempMotor ?: 0f) > 105)
                Info("Temp. externa", e.tempExt?.let { "${it.roundToInt()} °C" })
                Info("Bateria", e.bateria?.let { "%.1f V".format(it).replace('.', ',') }, alerta = (e.bateria ?: 99f) < 11.8f && (e.rpm ?: 0) > 0)
                Info("A/C", e.ac?.let { if (it) "ligado" else "desligado" })
                Info("Falhas (DTC)", if (falhas.isEmpty()) "nenhuma" else falhas.joinToString(", "), alerta = falhas.isNotEmpty())
            }
        }
    }
}

@Composable
private fun Info(nome: String, valor: String?, alerta: Boolean = false) {
    val c = LocalCores.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.painel2).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(nome, Modifier.weight(1f), style = TextStyle(color = c.apagado, fontSize = 15.sp))
        Text(valor ?: "—", style = TextStyle(color = if (alerta) c.perigo else c.texto, fontSize = 17.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun CartaoLock(lock4: Boolean?, vel: Float?) {
    val c = LocalCores.current
    val ligado = lock4 == true
    val fundo by animateColorAsState(if (ligado) c.lock.copy(alpha = .16f) else c.painel, tween(500), label = "lock")
    Cartao(Modifier.fillMaxWidth().height(110.dp)) {
        Row(Modifier.fillMaxSize().background(fundo).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(58.dp).clip(CircleShape).background(if (ligado) c.lock else c.painel2), contentAlignment = Alignment.Center) {
                Icon(Icones.lock4, null, Modifier.size(30.dp), tint = if (ligado) Color(0xFF1A1200) else c.apagado)
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text("4WD LOCK", style = TextStyle(color = c.texto, fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp))
                Text(
                    when (lock4) {
                        true -> if ((vel ?: 0f) >= 32) "Travado · solta sozinho acima de 40 km/h" else "Travado · tração 50/50 nas quatro rodas"
                        false -> "Livre · tração automática"
                        null -> "Sem informação do leitor"
                    },
                    style = TextStyle(color = if (ligado) c.lock else c.apagado, fontSize = 16.sp),
                )
            }
        }
    }
}

// ---------- conta-giros ----------
private const val RPM_MAX = 7000f
private const val RPM_VERMELHO = 6000f

@Composable
private fun ContaGiros(rpm: Int?, modifier: Modifier) {
    val c = LocalCores.current
    val v by animateFloatAsState((rpm ?: 0).toFloat(), tween(110, easing = LinearEasing), label = "rpm")
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val lado = min(maxWidth.value, maxHeight.value * 1.25f)
        Canvas(Modifier.size(lado.dp, (lado * .8f).dp)) {
            val r = size.width * .42f
            val centro = Offset(size.width / 2, size.height * .58f)
            val caixa = Offset(centro.x - r, centro.y - r)
            val tam = Size(2 * r, 2 * r)
            val a0 = 150f; val varre = 240f
            drawArc(c.linha, a0, varre, false, caixa, tam, style = Stroke(14f, cap = StrokeCap.Round))
            val fVerm = RPM_VERMELHO / RPM_MAX
            drawArc(c.perigo.copy(alpha = .35f), a0 + varre * fVerm, varre * (1 - fVerm), false, caixa, tam, style = Stroke(14f))
            val f = (v / RPM_MAX).coerceIn(0f, 1f)
            if (rpm != null) drawArc(if (v >= RPM_VERMELHO) c.perigo else c.ponteiro, a0, varre * f.coerceAtLeast(.003f), false, caixa, tam,
                style = Stroke(14f, cap = StrokeCap.Round))
            for (k in 0..7) {
                val ang = Math.toRadians((a0 + varre * k / 7f).toDouble())
                val p1 = Offset(centro.x + (r - 22) * kotlin.math.cos(ang).toFloat(), centro.y + (r - 22) * kotlin.math.sin(ang).toFloat())
                val p2 = Offset(centro.x + (r - 38) * kotlin.math.cos(ang).toFloat(), centro.y + (r - 38) * kotlin.math.sin(ang).toFloat())
                drawLine(if (k >= 6) c.perigo else c.apagado, p1, p2, 3f, StrokeCap.Round)
            }
        }
        Column(Modifier.offset(y = (lado * .04f).dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (rpm == null) "—" else "${(v / 10).roundToInt() * 10}",
                style = TextStyle(color = c.texto, fontSize = (lado * .17f).sp, fontWeight = FontWeight.Light))
            Text("RPM", style = TextStyle(color = c.apagado, fontSize = 16.sp, letterSpacing = 2.sp))
        }
    }
}

// ---------- RAV4 visto de cima (mesmo desenho do protótipo, frente para cima) ----------
private fun caminho(d: String): Path = PathParser().parsePathString(d).toPath()

private val corpo by lazy { caminho("M72 20 Q110 12 148 20 Q178 28 180 72 L182 150 L182 384 Q181 414 150 420 Q110 426 70 420 Q39 414 38 384 L38 150 L40 72 Q42 28 72 20Z") }
private val farois by lazy { caminho("M47 46 Q52 28 76 23 L72 35 Q57 40 51 54Z M173 46 Q168 28 144 23 L148 35 Q163 40 169 54Z") }
private val parabrisa by lazy { caminho("M56 131 Q110 114 164 131 L156 177 Q110 167 64 177Z") }
private val vidroTras by lazy { caminho("M64 323 Q110 331 156 323 L152 364 Q110 372 68 364Z") }
private val lanternas by lazy { caminho("M43 388 Q45 410 67 416 L65 404 Q51 400 47 384Z M177 388 Q175 410 153 416 L155 404 Q169 400 173 384Z") }
private val retrovisores by lazy { caminho("M38 160 L20 164 Q15 172 22 179 L38 177Z M182 160 L200 164 Q205 172 198 179 L182 177Z") }
private val tampa by lazy { caminho("M72 372 Q110 380 148 372 L150 408 Q110 416 70 408Z") }

@Composable
private fun CartaoPortas(portas: Portas?, modifier: Modifier) {
    val c = LocalCores.current
    Cartao(modifier) {
        Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("PORTAS", Modifier.fillMaxWidth(), style = estiloRotulo())
            CarroCima(portas, Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp))
            val abertas = portas?.let {
                listOfNotNull("dianteira esq.".takeIf { _ -> it.mot }, "dianteira dir.".takeIf { _ -> it.pas },
                    "traseira esq.".takeIf { _ -> it.te }, "traseira dir.".takeIf { _ -> it.td }, "porta-malas".takeIf { _ -> it.mala })
            }
            Text(
                when { abertas == null -> "Sem informação das portas"; abertas.isEmpty() -> "Todas as portas fechadas"
                    else -> "Aberta: " + abertas.joinToString(", ") },
                style = TextStyle(color = if (abertas.isNullOrEmpty()) c.apagado else c.perigo, fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun CarroCima(portas: Portas?, modifier: Modifier) {
    val c = LocalCores.current
    val mot by animateFloatAsState(if (portas?.mot == true) 1f else 0f, tween(350), label = "mot")
    val pas by animateFloatAsState(if (portas?.pas == true) 1f else 0f, tween(350), label = "pas")
    val te by animateFloatAsState(if (portas?.te == true) 1f else 0f, tween(350), label = "te")
    val td by animateFloatAsState(if (portas?.td == true) 1f else 0f, tween(350), label = "td")
    val mala by animateFloatAsState(if (portas?.mala == true) 1f else 0f, tween(350), label = "mala")
    val lataria = remember { Brush.horizontalGradient(listOf(Color(0xFF0B0D10), Color(0xFF3A4049), Color(0xFF0B0D10)), 38f, 182f) }
    val teto = remember { Brush.horizontalGradient(listOf(Color(0xFF101318), Color(0xFF4A515B), Color(0xFF101318)), 62f, 158f) }
    val vidro = remember { Brush.verticalGradient(listOf(Color(0xFF090C10), Color(0xFF202A35))) }

    Canvas(modifier) {
        // Caixa do desenho: x -24..244, y 4..432
        val esc = min(size.width / 268f, size.height / 428f)
        translate((size.width - 268f * esc) / 2 + 24f * esc, (size.height - 428f * esc) / 2 - 4f * esc) {
            scale(esc, esc, pivot = Offset.Zero) {
                drawOval(Color.Black.copy(alpha = if (c.claro) .12f else .35f), Offset(14f, 8f), Size(192f, 428f))
                listOf(29f to 80f, 174f to 80f, 29f to 316f, 174f to 316f).forEach { (x, y) ->
                    drawRoundRect(Color(0xFF07090B), Offset(x, y), Size(17f, 56f), CornerRadius(7f))
                }
                drawPath(corpo, lataria)
                drawPath(corpo, Color.White.copy(alpha = .14f), style = Stroke(1f))
                drawPath(farois, Color(0xFFE9F3FF).copy(alpha = .9f))
                drawPath(parabrisa, vidro)
                drawRoundRect(teto, Offset(62f, 177f), Size(96f, 146f), CornerRadius(12f))
                drawLine(Color(0xFFD3D9E0), Offset(71f, 186f), Offset(71f, 314f), 3f, StrokeCap.Round)
                drawLine(Color(0xFFD3D9E0), Offset(149f, 186f), Offset(149f, 314f), 3f, StrokeCap.Round)
                drawPath(vidroTras, vidro)
                drawPath(lanternas, Color(0xFFD11F2D))
                if (mala > .5f) drawPath(tampa, c.perigo) else drawPath(tampa, lataria)
                porta(35f, 178f, 70f, mot, esquerda = true, c.perigo, lataria)
                porta(35f, 251f, 66f, te, esquerda = true, c.perigo, lataria)
                porta(173f, 178f, 70f, pas, esquerda = false, c.perigo, lataria)
                porta(173f, 251f, 66f, td, esquerda = false, c.perigo, lataria)
                drawPath(retrovisores, Color(0xFF2A3038))
            }
        }
    }
}

/** Porta gira até 38° na dobradiça da frente, como no protótipo. */
private fun DrawScope.porta(x: Float, y: Float, h: Float, abertura: Float, esquerda: Boolean, vermelho: Color, lataria: Brush) {
    val pivo = if (esquerda) Offset(x, y) else Offset(x + 12f, y)
    rotate(if (esquerda) 38f * abertura else -38f * abertura, pivo) {
        if (abertura > .05f) drawRoundRect(vermelho, Offset(x, y), Size(12f, h), CornerRadius(3f))
        else drawRoundRect(lataria, Offset(x, y), Size(12f, h), CornerRadius(3f))
        drawRoundRect(Color.Black.copy(alpha = .5f), Offset(x, y), Size(12f, h), CornerRadius(3f), style = Stroke(1.2f))
    }
}
