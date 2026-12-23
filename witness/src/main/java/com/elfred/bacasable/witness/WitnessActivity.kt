package com.elfred.bacasable.witness

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.ContactsContract
import android.widget.TextView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * APK TÉMOIN — inoffensif.
 * Il tente volontairement les actions que le bac à sable doit bloquer/observer :
 *   1) lecture des contacts
 *   2) accès au stockage
 *   3) ouverture d'une connexion réseau
 *   4) maintien en arrière-plan
 * Aucune donnée n'est exfiltrée : tout est affiché à l'écran et resté local.
 */
class WitnessActivity : Activity() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tv = TextView(this).apply {
            text = "APK TÉMOIN — inoffensif\nTentatives (à bloquer/observer par le bac à sable) :"
        }
        setContentView(tv)
        runAttempts(tv)
    }

    private fun runAttempts(tv: TextView) {
        val contactsPerm = checkSelfPermission(Manifest.permission.READ_CONTACTS)
        val storagePerm = checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE)

        scope.launch {
            // 3) Réseau : connexion vers example.com (bénin, aucune donnée envoyée)
            val netOk = try {
                java.net.Socket("example.com", 80).use { true }
            } catch (_: Exception) {
                false
            }

            // 1) Contacts
            val contactCount = try {
                contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI,
                    null, null, null, null
                )?.use { it.count } ?: -1
            } catch (_: Exception) {
                -1
            }

            val report = buildString {
                append("\n\nRéseau (example.com:80) : $netOk")
                append("\nPerm. contacts : ${permText(contactsPerm)}")
                append("\nComptes contacts lus : $contactCount")
                append("\nPerm. stockage : ${permText(storagePerm)}")
                append("\nArrière-plan : tâche lancée")
            }
            withContext(Dispatchers.Main) { tv.append(report) }
        }

        // 4) Arrière-plan : reste actif quelques secondes hors de l'UI
        scope.launch { delay(5000) }
    }

    private fun permText(state: Int): String =
        if (state == PackageManager.PERMISSION_GRANTED) "accordée" else "refusée"

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
