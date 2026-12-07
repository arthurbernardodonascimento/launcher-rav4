package com.arthurbernardo.launcherrav4.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbManager
import android.os.Build
import com.hoho.android.usbserial.driver.UsbSerialPort
import com.hoho.android.usbserial.driver.UsbSerialProber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.IOException

/**
 * Leitor CAN ligado na USB da central (NodeMCU com CH340 ou CP2102), 115200 baud 8N1.
 * DTR e RTS não são mexidos: na NodeMCU eles reiniciam a placa.
 * Se o cabo sair ou a placa travar, procura de novo a cada 1,5 s.
 */
class FonteUsb(contexto: Context) : FonteDados {
    private val ctx = contexto.applicationContext
    private val usb = ctx.getSystemService(Context.USB_SERVICE) as UsbManager

    override val tipo = Conexao.USB
    private val _situacao = MutableStateFlow("Procurando a placa USB…")
    override val situacao: StateFlow<String> = _situacao

    override fun linhas(): Flow<String> = flow {
        val buf = ByteArray(1024)
        val juntar = JuntaLinhas()
        var pediuPermissao = false
        while (true) {
            currentCoroutineContext().ensureActive()
            val driver = UsbSerialProber.getDefaultProber().findAllDrivers(usb).firstOrNull()
            if (driver == null) {
                _situacao.value = "Placa USB não encontrada"
                pediuPermissao = false
                delay(1500); continue
            }
            val aparelho = driver.device
            if (!usb.hasPermission(aparelho)) {
                _situacao.value = "Aguardando permissão para usar a placa USB"
                if (!pediuPermissao) { pedirPermissao(aparelho); pediuPermissao = true }
                delay(1500); continue
            }
            val conexao = usb.openDevice(aparelho)
            if (conexao == null) {
                _situacao.value = "Não foi possível abrir a placa USB"
                delay(1500); continue
            }
            val porta = driver.ports.first()
            try {
                porta.open(conexao)
                porta.setParameters(115200, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE)
                _situacao.value = "Conectado: ${nomeChip(aparelho.vendorId)}"
                juntar.limpar() // a primeira linha pode vir pela metade (partida do ESP8266)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val n = porta.read(buf, 200)
                    if (n > 0) juntar.adicionar(buf, n).forEach { emit(it) }
                }
            } catch (e: IOException) {
                _situacao.value = "Placa USB desconectada"
            } finally {
                try { porta.close() } catch (_: IOException) {}
            }
            delay(1500)
        }
    }.flowOn(Dispatchers.IO)

    private fun pedirPermissao(aparelho: android.hardware.usb.UsbDevice) {
        val flags = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val pi = PendingIntent.getBroadcast(ctx, 0, Intent(ACAO_PERMISSAO).setPackage(ctx.packageName), flags)
        usb.requestPermission(aparelho, pi)
    }

    private fun nomeChip(vid: Int) = when (vid) {
        0x1A86 -> "NodeMCU (CH340)"
        0x10C4 -> "NodeMCU (CP2102)"
        else -> "placa USB %04X".format(vid)
    }

    companion object { const val ACAO_PERMISSAO = "com.arthurbernardo.launcherrav4.PERMISSAO_USB" }
}
