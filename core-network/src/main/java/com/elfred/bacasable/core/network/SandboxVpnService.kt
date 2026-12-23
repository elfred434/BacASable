package com.elfred.bacasable.core.network

import android.net.VpnService
import android.content.Intent

/**
 * VPN local limité au profil professionnel (Objectif 2 : restreindre le réseau, F6).
 * Coupé par défaut ; activé application par application en phase 2.
 * Stub phase 0 : le service est déclaré mais ne tunnelise rien pour l'instant.
 */
class SandboxVpnService : VpnService() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
}
