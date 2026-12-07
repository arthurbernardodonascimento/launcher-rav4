package com.arthurbernardo.launcherrav4.data

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.TimeUnit

/**
 * Leitor CAN pelo Wi-Fi (para testes): a central entra na rede RAV4-CAN do ESP
 * e cada mensagem de texto do WebSocket é uma linha JSON. Reconecta a cada 2 s se cair.
 */
class FonteWifi(private val endereco: String = "ws://192.168.4.1:81/") : FonteDados {
    override val tipo = Conexao.WIFI
    private val _situacao = MutableStateFlow("Conectando a $endereco…")
    override val situacao: StateFlow<String> = _situacao

    private val cliente = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .pingInterval(5, TimeUnit.SECONDS)
        .build()

    override fun linhas(): Flow<String> = flow {
        while (true) {
            _situacao.value = "Conectando a $endereco…"
            umaConexao().collect { emit(it) }
            delay(2000)
        }
    }

    /** Termina quando o WebSocket fecha ou falha. */
    private fun umaConexao(): Flow<String> = callbackFlow {
        val ws = cliente.newWebSocket(Request.Builder().url(endereco).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _situacao.value = "Conectado a $endereco"
            }
            override fun onMessage(webSocket: WebSocket, text: String) {
                text.split('\n').map { it.trimEnd('\r') }.filter { it.isNotBlank() }.forEach { trySend(it) }
            }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _situacao.value = "Conexão Wi-Fi fechada"; close()
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _situacao.value = "Sem conexão com o leitor (a central está na rede RAV4-CAN?)"; close()
            }
        })
        awaitClose { ws.cancel() }
    }
}
