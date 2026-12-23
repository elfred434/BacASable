package com.elfred.bacasable.core.profile

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import androidx.core.content.getSystemService

/**
 * Gestion du profil professionnel isolé (Objectif 1 : isoler).
 * Repose sur DevicePolicyManager, sans root (approche Shelter/Island).
 *
 * La création réelle d'un profil géré nécessite le flux de provisioning déclenché
 * par l'utilisateur (ACTION_PROVISION_MANAGED_PROFILE). Aucune donnée du profil
 * personnel n'est accessible depuis le profil professionnel.
 */
class ProfileManager(private val context: Context) {

    private val dpm: DevicePolicyManager? = context.getSystemService<DevicePolicyManager>()
    private val userManager: UserManager? = context.getSystemService<UserManager>()

    private val adminComponent: ComponentName
        get() = ComponentName(
            context.packageName,
            "com.elfred.bacasable.profile.BacASableDeviceAdminReceiver"
        )

    /** F1 : l'appareil peut-il héberger un profil géré ? */
    fun isWorkProfileSupported(): Boolean = dpm != null && userManager != null

    /** Vrai si BacASable est déjà "profile owner" du profil professionnel. */
    fun isProfileOwner(): Boolean = try {
        dpm?.isProfileOwnerApp(context.packageName) == true
    } catch (_: Exception) {
        false
    }

    /** F1/F4 : intent de provisioning d'un profil géré (à lancer via startActivityForResult). */
    fun buildProvisioningIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE).apply {
            putExtra(
                DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                adminComponent
            )
            putExtra(DevicePolicyManager.EXTRA_PROVISIONING_SKIP_ENCRYPTION, false)
        }

    /** F7 : geler une application installée dans le profil (plus de lancement). */
    fun freezePackage(packageName: String): Boolean = try {
        dpm?.setApplicationHidden(adminComponent, packageName, true) ?: false
    } catch (_: Exception) {
        false
    }

    /** F7 : dégeler une application précédemment gelée. */
    fun unfreezePackage(packageName: String): Boolean = try {
        dpm?.setApplicationHidden(adminComponent, packageName, false) ?: false
    } catch (_: Exception) {
        false
    }

    /** F5 : refuser par défaut toutes les permissions dans le profil isolé. */
    fun setPermissionsAutoDeny(): Boolean = try {
        dpm?.setPermissionPolicy(adminComponent, DevicePolicyManager.PERMISSION_POLICY_AUTO_DENY)
        true
    } catch (_: Exception) {
        false
    }

    /** F6 : imposer le VPN always-on pour le profil (réseau coupé par défaut). */
    fun enforceAlwaysOnVpn(): Boolean = try {
        dpm?.setAlwaysOnVpnPackage(adminComponent, context.packageName, true, true)
        true
    } catch (_: Exception) {
        false
    }

    /** F8 : bouton d'urgence — détruit le profil et toutes ses données. */
    fun destroyProfile() {
        dpm?.wipeData(0)
    }
}
