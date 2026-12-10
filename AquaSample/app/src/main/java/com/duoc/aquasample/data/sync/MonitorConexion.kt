package com.duoc.aquasample.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Avisa si hay internet, para mostrar el estado "sin conexión" en la app. */
fun interface MonitorConexion {
    fun hayConexion(): Flow<Boolean>
}

/** Implementación con ConnectivityManager (no se prueba en JVM: excluida de Kover). */
class MonitorConexionAndroid(context: Context) : MonitorConexion {
    private val conectividad = context.getSystemService(ConnectivityManager::class.java)

    override fun hayConexion(): Flow<Boolean> = callbackFlow {
        fun actual(): Boolean = conectividad.getNetworkCapabilities(conectividad.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { trySend(true) }
            override fun onLost(network: Network) { trySend(actual()) }
            override fun onUnavailable() { trySend(false) }
        }
        trySend(actual())
        val pedido = NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build()
        conectividad.registerNetworkCallback(pedido, callback)
        awaitClose { conectividad.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
