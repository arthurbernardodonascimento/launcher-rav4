package com.arthurbernardo.launcherrav4.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthurbernardo.launcherrav4.sistema.Sistema

private val TECLAS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to "",
)

/**
 * Tela Telefone: teclado próprio (disca pelo app Bluetooth da central) e atalhos para as telas dele.
 * Contatos e recentes não aparecem aqui porque o app da FYT não os compartilha com outros apps.
 */
@Composable
fun TelaTelefone() {
    val c = LocalCores.current
    val ctx = LocalContext.current
    var numero by rememberSaveable { mutableStateOf("") }

    Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Cartao(Modifier.width(430.dp).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (numero.isEmpty()) "Digite o número" else numero,
                    Modifier.fillMaxWidth().height(52.dp).padding(top = 6.dp),
                    style = TextStyle(color = if (numero.isEmpty()) c.apagado else c.texto, fontSize = if (numero.isEmpty()) 20.sp else 32.sp,
                        fontWeight = FontWeight.Light, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
                    maxLines = 1, overflow = TextOverflow.StartEllipsis)
                Column(Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TECLAS.chunked(3).forEach { linha ->
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            linha.forEach { (k, letras) ->
                                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(c.botao)
                                    .toque { if (numero.length < 20) numero += k },
                                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                    Text(k, style = TextStyle(color = c.texto, fontSize = 28.sp))
                                    Text(letras, style = TextStyle(color = c.apagado, fontSize = 11.sp, letterSpacing = 1.5.sp))
                                }
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(68.dp).clip(CircleShape).background(c.ok).toque { if (numero.isNotEmpty()) Sistema.ligar(ctx, numero) },
                        contentAlignment = Alignment.Center) {
                        Icon(Icones.telefone, "Ligar", Modifier.size(30.dp), tint = Color.White)
                    }
                    Box(Modifier.size(56.dp).clip(CircleShape).background(c.botao).toque { numero = numero.dropLast(1) },
                        contentAlignment = Alignment.Center) {
                        Icon(Icones.apagar, "Apagar", Modifier.size(26.dp), tint = c.texto)
                    }
                }
            }
        }
        Cartao(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(22.dp)) {
                Text("TELEFONE PELO BLUETOOTH DA CENTRAL", style = estiloRotulo())
                Spacer(Modifier.height(16.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Atalho("Contatos", Icones.contatos, Modifier.weight(1f)) { Sistema.abrirTelaBt(ctx, "com.syu.bt.act.ActBtContact") }
                    Atalho("Recentes", Icones.relogio, Modifier.weight(1f)) { Sistema.abrirTelaBt(ctx, "com.syu.bt") }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Atalho("Favoritos", Icones.estrela, Modifier.weight(1f)) { Sistema.abrirTelaBt(ctx, "com.syu.bt.favrorite") }
                    Atalho("Parear celular", Icones.bluetooth, Modifier.weight(1f)) { Sistema.abrirTelaBt(ctx, "com.syu.bt.act.ActBtPairDevices") }
                }
                Spacer(Modifier.height(14.dp))
                Text("A agenda e as chamadas ficam no app Bluetooth da central; o teclado ao lado liga por ele.",
                    style = TextStyle(color = c.apagado, fontSize = 15.sp))
            }
        }
    }
}

@Composable
private fun Atalho(nome: String, icone: ImageVector, modifier: Modifier, acao: () -> Unit) {
    val c = LocalCores.current
    Column(modifier.fillMaxHeight().clip(RoundedCornerShape(16.dp)).background(c.botao).toque(acao),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icone, null, Modifier.size(40.dp), tint = c.destaque)
        Spacer(Modifier.height(10.dp))
        Text(nome, style = TextStyle(color = c.texto, fontSize = 19.sp, fontWeight = FontWeight.SemiBold))
    }
}
