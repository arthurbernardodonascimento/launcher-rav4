package com.arthurbernardo.launcherrav4.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Qualquer coisa que entregue linhas no formato de docs/dados-do-carro.md (simulador, USB, Wi-Fi). */
interface FonteDados {
    val tipo: Conexao
    /** O que a fonte está fazendo agora, em português, para a tela Ajustes ("Procurando a placa…"). */
    val situacao: StateFlow<String>
    /** Fica rodando até ser cancelado; reconecta sozinho quando a ligação cai. */
    fun linhas(): Flow<String>
}

/** Escolha salva em Ajustes. */
enum class TipoFonte(val nome: String) { USB("USB"), WIFI("Wi-Fi"), SIMULADOR("Simulador") }

/** Junta pedaços de bytes em linhas separadas por \n (o leitor manda uma mensagem JSON por linha). */
class JuntaLinhas(private val limite: Int = 4096) {
    private val buf = java.io.ByteArrayOutputStream()

    fun adicionar(bytes: ByteArray, n: Int): List<String> {
        val linhas = mutableListOf<String>()
        for (i in 0 until n) {
            val b = bytes[i]
            if (b == '\n'.code.toByte()) {
                val s = buf.toString(Charsets.UTF_8.name()).trimEnd('\r')
                buf.reset()
                if (s.isNotBlank()) linhas += s
            } else if (buf.size() < limite) {
                buf.write(b.toInt())
            } else {
                buf.reset() // lixo sem \n (ex.: baud errado): descarta
            }
        }
        return linhas
    }

    fun limpar() = buf.reset()
}

internal fun situacaoFixa(texto: String): StateFlow<String> = MutableStateFlow(texto)
