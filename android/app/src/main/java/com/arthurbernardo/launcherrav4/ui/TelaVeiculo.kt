package com.arthurbernardo.launcherrav4.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.graphics.drawscope.clipPath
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

/**
 * Tela Veículo no layout do protótipo v4: perfil do carro com resumo, portas vistas de cima,
 * rotação, temperatura do motor e três cartões pequenos. O que o leitor não manda aparece como "—".
 */
@Composable
fun TelaVeiculo(e: EstadoCarro, falhas: List<String>) {
    Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CartaoPerfil(e, Modifier.weight(1.25f).fillMaxWidth())
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Cartao(Modifier.weight(1f).fillMaxHeight()) {
                    Medidor(e.rpm?.toFloat(), 0f, 7000f, .86f, "rpm", "ROTAÇÃO · CAN", Modifier.fillMaxSize().padding(8.dp))
                }
                Cartao(Modifier.weight(1f).fillMaxHeight()) {
                    Medidor(e.tempMotor, 40f, 120f, .88f, "°C", "TEMP. MOTOR · CAN", Modifier.fillMaxSize().padding(8.dp))
                }
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val c = LocalCores.current
                    CartaoPequeno("Consumo instant.", null, Modifier.weight(1f))
                    CartaoPequeno("Bateria", e.bateria?.let { "%.1f V".format(it).replace('.', ',') }, Modifier.weight(1f),
                        if ((e.bateria ?: 99f) < 11.8f && (e.rpm ?: 0) > 0) c.perigo else null)
                    CartaoPequeno("Falhas (DTC)", if (falhas.isEmpty()) "Nenhuma" else falhas.joinToString(", "), Modifier.weight(1f),
                        if (falhas.isEmpty()) c.ok else c.perigo)
                }
            }
        }
        CartaoPortas(e.portas, e.capo, Modifier.width(250.dp).fillMaxHeight())
    }
}

@Composable
private fun Selo(txt: String) {
    val c = LocalCores.current
    Text(txt, Modifier.padding(start = 8.dp).clip(RoundedCornerShape(5.dp)).background(c.painel2).padding(horizontal = 6.dp, vertical = 2.dp),
        style = TextStyle(color = c.apagado, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = .6.sp))
}

@Composable
private fun CartaoPequeno(nome: String, valor: String?, modifier: Modifier, cor: Color? = null) {
    val c = LocalCores.current
    Cartao(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(nome, style = TextStyle(color = c.apagado, fontSize = 15.sp))
            Selo("CAN")
            Spacer(Modifier.weight(1f))
            Text(valor ?: "—", style = TextStyle(color = cor ?: c.texto, fontSize = 21.sp, fontWeight = FontWeight.SemiBold), maxLines = 1)
        }
    }
}

@Composable
private fun CartaoPerfil(e: EstadoCarro, modifier: Modifier) {
    val c = LocalCores.current
    val lock = e.lock4 == true
    val terra by animateFloatAsState(if (lock) 1f else 0f, tween(700), label = "terra")
    Cartao(modifier) {
        // No 4WD LOCK o fundo ganha um tom de terra embaixo, como no protótipo.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to c.painel, .55f to c.painel, 1f to lerpCor(c.painel, Color(0xFF7A5835), .22f * terra))))
        Column(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("TOYOTA RAV4 · 2013", style = estiloRotulo())
                Spacer(Modifier.weight(1f))
                if (lock) Row(Modifier.clip(CircleShape).background(c.lock).padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icones.lock4, null, Modifier.size(15.dp), tint = Color(0xFF1A1200))
                    Spacer(Modifier.width(6.dp))
                    Text("4WD LOCK", style = TextStyle(color = Color(0xFF1A1200), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp))
                }
            }
            CarroPerfil(e.portas, e.capo == true, terra, Modifier.weight(1f).fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Resumo("Autonomia", null, Modifier.weight(1f))
                Resumo("Combustível", e.comb?.let { "${it.roundToInt()}%" }, Modifier.weight(1f))
                Resumo("Odômetro", null, Modifier.weight(1f))
                Resumo("Próx. revisão", null, Modifier.weight(1f))
            }
        }
    }
}

