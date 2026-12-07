package com.arthurbernardo.launcherrav4.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val RaioCartao = 20.dp

/** Toque com o "afundar" de 3% do protótipo, sem o efeito ripple (mais leve). */
@Composable
fun Modifier.toque(acao: () -> Unit): Modifier {
    val fonte = remember { MutableInteractionSource() }
    val apertado by fonte.collectIsPressedAsState()
    val escala by animateFloatAsState(if (apertado) .97f else 1f, label = "toque")
    return graphicsLayer { scaleX = escala; scaleY = escala }
        .clickable(interactionSource = fonte, indication = null, onClick = acao)
}

@Composable
fun Cartao(modifier: Modifier = Modifier, conteudo: @Composable BoxScope.() -> Unit) {
    val c = LocalCores.current
    val forma = RoundedCornerShape(if (c.classico) 12.dp else RaioCartao)
    Box(
        modifier
            .clip(forma)
            .then(if (c.classico) Modifier.background(Brush.verticalGradient(listOf(Color(0xD1282420), Color(0xE00A0908))))
                  else Modifier.background(c.painel))
            .border(1.dp, c.borda, forma)
            .then(if (c.classico) Modifier.drawWithContent {
                drawContent()
                // reflexo de vidro na metade de cima, como nas centrais de 2013
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .10f), Color.White.copy(alpha = .02f)), 0f, size.height * .42f),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height * .42f))
            } else Modifier),
        content = conteudo,
    )
}

@Composable
fun BotaoRedondo(icone: ImageVector, tamanho: Dp = 52.dp, cheio: Boolean = false, acao: () -> Unit) {
    val c = LocalCores.current
    Box(
        Modifier.size(tamanho).clip(CircleShape)
            .then(if (cheio) Modifier.background(c.selecionado) else Modifier)
            .toque(acao),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icone, null, Modifier.size(tamanho * .46f), tint = if (cheio) c.textoSelecionado else c.texto)
    }
}

@Composable
fun estiloRotulo() = TextStyle(
    color = LocalCores.current.prata, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.8.sp,
)
