package com.arthurbernardo.launcherrav4.sistema

import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class Banda(val frequenciaHz: Int, val nivelMb: Int)

data class EstadoEq(
    val bandas: List<Banda>,
    val minMb: Int, val maxMb: Int,
    val predefinicoes: List<String>,
    val predefinicao: Int?,      // null = personalizado
    val controle: Boolean,       // false = outro app (o de som da central) está no comando
)

/**
 * Equalizador global do Android (sessão 0), o mesmo efeito que a central carrega.
 * Fica aberto enquanto o launcher vive, senão o ajuste se perderia ao sair da tela.
 * Balanço, fader, loudness e subwoofer são do módulo de áudio da FYT e não passam por aqui.
 */
class Som {
    private var eq: Equalizer? = null
    private val _estado = MutableStateFlow<EstadoEq?>(null)
    val estado: StateFlow<EstadoEq?> = _estado
    private var tentou = false

    /** Abre o equalizador. Devolve false se a central não deixar. */
    fun abrir(): Boolean {
        if (eq != null) { publicar(); return true }
        if (tentou) return false
        tentou = true
        return try {
            eq = Equalizer(0, 0).apply { enabled = true }
            publicar(try { eq?.currentPreset?.toInt()?.takeIf { it >= 0 } } catch (_: Exception) { null }); true
        } catch (_: Exception) { false }
    }

    private fun publicar(predefinicao: Int? = _estado.value?.predefinicao) {
        val e = eq ?: return
        try {
            val faixa = e.bandLevelRange
            _estado.value = EstadoEq(
                bandas = (0 until e.numberOfBands).map { b ->
                    Banda(e.getCenterFreq(b.toShort()) / 1000, e.getBandLevel(b.toShort()).toInt())
                },
                minMb = faixa[0].toInt(), maxMb = faixa[1].toInt(),
                predefinicoes = (0 until e.numberOfPresets).map { traduzir(e.getPresetName(it.toShort())) },
                predefinicao = predefinicao,
                controle = e.hasControl(),
            )
        } catch (_: Exception) {}
    }

    fun mudarBanda(i: Int, mb: Int) {
        try { eq?.setBandLevel(i.toShort(), mb.toShort()) } catch (_: Exception) {}
        publicar(null)
    }

    fun usarPredefinicao(i: Int) {
        try { eq?.usePreset(i.toShort()) } catch (_: Exception) {}
        publicar(i)
    }

    private fun traduzir(n: String) = mapOf(
        "Normal" to "Normal", "Classical" to "Clássica", "Dance" to "Dance", "Flat" to "Plano", "Folk" to "Folk",
        "Heavy Metal" to "Metal", "Hip Hop" to "Hip hop", "Jazz" to "Jazz", "Pop" to "Pop", "Rock" to "Rock",
    )[n] ?: n
}