private fun lerpCor(a: Color, b: Color, f: Float) = androidx.compose.ui.graphics.lerp(a, b, f)

@Composable
private fun Resumo(nome: String, valor: String?, modifier: Modifier) {
    val c = LocalCores.current
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(c.painel2).padding(horizontal = 16.dp, vertical = 9.dp)) {
        Text(nome.uppercase(), style = TextStyle(color = c.prata, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp))
        Text(valor ?: "—", style = TextStyle(color = c.texto, fontSize = 20.sp, fontWeight = FontWeight.SemiBold))
    }
}

// ---------- medidor redondo (rotação e temperatura), geometria do protótipo: caixa 230x200 ----------
@Composable
private fun Medidor(valor: Float?, min: Float, max: Float, vermelho: Float, unidade: String, rotulo: String, modifier: Modifier) {
    val c = LocalCores.current
    val v by animateFloatAsState(valor ?: min, tween(110, easing = LinearEasing), label = rotulo)
    BoxWithConstraints(modifier) {
        val esc = min(maxWidth.value / 230f, maxHeight.value / 200f)   // dp por unidade do desenho
        val sobraY = (maxHeight.value - 200f * esc) / 2
        Canvas(Modifier.fillMaxSize()) {
            val k = size.width / maxWidth.value * esc                     // px por unidade
            val ox = (size.width - 230f * k) / 2
            val oy = (size.height - 200f * k) / 2
            val r = 86f * k
            val caixa = Offset(ox + (115f - 86f) * k, oy + (112f - 86f) * k)
            val tam = Size(2 * r, 2 * r)
            val traço = Stroke(6f * k, cap = StrokeCap.Round)
            drawArc(c.linha, 135f, 270f, false, caixa, tam, style = traço)
            drawArc(c.perigo, 135f + 270f * vermelho, 270f * (1 - vermelho), false, caixa, tam, style = traço)
            if (valor != null) {
                val f = ((v - min) / (max - min)).coerceIn(.001f, 1f)
                drawArc(c.ponteiro, 135f, 270f * f, false, caixa, tam, style = traço)
            }
        }
        Text(if (valor == null) "—" else v.roundToInt().toString(),
            Modifier.align(Alignment.TopCenter).offset(y = (sobraY + 72f * esc).dp),
            style = TextStyle(color = c.texto, fontSize = (46f * esc).sp, fontWeight = FontWeight.Light))
        Text(unidade, Modifier.align(Alignment.TopCenter).offset(y = (sobraY + 128f * esc).dp),
            style = TextStyle(color = c.apagado, fontSize = (13f * esc).sp))
        Text(rotulo, Modifier.align(Alignment.TopCenter).offset(y = (sobraY + 178f * esc).dp),
            style = TextStyle(color = c.apagado, fontSize = (13f * esc).sp, letterSpacing = 1.5.sp))
    }
}

