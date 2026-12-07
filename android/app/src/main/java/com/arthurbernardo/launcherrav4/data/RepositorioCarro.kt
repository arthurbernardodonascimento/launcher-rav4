package com.arthurbernardo.launcherrav4.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/**
 * Junta as mensagens da fonte num estado único.
 * Sem mensagem por 3 s = conexão perdida: tudo volta a "desconhecido".
 */
class RepositorioCarro(private val escopo: CoroutineScope) {
    private val _estado = MutableStateFlow(EstadoCarro())
    val estado: StateFlow<EstadoCarro> = _estado
    private val _conexao = MutableStateFlow(Conexao.SEM_DADOS)
    val conexao: StateFlow<Conexao> = _conexao
    private val _falhas = MutableStateFlow<List<String>>(emptyList())
    val falhas: StateFlow<List<String>> = _falhas
    private val _info = MutableStateFlow(InfoLeitor())
    val info: StateFlow<InfoLeitor> = _info

    private var ultima = 0L
    private var leitura: Job? = null
    private var vigia: Job? = null

    private val _fonte = MutableStateFlow<FonteDados?>(null)
    val fonte: StateFlow<FonteDados?> = _fonte

    fun conectar(fonte: FonteDados) {
        leitura?.cancel()
        vigia?.cancel()
        _fonte.value = fonte
        _conexao.value = Conexao.SEM_DADOS
        _estado.value = EstadoCarro()
        _falhas.value = emptyList()
        _info.value = InfoLeitor()
        leitura = escopo.launch {
            fonte.linhas().flowOn(Dispatchers.Default).collect { linha ->
                val m = Protocolo.ler(linha) ?: return@collect
                ultima = System.currentTimeMillis()
                _conexao.value = fonte.tipo
                when (m) {
                    is Mensagem.Ola -> _info.value = m.info
                    is Mensagem.Estado -> {
                        val novo = m.aplicar(_estado.value)
                        // Carro desligado: o leitor só manda ign:false; o resto deixa de valer.
                        _estado.value = if (novo.ign == false) EstadoCarro(ign = false) else novo
                    }
                    is Mensagem.Falhas -> _falhas.value = m.codigos
                }
            }
        }
        vigia = escopo.launch {
            while (true) {
                delay(500)
                if (_conexao.value != Conexao.SEM_DADOS && System.currentTimeMillis() - ultima > 3000) {
                    _conexao.value = Conexao.SEM_DADOS
                    _estado.value = EstadoCarro()
                }
            }
        }
    }
}
