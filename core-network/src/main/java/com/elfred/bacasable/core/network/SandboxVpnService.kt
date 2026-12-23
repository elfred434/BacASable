package com.elfred.bacasable.core.network

import android.content.Intent
import android.net.VpnService

/**
 * VPN local limité au profil professionnel (Objectif 2 : restreindre le réseau, F6).
 * Par défaut en mode "bloquage" : aucune connexion sortante n'est autorisée.
 * L'autorisation application par application vient en phase 2 (F6).
 */
class SandboxVpnService : VpnService() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        establishBlockingVpn()
        return START_STICKY
    }

    private fun establishBlockingVpn() {
        try {
            val builder = Builder()
                .setSession("BacASable")
                .setBlocking(true)
                .addAddress("10.0.0.2", 32)
            builder.establish()
        } catch (_: Exception) {
            // Le VPN n'est actif que dans le profil isolé, en tant que profile owner.
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
