package com.elfred.bacasable.core.analysis

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Analyse statique de l'APK avant installation (F2 en phase 0, F3 en phase 3).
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
}
