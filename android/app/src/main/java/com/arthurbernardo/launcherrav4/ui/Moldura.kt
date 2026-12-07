package com.arthurbernardo.launcherrav4.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthurbernardo.launcherrav4.data.Conexao
import com.arthurbernardo.launcherrav4.data.EstadoCarro
import com.arthurbernardo.launcherrav4.sistema.Sistema
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class Pagina { INICIO, TELEFONE, VEICULO, APPS, AJUSTES, SOM }

/** Um item do menu lateral: abre uma página do launcher ou um app da central. */
data class ItemMenu(val rotulo: String, val icone: ImageVector, val pagina: Pagina? = null, val acao: (() -> Unit)? = null)

@Composable
fun MenuLateral(itens: List<ItemMenu>, rodape: ItemMenu, atual: Pagina, ir: (ItemMenu) -> Unit) {
    val c = LocalCores.current
    Column(
        Modifier.width(96.dp).fillMaxHeight()
            .then(if (c.classico) Modifier.background(Brush.horizontalGradient(listOf(Color(0xD9000000), Color(0xB3140F0C))))
                  else Modifier.background(c.fundo))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // A tela Som é aberta por Ajustes, então Ajustes continua marcado nela.
        itens.forEach { BotaoMenu(it, it.pagina == atual || (atual == Pagina.SOM && it.pagina == Pagina.AJUSTES), ir) }
        Spacer(Modifier.weight(1f))
        BotaoMenu(rodape, false, ir)
    }
}

@Composable
private fun BotaoMenu(item: ItemMenu, ativo: Boolean, ir: (ItemMenu) -> Unit) {
    val c = LocalCores.current
    Box(Modifier.width(96.dp).height(70.dp), contentAlignment = Alignment.Center) {
        if (ativo) {
            Box(Modifier.align(Alignment.CenterStart).width(4.dp).height(36.dp)
                .clip(RoundedCornerShape(2.dp)).background(c.destaque))
        }
        Column(
            Modifier.width(76.dp).height(70.dp).clip(RoundedCornerShape(16.dp))
                .background(if (ativo) c.botao else androidx.compose.ui.graphics.SolidColor(Color.Transparent)).toque { ir(item) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(item.icone, null, Modifier.size(28.dp), tint = if (ativo && c.classico) c.destaque2 else if (ativo) c.texto else c.apagado)
            Spacer(Modifier.height(4.dp))
            Text(item.rotulo, style = TextStyle(color = if (ativo) c.texto else c.apagado,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
fun BarraStatus(conexao: Conexao, ign: Boolean?) {
    val c = LocalCores.current
    var agora by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { agora = Date(); delay(1000) } }
    val br = Locale.forLanguageTag("pt-BR")
    Row(
        Modifier.fillMaxWidth().height(52.dp).padding(start = 18.dp, end = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(SimpleDateFormat("HH:mm", br).format(agora),
            style = TextStyle(color = c.texto, fontSize = 24.sp, fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.width(16.dp))
        Text(SimpleDateFormat("EEE, d MMM", br).format(agora).replace(".", ""),
            style = TextStyle(color = c.apagado, fontSize = 17.sp))
        Spacer(Modifier.weight(1f))
        val (txt, cor) = when (conexao) {
            Conexao.USB, Conexao.WIFI -> {
                val via = if (conexao == Conexao.USB) "Leitor USB" else "Leitor Wi-Fi"
                if (ign == false) "$via · carro desligado" to c.aviso else via to c.ok
            }
            Conexao.SIMULADOR -> "Simulador" to c.destaque
            Conexao.SEM_DADOS -> "Sem dados do carro" to c.perigo
        }
        Row(
            Modifier.clip(CircleShape).background(c.painel2).padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(cor))
            Spacer(Modifier.width(7.dp))
            Text(txt, style = TextStyle(color = c.texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
fun BarraInferior(e: EstadoCarro) {
    val c = LocalCores.current
    val ctx = LocalContext.current
    var volume by remember { mutableStateOf(Sistema.volume(ctx)) }
    // O volume também muda pelo volante; relê de tempos em tempos.
    LaunchedEffect(Unit) { while (true) { volume = Sistema.volume(ctx); delay(700) } }

    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Só aparece o que o leitor informa (campo ausente = desconhecido, docs/dados-do-carro.md).
        e.tempExt?.let { t ->
            Chip(Icones.temp) {
                Valor("${t.roundToInt()}°C")
                Text("ext.", style = TextStyle(color = c.apagado, fontSize = 16.sp))
            }
        }
        e.ac?.let { ligado ->
            Chip(Icones.ventilador) {
                Text("A/C", style = TextStyle(color = if (ligado) c.destaque else c.apagado,
                    fontSize = 17.sp, fontWeight = FontWeight.Bold))
                Text(if (ligado) "ligado" else "desligado", style = TextStyle(color = c.apagado, fontSize = 16.sp))
            }
        }
        e.portas?.abertas?.let { abertas ->
            Chip(Icones.porta, cor = if (abertas > 0) c.perigo else null) {
                Text(
                    when (abertas) { 0 -> "Portas fechadas"; 1 -> "Porta aberta"; else -> "$abertas portas abertas" },
                    style = TextStyle(color = if (abertas > 0) c.perigo else c.texto, fontSize = 17.sp),
                )
            }
        }
        val comb = e.comb
        if (comb != null) {
            Chip(Icones.combustivel, Modifier.weight(1f)) {
                LinearProgressIndicator(
                    progress = { comb / 100f },
                    modifier = Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = if (comb < 12) c.aviso else c.prata, trackColor = c.linha, drawStopIndicator = {}, gapSize = 0.dp,
                )
                Valor("${comb.roundToInt()}%")
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BotaoRedondo(Icones.menos, 48.dp) { Sistema.mudarVolume(ctx, -1); volume = Sistema.volume(ctx) }
            Text("$volume", Modifier.width(36.dp), style = TextStyle(color = c.texto, fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center))
            BotaoRedondo(Icones.mais, 48.dp) { Sistema.mudarVolume(ctx, +1); volume = Sistema.volume(ctx) }
        }
    }
}

@Composable
private fun Chip(
    icone: ImageVector, modifier: Modifier = Modifier, cor: androidx.compose.ui.graphics.Color? = null,
    conteudo: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    val c = LocalCores.current
    Row(
        modifier.height(50.dp).clip(RoundedCornerShape(14.dp)).background(c.painel).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Icon(icone, null, Modifier.size(24.dp), tint = cor ?: c.texto)
        conteudo()
    }
}

@Composable
private fun Valor(txt: String?) {
    Text(txt ?: "—", style = TextStyle(color = LocalCores.current.texto, fontSize = 17.sp, fontWeight = FontWeight.Bold))
}
