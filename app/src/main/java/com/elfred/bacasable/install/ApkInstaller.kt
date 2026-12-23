package com.elfred.bacasable.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream

/**
 * Installation d'un APK via l'API PackageInstaller (F4, et mises à jour).
 * Note : pour installer strictement DANS le profil isolé et jamais dans le profil
 * personnel, ce code doit s'exécuter dans la copie de l'application présente dans
 * le profil professionnel (modèle Shelter/Island, affiné en phase 1).
 */
object ApkInstaller {
    fun install(context: Context, uri: Uri): Boolean {
        return try {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = installer.createSession(params)
            val session = installer.openSession(sessionId)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                val input = FileInputStream(pfd.fileDescriptor)
                session.openWrite("bacasable-install", 0, -1L).use { out ->
                    input.copyTo(out)
                    session.fsync(out)
                }
            }
            val intent = Intent(context, InstallReceiver::class.java).apply {
                action = "com.elfred.bacasable.ACTION_INSTALL_RESULT"
            }
            val pi = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            session.commit(pi.intentSender)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Variante pour un fichier téléchargé : expose un content URI via FileProvider. */
    fun install(context: Context, file: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            install(context, uri)
        } catch (_: Exception) {
            false
        }
    }
}
