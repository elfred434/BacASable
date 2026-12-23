package com.elfred.bacasable.core.analysis

import android.content.Context
import android.content.pm.PackageManager
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Analyse statique d'un APK (F2, F3, F10).
 * Fonctions pures — tourne dans un processus isolé côté appelant.
 */
object ApkAnalyzer {

    /** F2 : empreinte SHA-256 du fichier APK (hex minuscule). */
    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { fis ->
            val buffer = ByteArray(8192)
            var read: Int
            while (fis.read(buffer).also { read = it } != -1) {
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * F3 : permissions demandées par un paquet installé.
     * Repare la valeur de permission + un booléen "sensible" pour le rapport.
     */
    data class PermissionEntry(
        val name: String,
        val sensitive: Boolean,
    )

    private val SENSITIVE_PREFIXES = listOf(
        "android.permission.CAMERA",
        "android.permission.RECORD_AUDIO",
        "android.permission.READ_CALENDAR",
        "android.permission.WRITE_CALENDAR",
        "android.permission.READ_CALL_LOG",
        "android.permission.WRITE_CALL_LOG",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.READ_SMS",
        "android.permission.SEND_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.BODY_SENSORS",
        "android.permission.BODY_SENSORS_BACKGROUND",
        "android.permission.READ_PHONE_STATE",
        "android.permission.READ_PHONE_NUMBERS",
        "android.permission.CALL_PHONE",
        "android.permission.PROCESS_OUTGOING_CALLS",
        "android.permission.GET_ACCOUNTS",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.REQUEST_DELETE_PACKAGES",
        "android.permission.QUERY_ALL_PACKAGES",
    )

    fun requestedPermissions(context: Context, packageName: String): List<PermissionEntry> = try {
        val pm = context.packageManager
        val info = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        (info.requestedPermissions?.toList() ?: emptyList()).map { p ->
            PermissionEntry(p, SENSITIVE_PREFIXES.any { p.startsWith(it) })
        }
    } catch (_: Exception) {
        emptyList()
    }
}
