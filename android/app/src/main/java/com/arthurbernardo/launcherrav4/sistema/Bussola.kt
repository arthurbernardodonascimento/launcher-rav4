package com.arthurbernardo.launcherrav4.sistema

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Direção do carro pelo GPS da central (ela não tem bússola magnética).
 * O GPS só dá direção com o carro andando; parado, fica a última direção conhecida.
 */
class Bussola(contexto: Context) {
    private val ctx = contexto.applicationContext
    private val gps = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val _direcao = MutableStateFlow<Float?>(null)
    val direcao: StateFlow<Float?> = _direcao
    private var ligada = false

    private val ouvinte = object : LocationListener {
        override fun onLocationChanged(l: Location) {
            // Abaixo de ~3 km/h a direção do GPS é ruído.
            if (l.hasBearing() && l.hasSpeed() && l.speed > 0.8f) _direcao.value = l.bearing
        }
        @Deprecated("Android 8 ainda chama")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {}
    }

    fun temPermissao() = ctx.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun ligar() {
        if (ligada || !temPermissao()) return
        try {
            gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, ouvinte, Looper.getMainLooper())
            gps.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { if (it.hasBearing()) _direcao.value = it.bearing }
            ligada = true
        } catch (_: Exception) {}
    }

    fun desligar() {
        if (!ligada) return
        gps.removeUpdates(ouvinte)
        ligada = false
    }
}