// ---------- RAV4 de perfil (lado do motorista, frente para a esquerda), caixa 640x222 ----------
private val perfilCorpo by lazy { caminho("M62 166 L52 160 Q44 148 46 132 Q48 120 60 116 L104 104 Q160 96 214 92 L264 52 Q278 43 300 42 L470 46 Q512 49 534 60 L566 92 L576 128 Q580 148 576 162 L566 166 L516 166 A46 46 0 0 0 424 166 L196 166 A46 46 0 0 0 104 166 Z") }
private val perfilTerreno by lazy { caminho("M0 222 L0 203 Q40 196 90 201 Q150 208 210 202 Q270 197 330 203 Q400 209 470 202 Q540 196 640 202 L640 222Z") }
private val perfilBarro by lazy { caminho("M30 170 L30 140 Q52 130 70 141 Q86 128 104 137 Q124 126 146 135 Q170 140 196 132 Q228 141 260 134 Q300 143 340 135 Q380 142 420 134 Q452 141 484 132 Q510 139 536 130 Q556 137 590 128 L600 170Z") }
private val perfilArcos by lazy { caminho("M104 166 A46 46 0 0 1 196 166 M424 166 A46 46 0 0 1 516 166") }
private val perfilSaias by lazy { caminho("M196 166 L424 166 L424 155 L196 157Z M516 166 L566 166 L574 150 L520 153Z M62 166 L104 166 L102 155 L54 157Z") }
private val perfilVidros by lazy { caminho("M238 96 L274 56 Q286 50 304 50 L466 53 Q502 56 526 68 L548 82 L500 86 Z") }
private val perfilColunas by lazy { caminho("M356 51 L365 51 L366 92 L357 93Z M461 53 L473 54 L483 88 L471 89Z") }
private val perfilRack by lazy { caminho("M300 40 L470 44 Q494 46 508 51") }
private val perfilAerofolio by lazy { caminho("M492 49 Q520 51 538 62") }
private val perfilVinco by lazy { caminho("M114 113 Q330 104 572 96") }
private val perfilVinco2 by lazy { caminho("M120 138 Q330 131 576 124") }
private val perfilPortas by lazy { caminho("M238 96 L212 128 L208 158 M361 94 L363 158 M486 88 L492 116") }
private val perfilRetrovisor by lazy { caminho("M240 90 Q252 81 266 86 L264 98 L244 99Z") }
private val perfilFarol by lazy { caminho("M60 116 L104 104 L122 110 L68 128Z") }
private val perfilGrade by lazy { caminho("M48 142 L76 138 L80 154 L52 157Z") }
private val perfilLanterna by lazy { caminho("M562 90 L570 94 L576 124 L566 122Z") }
private val portaDianteira by lazy { caminho("M238 97 L360 95 L362 157 L210 159 L212 129Z") }
private val portaTraseira by lazy { caminho("M366 95 L486 89 L492 116 Q470 122 462 148 L462 157 L364 158Z") }
private val perfilCapo by lazy { caminho("M60 116 L104 104 Q160 96 214 92 L238 96 L226 110 Q160 112 104 118 L68 128Z") }
private val portaMalas by lazy { caminho("M534 61 L566 93 L574 126 L556 126 L548 84Z") }

