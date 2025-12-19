package com.cmedia.backapp.server

import java.net.Inet4Address
import java.net.NetworkInterface

object NetUtil {
    fun getLocalIpv4Address(): String? {
        return try {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
            ifaces.toList()
                .asSequence()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList().asSequence() }
                .filterIsInstance<Inet4Address>()
                .mapNotNull { it.hostAddress }
                .firstOrNull { ip ->
                    // Prefer private LAN ranges
                    ip?.startsWith("192.168.") == true || ip?.startsWith("10.") == true || ip?.startsWith("172.") == true
                }
                ?: ifaces.toList()
                    .asSequence()
                    .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList().asSequence() }
                .filterIsInstance<Inet4Address>()
                .mapNotNull { it.hostAddress }
                .firstOrNull()
        } catch (_: Throwable) {
            null
        }
    }
}



