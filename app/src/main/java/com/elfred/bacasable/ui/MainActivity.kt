package com.elfred.bacasable.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { BacASableApp(vm) }
    }
}

@Composable
fun BacASableApp(vm: MainViewModel) {
    val ui by vm.uiState.collectAsState()
    val installMsg by vm.installStatus.collectAsState()
    val report by vm.report.collectAsState()

    val apkLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { vm.onApkSelected(it) }
    }
    val provisioningLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { vm.refresh() }

    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("BacASable", style = MaterialTheme.typography.headlineMedium)
                Text("Phase 0 — bac à sable Android (profil professionnel isolé)")
                Text(
                    "Règle d'usage : testez un vrai logiciel malveillant sur un téléphone dédié, " +
                        "sans SIM, sans compte personnel, sur réseau isolé.",
                    style = MaterialTheme.typography.bodySmall
                )

                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            "Compatibilité : " +
                                if (ui.workProfileSupported) "profil géré supporté" else "profil géré NON supporté"
                        )
                        Text("Profil isolé actif : " + if (ui.isProfileOwner) "oui" else "non")
                    }
                }

                Button(
                    onClick = { provisioningLauncher.launch(vm.buildProvisioningIntent()) },
                    enabled = ui.workProfileSupported && !ui.isProfileOwner
                ) { Text("Créer le profil isolé") }

                HorizontalDivider()
                Text("APK à tester", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { apkLauncher.launch("application/vnd.android.package-archive") }) {
                    Text("Choisir un APK")
                }
                ui.apkName?.let { Text("Fichier : $it") }
                ui.sha256?.let { Text("SHA-256 : $it", style = MaterialTheme.typography.bodySmall) }
                Button(onClick = { vm.installSelectedApk() }, enabled = ui.sha256 != null) {
                    Text("Installer dans le profil isolé (F4)")
                }

                HorizontalDivider()
                Text("Contrôle (F7)", style = MaterialTheme.typography.titleMedium)
                var pkg by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = pkg,
                    onValueChange = { pkg = it },
                    label = { Text("Nom du paquet (ex : com.elfred.bacasable.witness)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { vm.freeze(pkg) }, enabled = pkg.isNotBlank()) { Text("Geler") }
                    Button(onClick = { vm.unfreeze(pkg) }, enabled = pkg.isNotBlank()) { Text("Dégeler") }
                }

                HorizontalDivider()
                Text("Contrôle (F5, F6)", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { vm.setPermissionsAutoDeny() }) {
                    Text("Refuser les permissions par défaut (F5)")
                }
                Button(onClick = { vm.enforceNetworkOff() }) {
                    Text("Couper le réseau par défaut (F6, VPN)")
                }
                ui.pkgUnderControl?.let { pn ->
                    if (ui.requestedPermissions.isNotEmpty()) {
                        Text("Permissions demandées par $pn :", style = MaterialTheme.typography.bodySmall)
                        ui.requestedPermissions.forEach { p ->
                            Text("• ${p.name}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Button(
                    onClick = { if (pkg.isNotBlank()) vm.loadPermissions(pkg) },
                    enabled = pkg.isNotBlank()
                ) { Text("Lister les permissions du paquet") }

                HorizontalDivider()
                Text("Analyse (F3, F10)", style = MaterialTheme.typography.titleMedium)
                Button(
                    onClick = { if (pkg.isNotBlank()) vm.generateReport(pkg) },
                    enabled = pkg.isNotBlank()
                ) { Text("Générer le rapport d'analyse") }
                report?.let {
                    HorizontalDivider()
                    Text(it, style = MaterialTheme.typography.bodySmall)
                }

                HorizontalDivider()
                Text("Mises à jour", style = MaterialTheme.typography.titleMedium)
                Button(onClick = { vm.checkForUpdate() }) { Text("Vérifier les mises à jour") }
                ui.updateAvailable?.let { info ->
                    Text(
                        "Version disponible : ${info.versionName}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(onClick = { vm.installUpdate() }) {
                        Text("Télécharger et installer")
                    }
                }

                HorizontalDivider()
                installMsg?.let { Text("Installation : $it", style = MaterialTheme.typography.bodySmall) }
                if (ui.status.isNotBlank()) Text("État : ${ui.status}")

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { vm.requestDestroy() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Détruire le profil (urgence, F8)") }
            }

            if (ui.confirmDestroy) {
                AlertDialog(
                    onDismissRequest = { vm.cancelDestroy() },
                    title = { Text("Confirmer la destruction") },
                    text = {
                        Text("Cette action supprime le profil isolé et toutes ses données. Irréversible.")
                    },
                    confirmButton = { Button(onClick = { vm.destroyProfile() }) { Text("Détruire") } },
                    dismissButton = { TextButton(onClick = { vm.cancelDestroy() }) { Text("Annuler") } }
                )
            }
        }
    }
}
