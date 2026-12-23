package com.elfred.bacasable.core.analysis

import android.content.Context
import android.content.pm.PackageManager
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Analyse statique de l'APK (F2 en phase 0, F3 en phase 3).
 * Tourne dans un processus isolé côté appelant ; ici les fonctions sont pures.
 */
object ApkAnalyzer {

    /** F2 : empreinte SHA-256 du fichier APK (chaîne hexadécimale minuscule). */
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

    /** Permissions demandées par un paquet déjà installé (appui F3 / F5). */
    fun requestedPermissions(context: Context, packageName: String): List<String> = try {
        val pm = context.packageManager
        val info = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
        info.requestedPermissions?.toList() ?: emptyList()
    } catch (_: Exception) {
        emptyList()
    }
}
