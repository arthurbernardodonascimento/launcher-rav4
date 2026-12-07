package com.arthurbernardo.launcherrav4.data

import kotlinx.coroutines.flow.Flow

/** Qualquer coisa que entregue linhas no formato de docs/dados-do-carro.md (simulador, USB, Wi-Fi). */
interface FonteDados {
    val tipo: Conexao
    fun linhas(): Flow<String>
}
