package com.elfred.bacasable.core.analysis

import android.content.Context

/**
 * Rapport d'analyse APK (F10, Objectif 3 : observer).
 * Format lisible, honnête : tout signal est présenté comme "aucun signal détecté"
 * en l'absence d'analyse, jamais comme "sûr".
 */
class AnalysisReportBuilder(private val context: Context) {

    private val pkgManager = context.packageManager

    /** Construit le rapport complet pour un paquet installé (F3 + F10). */
    fun buildForPackage(packageName: String): String {
        val entries = ApkAnalyzer.requestedPermissions(context, packageName)
        if (entries.isEmpty()) {
            return buildString {
                appendLine("=== Rapport d'analyse : $packageName ===")
                appendLine("Aucun signal détecté.")
                appendLine("Pas de permission requise trouvée sur le paquet.")
            }
        }
        val sens = entries.filter { it.sensitive }
        val others = entries.filter { !it.sensitive }
        return buildString {
            appendLine("=== Rapport d'analyse : $packageName ===")
            appendLine("Permissions requises : ${entries.size}")
            appendLine()
            appendLine("Permissions sensibles (${sens.size}) :")
            if (sens.isEmpty()) appendLine("  aucun signal détecté")
            sens.forEach { appendLine("  • ${it.name}") }
            appendLine()
            appendLine("Autres permissions (${others.size}) :")
            others.forEach { appendLine("  • ${it.name}") }
        }
    }
}
