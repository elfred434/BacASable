package com.elfred.bacasable.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elfred.bacasable.core.analysis.ApkAnalyzer
import com.elfred.bacasable.core.analysis.AnalysisReportBuilder
import com.elfred.bacasable.core.analysis.ApkAnalyzer.PermissionEntry
import com.elfred.bacasable.core.network.SandboxVpnService
import com.elfred.bacasable.core.network.UpdateChecker
import com.elfred.bacasable.core.profile.ProfileManager
import com.elfred.bacasable.install.ApkInstaller
import com.elfred.bacasable.install.InstallStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class MainUiState(
    val workProfileSupported: Boolean = false,
    val isProfileOwner: Boolean = false,
    val apkName: String? = null,
    val sha256: String? = null,
    val pkgUnderControl: String? = null,
    val requestedPermissions: List<PermissionEntry> = emptyList(),
    val status: String = "",
    val confirmDestroy: Boolean = false,
    val updateAvailable: UpdateChecker.UpdateInfo? = null,
)

/**
 * Orchestration des phases 0 et 1 (F1, F2, F4, F5, F6, F7, F8).
 * Tient l'état de l'UI et délègue la logique aux modules core-*.
 */
@HiltViewModel
class MainViewModel @Inject constructor(
    application: Application,
) : AndroidViewModel(application) {

    private val profileManager = ProfileManager(application)
    private val reportBuilder = AnalysisReportBuilder(application)
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    val installStatus: StateFlow<String?> = InstallStatus.lastResult
    private val _report = MutableStateFlow<String?>(null)
    val report: StateFlow<String?> = _report.asStateFlow()

    private var pendingUri: Uri? = null

    init { refresh() }

    fun refresh() {
        _uiState.update {
            it.copy(
                workProfileSupported = profileManager.isWorkProfileSupported(),
                isProfileOwner = profileManager.isProfileOwner(),
            )
        }
    }

    fun buildProvisioningIntent(): Intent = profileManager.buildProvisioningIntent()

    /** F2 : import APK + calcul du SHA-256. */
    fun onApkSelected(uri: Uri) {
        pendingUri = uri
        val name = uri.lastPathSegment ?: "apk"
        _uiState.update { it.copy(apkName = name, sha256 = null, status = "Calcul du SHA-256…") }
        viewModelScope.launch(Dispatchers.IO) {
            val hash = try {
                val file = File(getApplication<Application>().cacheDir, "selected.apk")
                getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { out -> input.copyTo(out) }
                }
                ApkAnalyzer.sha256(file)
            } catch (_: Exception) {
                null
            }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        sha256 = hash,
                        status = if (hash != null) "SHA-256 calculé." else "Échec de lecture de l'APK."
                    )
                }
            }
        }
    }

    /** F4 : installation de l'APK sélectionné (dans le profil courant). */
    fun installSelectedApk() {
        val uri = pendingUri ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ok = ApkInstaller.install(getApplication(), uri)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(status = if (ok) "Installation lancée…" else "Échec du lancement de l'installation.")
                }
            }
        }
    }

    /** F5 : refuser par défaut les permissions sensibles dans le profil isolé. */
    fun setPermissionsAutoDeny() {
        val ok = profileManager.setPermissionsAutoDeny()
        _uiState.update {
            it.copy(status = if (ok) "Permissions refusées par défaut (F5)." else "Échec F5 (profil owner requis).")
        }
    }

    /** F6 : couper le réseau par défaut (VPN always-on imposé au profil). */
    fun enforceNetworkOff() {
        val okVpn = profileManager.enforceAlwaysOnVpn()
        try {
            getApplication<Application>().startService(
                Intent(getApplication<Application>(), SandboxVpnService::class.java)
            )
        } catch (_: Exception) { /* démarré par le système en always-on */ }
        _uiState.update {
            it.copy(status = if (okVpn) "VPN always-on imposé : réseau coupé par défaut (F6)." else "Échec F6 (profil owner requis).")
        }
    }

    /** Liste les permissions demandées par un paquet installé (appui F3/F5). */
    fun loadPermissions(packageName: String) {
        val perms = ApkAnalyzer.requestedPermissions(getApplication(), packageName)
        _uiState.update { it.copy(pkgUnderControl = packageName, requestedPermissions = perms) }
    }

    /** F7 : geler / dégeler un paquet dans le profil isolé. */
    fun freeze(packageName: String) {
        val ok = profileManager.freezePackage(packageName)
        _uiState.update {
            it.copy(status = if (ok) "Application gelée : $packageName" else "Échec du gel (profil owner requis).")
        }
    }

    fun unfreeze(packageName: String) {
        val ok = profileManager.unfreezePackage(packageName)
        _uiState.update { it.copy(status = if (ok) "Application dégelée : $packageName" else "Échec du dégel.") }
    }

    /** F8 : destruction du profil (bouton d'urgence, confirmée par l'UI). */
    fun requestDestroy() = _uiState.update { it.copy(confirmDestroy = true) }
    fun cancelDestroy() = _uiState.update { it.copy(confirmDestroy = false) }
    fun destroyProfile() {
        profileManager.destroyProfile()
        _uiState.update { it.copy(confirmDestroy = false, status = "Demande de destruction du profil envoyée.") }
    }

    /** F10 : génère le rapport d'analyse lisible pour un paquet installé. */
    fun generateReport(packageName: String) {
        val text = reportBuilder.buildForPackage(packageName)
        _report.value = text
        _uiState.update { it.copy(status = "Rapport généré pour $packageName (F10).") }
    }

    /**
     * Vérifie la dernière release GitHub. En cas de nouvelle version disponible,
     * on affiche la version disponible et on prépare le téléchargement.
     */
    fun checkForUpdate() {
        viewModelScope.launch(Dispatchers.IO) {
            val info = try {
                UpdateChecker.checkLatest()
            } catch (_: Exception) {
                null
            }
            val currentCode = currentVersionCode()
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        updateAvailable = if (info != null && info.versionCode > currentCode) info else null,
                        status = when {
                            info == null -> "Aucune release trouvée ou réseau inaccessible (aucun signal détecté)."
                            info.versionCode <= currentCode -> "BacASable est déjà à la dernière version (${info.versionName})."
                            else -> "Mise à jour disponible : ${info.versionName}."
                        },
                    )
                }
            }
        }
    }

    /** Télécharge puis installe la mise à jour disponible. */
    fun installUpdate() {
        val info = _uiState.value.updateAvailable ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val file = File(app.cacheDir, "update-${info.versionName}.apk")
            val ok = UpdateChecker.downloadToFile(info.apkUrl, file)
            if (ok) {
                ApkInstaller.install(app, file)
            }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        status = if (ok) "Téléchargement terminé, installation lancée : ${info.versionName}." else "Échec du téléchargement (aucun signal détecté)."
                    )
                }
            }
        }
    }

    private fun currentVersionCode(): Int = try {
        val pm = getApplication<Application>().packageManager
        pm.getPackageInfo(getApplication<Application>().packageName, 0).let {
            if (android.os.Build.VERSION.SDK_INT >= 28) it.longVersionCode.toInt() else it.versionCode
        }
    } catch (_: Exception) {
        0
    }
}
