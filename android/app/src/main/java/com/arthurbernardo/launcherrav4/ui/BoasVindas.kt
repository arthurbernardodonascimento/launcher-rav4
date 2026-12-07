package com.arthurbernardo.launcherrav4.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * Animação de boas-vindas ao ligar o carro (protótipo v4: "RAV4", linha azul e saudação).
 * Dura cerca de 3,5 s e chama [fim] ao terminar. Tocar na tela pula.
 */
@Composable
fun BoasVindas(fim: () -> Unit) {
    val c = LocalCores.current
    val marca = remember { Animatable(0f) }
    val linha = remember { Animatable(0f) }
    val saudacao = remember { Animatable(0f) }
    val tudo = remember { Animatable(1f) }
    val hora = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val texto = when { hora < 5 -> "Boa noite"; hora < 12 -> "Bom dia"; hora < 18 -> "Boa tarde"; else -> "Boa noite" }

    LaunchedEffect(Unit) {
        launch { marca.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
        launch { delay(300); linha.animateTo(1f, tween(2200, easing = FastOutSlowInEasing)) }
        launch { delay(1100); saudacao.animateTo(1f, tween(800)) }
        delay(2900)
        tudo.animateTo(0f, tween(700))
        fim()
    }

    Box(
        Modifier.fillMaxSize().alpha(tudo.value).background(Color.Black)
            .toque(fim),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("RAV4", Modifier.alpha(marca.value).offset(y = (10 * (1 - marca.value)).dp).padding(start = 30.dp),
                style = TextStyle(color = Color(0xFFE9EDF2), fontSize = 92.sp, fontWeight = FontWeight.ExtraLight, letterSpacing = 30.sp))
            Spacer(Modifier.height(26.dp))
            Box(Modifier.width(260.dp).height(2.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xFF1A1F26))) {
                Box(Modifier.fillMaxWidth(linha.value).fillMaxHeight().background(c.destaque))
            }
            Spacer(Modifier.height(26.dp))
            Text("$texto · bem-vindo de volta", Modifier.alpha(saudacao.value).offset(y = (8 * (1 - saudacao.value)).dp),
                style = TextStyle(color = Color(0xFF8792A2), fontSize = 18.sp, letterSpacing = 1.sp))
        }
    }
}
