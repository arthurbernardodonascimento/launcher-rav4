package com.arthurbernardo.launcherrav4.data

import org.json.JSONArray
import org.json.JSONObject

/** Mensagem já interpretada de uma linha JSON do leitor CAN. */
sealed interface Mensagem {
    data class Ola(val info: InfoLeitor) : Mensagem
    /** Só os campos presentes na linha; os outros ficam como estavam. */
    data class Estado(val aplicar: (EstadoCarro) -> EstadoCarro) : Mensagem
    data class Falhas(val codigos: List<String>) : Mensagem
}

/**
 * Lê uma linha do formato de docs/dados-do-carro.md (versão 1).
 * Linhas inválidas ou de tipo desconhecido retornam null; campos desconhecidos são ignorados.
 */
object Protocolo {
    fun ler(linha: String): Mensagem? {
        val o = try { JSONObject(linha.trim()) } catch (e: Exception) { return null }
        return when (o.optString("t")) {
            "ola" -> Mensagem.Ola(InfoLeitor(o.intOu("versao"), o.textoOu("firmware")))
            "estado" -> Mensagem.Estado { atual -> mesclar(atual, o) }
            "falhas" -> Mensagem.Falhas(o.optJSONArray("codigos").textos())
            else -> null
        }
    }

    private fun mesclar(a: EstadoCarro, o: JSONObject) = a.copy(
        ign = o.boolOu("ign") ?: a.ign,
        vel = o.numOu("vel") ?: a.vel,
        rpm = o.intOu("rpm") ?: a.rpm,
        cambio = o.textoOu("cambio")?.firstOrNull()?.uppercaseChar()?.takeIf { it in "PRNDS" } ?: a.cambio,
        marcha = if (o.has("marcha")) o.intOu("marcha") else a.marcha,
        lock4 = o.boolOu("lock4") ?: a.lock4,
        farol = o.textoOu("farol") ?: a.farol,
        portas = o.optJSONObject("portas")?.let {
            Portas(
                mot = it.optBoolean("mot"), pas = it.optBoolean("pas"),
                te = it.optBoolean("te"), td = it.optBoolean("td"), mala = it.optBoolean("mala"),
            )
        } ?: a.portas,
        // Aceita "capo" solto (formato v1) e também dentro de "portas", por garantia.
        capo = o.boolOu("capo") ?: o.optJSONObject("portas")?.let { p -> if (p.opt("capo") is Boolean) p.getBoolean("capo") else null } ?: a.capo,
        freio = o.boolOu("freio") ?: a.freio,
        freioMao = o.boolOu("freio_mao") ?: a.freioMao,
        comb = o.numOu("comb") ?: a.comb,
        tempMotor = o.numOu("temp_motor") ?: a.tempMotor,
        tempExt = o.numOu("temp_ext") ?: a.tempExt,
        bateria = o.numOu("bateria") ?: a.bateria,
        ac = o.boolOu("ac") ?: a.ac,
    )

    private fun JSONObject.boolOu(k: String): Boolean? = if (has(k) && opt(k) is Boolean) getBoolean(k) else null
    private fun JSONObject.numOu(k: String): Float? = (opt(k) as? Number)?.toFloat()
    private fun JSONObject.intOu(k: String): Int? = (opt(k) as? Number)?.toInt()
    private fun JSONObject.textoOu(k: String): String? = (opt(k) as? String)
    private fun JSONArray?.textos(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).ifBlank { null } }
}
