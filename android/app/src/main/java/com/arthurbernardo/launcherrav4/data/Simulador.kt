package com.arthurbernardo.launcherrav4.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.sin

/** O que dá para mexer no simulador pela tela Ajustes (no protótipo eram as teclas). */
data class ControlesSimulador(
    val cambio: Char = 'P',
    val lock4: Boolean = false,
    val estrada: Boolean = false,
    val portaAberta: Boolean = false,
    val capo: Boolean = false,
    val farol: Boolean = false,
    val reserva: Boolean = false,
    val motorQuente: Boolean = false,
    val ac: Boolean = true,
    val ign: Boolean = true,
)

/**
 * Gera mensagens no mesmo formato do leitor CAN, 10 por segundo.
 * O launcher lê essas linhas pelo mesmo caminho que vai ler as do leitor real.
 */
class Simulador : FonteDados {
    override val tipo = Conexao.SIMULADOR
    override val situacao = situacaoFixa("Gerando dados de teste")

    private val _controles = MutableStateFlow(ControlesSimulador())
    val controles: StateFlow<ControlesSimulador> = _controles
    private var lockDesde = 0L

    fun alterar(f: (ControlesSimulador) -> ControlesSimulador) = _controles.update { antigo ->
        f(antigo).also { novo -> if (novo.lock4 && !antigo.lock4) lockDesde = System.currentTimeMillis() }
    }

    override fun linhas(): Flow<String> = flow {
        emit(JSONObject().put("t", "ola").put("versao", 1).put("firmware", "simulador").toString())
        emit(JSONObject().put("t", "falhas").put("codigos", JSONArray()).toString())
        var t = 0.0
        var vel = 0.0
        while (true) {
            t += 0.1
            val c = _controles.value
            val alvo = when (c.cambio) {
                'D', 'S' -> when {
                    c.estrada -> 100 + 8 * sin(t / 3)
                    c.lock4 -> max(0.0, 18 + 8 * sin(t / 2))
                    else -> max(0.0, 48 + 18 * sin(t / 3) + 4 * sin(t * 1.7))
                }
                'R' -> 5.0
                else -> 0.0
            }
            if (!c.ign) {
                // Carro desligado: o leitor real só manda isto, uma vez por segundo.
                vel = 0.0
                emit("""{"t":"estado","ign":false}""")
                delay(1000); continue
            }
            vel += (alvo - vel) * 0.25
            if (vel < 0.3) vel = 0.0

            // O 4WD LOCK do RAV4 solta sozinho acima de 40 km/h (carência de 5 s para o teste).
            if (c.lock4 && vel > 40 && System.currentTimeMillis() - lockDesde > 5000) {
                alterar { it.copy(lock4 = false) }
            }

            val marcha = when {
                vel < 18 -> 1; vel < 34 -> 2; vel < 52 -> 3; vel < 72 -> 4; vel < 95 -> 5; else -> 6
            }
            val parado = c.cambio == 'P' || c.cambio == 'N'
            val o = JSONObject()
                .put("t", "estado")
                .put("ign", true)
                .put("vel", Math.round(vel * 10) / 10.0)
                .put("rpm", if (parado) 750 else (1400 + vel * 28 + 150 * sin(t * 2.3)).toInt())
                .put("cambio", c.cambio.toString())
                .put("lock4", _controles.value.lock4)
                .put("farol", if (c.farol) "baixo" else "off")
                .put("portas", JSONObject().put("mot", c.portaAberta).put("pas", false)
                    .put("te", false).put("td", false).put("mala", false))
                .put("capo", c.capo)
                .put("freio", false)
                .put("freio_mao", c.cambio == 'P')
                .put("comb", if (c.reserva) 9 else 62)
                .put("temp_motor", Math.round(((if (c.motorQuente) 112.0 else 89.0) + 1.5 * sin(t / 7)) * 10) / 10.0)
                .put("temp_ext", 27)
                .put("bateria", 14.1)
                .put("ac", c.ac)
            if (c.cambio == 'D' || c.cambio == 'S') o.put("marcha", marcha)
            emit(o.toString())
            delay(100)
        }
    }
}
