package com.elfred.bacasable.profile

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Récepteur de politique de l'appareil. Nécessaire pour devenir "profile owner"
 * du profil professionnel et exécuter les actions F7 (gel) et F8 (destruction).
 * Aucune donnée personnelle n'est lue ici.
 */
class BacASableDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Toast.makeText(context, "BacASable : profil géré activé", Toast.LENGTH_SHORT).show()
    }
}
