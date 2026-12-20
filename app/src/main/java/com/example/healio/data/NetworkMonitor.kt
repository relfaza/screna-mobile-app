package com.example.healio.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** Abstraksi status konektivitas agar ViewModel dan Repository mudah diuji tanpa Android Context. */
interface NetworkMonitor {
    fun isOnline(): Boolean
}

class AndroidNetworkMonitor(private val context: Context) : NetworkMonitor {
    override fun isOnline(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
