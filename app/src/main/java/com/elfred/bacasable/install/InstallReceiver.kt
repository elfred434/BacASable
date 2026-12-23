package com.elfred.bacasable.install

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import kotlinx.coroutines.flow.MutableStateFlow

/** Dernier résultat d'installation, exposé à l'UI. */
object InstallStatus {
    val lastResult = MutableStateFlow<String?>(null)
}

/** Reçoit le résultat de la session PackageInstaller (F4). */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val pkg = intent.getStringExtra(PackageInstaller.EXTRA_PACKAGE_NAME)
        val msg = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION ->
                "Action utilisateur requise pour installer ($pkg)"
            PackageInstaller.STATUS_SUCCESS -> "Installé : $pkg"
            else ->
                "Échec installation ($status) : ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}"
        }
        InstallStatus.lastResult.value = msg
    }
}
