package com.arthurbernardo.launcherrav4.data

/**
 * Dados do carro como descritos em docs/dados-do-carro.md.
 * Campo nulo = valor desconhecido: a tela mostra "—" ou esconde o item, nunca inventa.
 */
data class EstadoCarro(
    val ign: Boolean? = null,
    val vel: Float? = null,          // km/h
    val rpm: Int? = null,
    val cambio: Char? = null,        // P R N D S
    val marcha: Int? = null,         // 1..6, só em D ou S
    val lock4: Boolean? = null,
    val farol: String? = null,       // off, lanterna, baixo, alto
    val portas: Portas? = null,
    val capo: Boolean? = null,       // capô aberto (quadro 639, fora de "portas")
    val freio: Boolean? = null,
    val freioMao: Boolean? = null,
    val comb: Float? = null,         // % do tanque
    val tempMotor: Float? = null,    // °C
    val tempExt: Float? = null,      // °C
    val bateria: Float? = null,      // V
    val ac: Boolean? = null,
)

data class Portas(
    val mot: Boolean = false,
    val pas: Boolean = false,
    val te: Boolean = false,
    val td: Boolean = false,
    val mala: Boolean = false,
) {
    val abertas: Int get() = listOf(mot, pas, te, td, mala).count { it }
}

/** De onde vêm os dados, para mostrar na barra de status. */
enum class Conexao { SEM_DADOS, SIMULADOR, USB, WIFI }

data class InfoLeitor(val versao: Int? = null, val firmware: String? = null)
