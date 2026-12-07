package com.arthurbernardo.launcherrav4.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arthurbernardo.launcherrav4.BuildConfig
import com.arthurbernardo.launcherrav4.data.ControlesSimulador
import com.arthurbernardo.launcherrav4.data.InfoLeitor
import com.arthurbernardo.launcherrav4.data.TipoFonte
import com.arthurbernardo.launcherrav4.sistema.AppsCentral
import com.arthurbernardo.launcherrav4.sistema.Sistema

@Composable
fun TelaAjustes(
    tema: Tema, mudarTema: (Tema) -> Unit,
    modoFoco: Boolean, mudarModoFoco: (Boolean) -> Unit,
    tipoFonte: TipoFonte, mudarFonte: (TipoFonte) -> Unit, situacao: String,
    sim: ControlesSimulador, mudarSim: ((ControlesSimulador) -> ControlesSimulador) -> Unit,
    info: InfoLeitor, falhas: List<String>,
    musicaPermitida: Boolean, permitirMusica: () -> Unit,
    brilhoNoite: Int, mudarBrilhoNoite: (Int) -> Unit,
    bussola: Boolean, mudarBussola: (Boolean) -> Unit,
    abrirSom: () -> Unit,
) {
    val ctx = LocalContext.current
    // Relê ao abrir a tela: pode ter mudado nos ajustes do Android.
    val padrao = androidx.compose.runtime.remember { Sistema.eTelaInicialPadrao(ctx) }
    Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 16.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Cartao(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("DADOS DO CARRO", style = estiloRotulo())
                Linha("Fonte") {
                    TipoFonte.entries.forEach { Pilula(it.nome, it == tipoFonte) { mudarFonte(it) } }
                }
                Linha("Situação") { Valor(situacao) }
                Spacer(Modifier.height(6.dp))
                Text("TELA", style = estiloRotulo())
                Linha("Tema") {
                    listOf(Tema.AUTO, Tema.CLARO, Tema.ESCURO).forEach { Pilula(it.nome, it == tema) { mudarTema(it) } }
                }
                Linha("Cores especiais") {
                    listOf(Tema.RUBI, Tema.SAFIRA, Tema.CLASSICO).forEach { Pilula(it.nome, it == tema) { mudarTema(it) } }
                }
                Linha("Brilho com faróis acesos") {
                    listOf(30, 50, 70, 100).forEach { v -> Pilula("$v%", v == brilhoNoite) { mudarBrilhoNoite(v) } }
                }
                Linha("Bússola no 4WD LOCK (abaixo de 40 km/h)") { Chave(bussola) { mudarBussola(!bussola) } }
                Linha("Modo foco acima de 80 km/h") { Chave(modoFoco) { mudarModoFoco(!modoFoco) } }
                Spacer(Modifier.height(6.dp))
                Text("SISTEMA", style = estiloRotulo())
                Linha("Som e equalizador") { Pilula("Abrir", false, abrirSom) }
                Linha("Tela inicial padrão") {
                    Valor(if (padrao) "Launcher RAV4" else "outro launcher")
                    if (!padrao) Pilula("Escolher", false) { Sistema.ajustesTelaInicial(ctx) }
                }
                Linha("Música tocando na tela inicial") {
                    if (musicaPermitida) Valor("permitido") else Pilula("Permitir", false, permitirMusica)
                }
                Linha("Ajustes da central") { Pilula("Abrir", false) { Sistema.abrir(ctx, AppsCentral.ajustesSistema, "Ajustes") } }
                Spacer(Modifier.height(6.dp))
                Text("SOBRE", style = estiloRotulo())
                Linha("Launcher") { Valor("versão ${BuildConfig.VERSION_NAME}") }
                Linha("Leitor CAN") { Valor(info.firmware?.let { "firmware $it · formato v${info.versao ?: "?"}" } ?: "não conectado") }
                Linha("Códigos de falha") { Valor(if (falhas.isEmpty()) "nenhum" else falhas.joinToString(", ")) }
            }
        }
        Cartao(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("SIMULADOR DO CARRO", style = estiloRotulo())
                Text(if (tipoFonte == TipoFonte.SIMULADOR) "Dados de teste no mesmo formato do leitor CAN."
                    else "Só vale com a fonte Simulador (em Dados do carro).",
                    style = TextStyle(color = LocalCores.current.apagado, fontSize = 15.sp))
                Linha("Ignição") { Chave(sim.ign) { mudarSim { it.copy(ign = !it.ign) } } }
                Linha("Câmbio") {
                    "PRNDS".forEach { k -> Pilula(k.toString(), sim.cambio == k) { mudarSim { it.copy(cambio = k) } } }
                }
                Linha("4WD LOCK") { Chave(sim.lock4) { mudarSim { it.copy(lock4 = !it.lock4) } } }
                Linha("Estrada (100 km/h)") { Chave(sim.estrada) { mudarSim { it.copy(estrada = !it.estrada) } } }
                Linha("Porta do motorista aberta") { Chave(sim.portaAberta) { mudarSim { it.copy(portaAberta = !it.portaAberta) } } }
                Linha("Capô aberto") { Chave(sim.capo) { mudarSim { it.copy(capo = !it.capo) } } }
                Linha("Faróis ligados") { Chave(sim.farol) { mudarSim { it.copy(farol = !it.farol) } } }
                Linha("Combustível na reserva") { Chave(sim.reserva) { mudarSim { it.copy(reserva = !it.reserva) } } }
                Linha("Motor quente") { Chave(sim.motorQuente) { mudarSim { it.copy(motorQuente = !it.motorQuente) } } }
                Linha("A/C") { Chave(sim.ac) { mudarSim { it.copy(ac = !it.ac) } } }
            }
        }
    }
}

@Composable
private fun Linha(titulo: String, direita: @Composable () -> Unit) {
    val c = LocalCores.current
    Row(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp)).background(c.painel2)
        .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, Modifier.weight(1f), style = TextStyle(color = c.texto, fontSize = 17.sp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { direita() }
    }
}

@Composable
private fun Valor(txt: String) =
    Text(txt, style = TextStyle(color = LocalCores.current.apagado, fontSize = 16.sp))

@Composable
private fun Pilula(txt: String, sel: Boolean, acao: () -> Unit) {
    val c = LocalCores.current
    Text(txt, Modifier.clip(CircleShape).background(if (sel) c.selecionado else if (c.classico) c.botao else androidx.compose.ui.graphics.SolidColor(c.painel)).toque(acao)
        .padding(horizontal = 16.dp, vertical = 8.dp),
        style = TextStyle(color = if (sel) c.textoSelecionado else c.texto, fontSize = 16.sp, fontWeight = FontWeight.SemiBold))
}

@Composable
private fun Chave(ligada: Boolean, acao: () -> Unit) {
    val c = LocalCores.current
    Row(Modifier.width(54.dp).height(30.dp).clip(CircleShape).background(if (ligada) c.destaque else c.linha)
        .toque(acao).padding(3.dp),
        horizontalArrangement = if (ligada) Arrangement.End else Arrangement.Start) {
        Spacer(Modifier.size(24.dp).clip(CircleShape).background(Color.White))
    }
}