@Composable
private fun CarroPerfil(portas: Portas?, capoAberto: Boolean, terra: Float, modifier: Modifier) {
    val capo by animateFloatAsState(if (capoAberto) 1f else 0f, tween(300), label = "pcapo")
    val c = LocalCores.current
    val mot by animateFloatAsState(if (portas?.mot == true) 1f else 0f, tween(300), label = "pmot")
    val te by animateFloatAsState(if (portas?.te == true) 1f else 0f, tween(300), label = "pte")
    val mala by animateFloatAsState(if (portas?.mala == true) 1f else 0f, tween(300), label = "pmala")
    val lataria = remember { Brush.verticalGradient(0f to Color(0xFF5A626D), .18f to Color(0xFF2A2F36), .55f to Color(0xFF121519), 1f to Color(0xFF07080A), startY = 42f, endY = 166f) }
    val vidro = remember { Brush.verticalGradient(listOf(Color(0xFF090C10), Color(0xFF202A35)), 50f, 96f) }
    val chao = remember { Brush.verticalGradient(listOf(Color(0xFF7A5835), Color(0xFF3B2A19)), 196f, 222f) }
    // Poeira saindo das rodas no 4WD LOCK. Só anima enquanto o LOCK está ligado (economiza a CPU da central).
    val tempo = if (terra > 0f) {
        val t by rememberInfiniteTransition(label = "poeira").animateFloat(
            0f, 1f, infiniteRepeatable(tween(1600, easing = LinearEasing)), label = "puff")
        t
    } else 0f

    Canvas(modifier) {
        val esc = min(size.width / 640f, size.height / 222f)
        translate((size.width - 640f * esc) / 2, (size.height - 222f * esc) / 2) {
            scale(esc, esc, pivot = Offset.Zero) {
                if (terra > 0f) drawPath(perfilTerreno, chao, alpha = terra)
                drawOval(Color.Black.copy(alpha = .45f - .25f * terra), Offset(30f, 197f), Size(580f, 18f))
                // Carroceria: o protótipo estica 20% na vertical (translate(0,-41) scale(1,1.2)).
                translate(0f, -41f) {
                    scale(1f, 1.2f, pivot = Offset.Zero) {
                        drawPath(perfilCorpo, lataria)
                        if (terra > 0f) {
                            clipPath(perfilCorpo) { drawPath(perfilBarro, Color(0xFF6E4F2F), alpha = .9f * terra) }
                        }
                        drawPath(perfilCorpo, Color.White.copy(alpha = .32f), style = Stroke(1.2f))
                        drawPath(perfilArcos, Color(0xFF14171C), style = Stroke(8f))
                        drawPath(perfilSaias, Color(0xFF14171C))
                        drawPath(perfilVidros, vidro)
                        drawPath(perfilColunas, Color(0xFF0D1014))
                        drawPath(perfilRack, Color(0xFFCFD6DE), style = Stroke(3f, cap = StrokeCap.Round))
                        drawLine(Color(0xFF8A939F), Offset(318f, 43f), Offset(318f, 40f), 4f)
                        drawLine(Color(0xFF8A939F), Offset(462f, 46f), Offset(462f, 43f), 4f)
                        drawPath(perfilAerofolio, Color(0xFF1B1F25), style = Stroke(4f, cap = StrokeCap.Round))
                        drawPath(perfilVinco, Color.White.copy(alpha = .24f), style = Stroke(1.5f))
                        drawPath(perfilVinco2, Color.Black.copy(alpha = .28f), style = Stroke(1.2f))
                        drawPath(perfilPortas, Color.Black.copy(alpha = .45f), style = Stroke(1.4f))
                        drawRoundRect(Color(0xFF2A3038), Offset(326f, 103f), Size(20f, 4f), CornerRadius(2f))
                        drawRoundRect(Color(0xFF2A3038), Offset(450f, 100f), Size(20f, 4f), CornerRadius(2f))
                        drawPath(perfilRetrovisor, Color(0xFF3A414B))
                        drawPath(perfilFarol, Color(0xFFEEF5FF), alpha = .92f)
                        drawPath(perfilGrade, Color(0xFF0D1014))
                        drawPath(perfilLanterna, Color(0xFFD11F2D))
                        if (mot > 0f) drawPath(portaDianteira, c.perigo, alpha = .55f * mot)
                        if (te > 0f) drawPath(portaTraseira, c.perigo, alpha = .55f * te)
                        if (mala > 0f) drawPath(portaMalas, c.perigo, alpha = .55f * mala)
                        if (capo > 0f) drawPath(perfilCapo, c.perigo, alpha = .55f * capo)
                    }
                }
                if (terra > 0f) drawLine(c.lock.copy(alpha = terra), Offset(150f, 200f), Offset(470f, 200f), 3f,
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                roda(150f, 164f, c.lock.copy(alpha = terra))
                roda(470f, 164f, c.lock.copy(alpha = terra))
                if (terra > 0f) poeira(tempo, terra)
            }
        }
    }
}

/** Nuvens do protótipo: (x, y, raio, atraso em fração do ciclo de 1,6 s). */
private val nuvens = listOf(
    floatArrayOf(528f, 196f, 9f, 0f), floatArrayOf(550f, 189f, 12f, .31f), floatArrayOf(578f, 194f, 8f, .62f),
    floatArrayOf(206f, 198f, 7f, .31f), floatArrayOf(226f, 191f, 9f, 0f),
)

/** Cada nuvem cresce de 0,6x a 1,6x, sobe e vai para trás do carro, sumindo (keyframes "puff" do protótipo). */
private fun DrawScope.poeira(t: Float, terra: Float) {
    nuvens.forEach { (x, y, r, atraso) ->
        val p = (t - atraso + 1f) % 1f
        drawCircle(Color(0xFFA88A63).copy(alpha = .55f * (1f - p) * terra), r * (.6f + p),
            Offset(x + 26f * p, y - 10f * p))
    }
}

private fun DrawScope.roda(cx: Float, cy: Float, contornoLock: Color) {
    drawCircle(Color(0xFF0A0C0F), 40f, Offset(cx, cy))
    if (contornoLock.alpha > 0f) drawCircle(contornoLock, 40f, Offset(cx, cy), style = Stroke(4f))
    val aroLocal = Brush.linearGradient(listOf(Color(0xFFE3E8EE), Color(0xFF6B7480)), Offset(cx - 29f, cy - 29f), Offset(cx + 29f, cy + 29f))
    drawCircle(aroLocal, 29f, Offset(cx, cy))
    drawCircle(Color(0xFF1A1E24), 27f, Offset(cx, cy))
    val raio = Path().apply {
        moveTo(cx - 3.2f, cy - 7f); lineTo(cx - 6f, cy - 26f); lineTo(cx + 6f, cy - 26f); lineTo(cx + 3.2f, cy - 7f); close()
    }
    for (i in 0 until 5) rotate(i * 72f, Offset(cx, cy)) { drawPath(raio, aroLocal) }
    drawCircle(Color(0xFF9AA3AE), 7f, Offset(cx, cy))
    drawCircle(Color(0xFF2A3038), 3f, Offset(cx, cy))
}

// ---------- RAV4 visto de cima (mesmo desenho do protótipo, frente para cima) ----------
private fun caminho(d: String): Path = PathParser().parsePathString(d).toPath()

private val corpo by lazy { caminho("M72 20 Q110 12 148 20 Q178 28 180 72 L182 150 L182 384 Q181 414 150 420 Q110 426 70 420 Q39 414 38 384 L38 150 L40 72 Q42 28 72 20Z") }
private val farois by lazy { caminho("M47 46 Q52 28 76 23 L72 35 Q57 40 51 54Z M173 46 Q168 28 144 23 L148 35 Q163 40 169 54Z") }
private val parabrisa by lazy { caminho("M56 131 Q110 114 164 131 L156 177 Q110 167 64 177Z") }
private val vidroTras by lazy { caminho("M64 323 Q110 331 156 323 L152 364 Q110 372 68 364Z") }
private val lanternas by lazy { caminho("M43 388 Q45 410 67 416 L65 404 Q51 400 47 384Z M177 388 Q175 410 153 416 L155 404 Q169 400 173 384Z") }
private val retrovisores by lazy { caminho("M38 160 L20 164 Q15 172 22 179 L38 177Z M182 160 L200 164 Q205 172 198 179 L182 177Z") }
private val tampaCapo by lazy { caminho("M72 22 Q110 14 148 22 Q174 30 176 72 L172 124 Q110 110 48 124 L44 72 Q46 30 72 22Z") }
private val tampa by lazy { caminho("M72 372 Q110 380 148 372 L150 408 Q110 416 70 408Z") }

@Composable
private fun CartaoPortas(portas: Portas?, capo: Boolean?, modifier: Modifier) {
    val c = LocalCores.current
    Cartao(modifier) {
        Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("PORTAS", style = estiloRotulo()); Selo("CAN")
            }
            CarroCima(portas, capo == true, Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp))
            val abertas = if (portas == null && capo == null) null else (listOfNotNull("capô".takeIf { capo == true }) + (portas?.let {
                listOfNotNull("dianteira esq.".takeIf { _ -> it.mot }, "dianteira dir.".takeIf { _ -> it.pas },
                    "traseira esq.".takeIf { _ -> it.te }, "traseira dir.".takeIf { _ -> it.td }, "porta-malas".takeIf { _ -> it.mala })
            } ?: emptyList()))
            Text(
                when { abertas == null -> "Sem informação das portas"; abertas.isEmpty() -> "Todas as portas fechadas"
                    else -> "Aberta: " + abertas.joinToString(", ") },
                style = TextStyle(color = if (abertas.isNullOrEmpty()) c.apagado else c.perigo, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            )
        }
    }
}

@Composable
private fun CarroCima(portas: Portas?, capoAberto: Boolean, modifier: Modifier) {
    val capo by animateFloatAsState(if (capoAberto) 1f else 0f, tween(350), label = "capo")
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
                if (capo > 0f) drawPath(tampaCapo, c.perigo, alpha = .6f * capo)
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
