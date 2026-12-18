package com.example.core.security

sealed class CommandValidationResult {
    data class AllowedReadOnly(
        val normalizedCommand: String,
        val summaryFr: String
    ) : CommandValidationResult()

    data class RequiresConfirmation(
        val normalizedCommand: String,
        val warningFr: String
    ) : CommandValidationResult()

    data class Blocked(
        val rawCommand: String,
        val reasonFr: String
    ) : CommandValidationResult()
}

object CommandSecurityValidator {

    private val shellMetacharacters = listOf(";", "&&", "||", "|", "`", "$(", ">", "<", "\n", "\r")

    private val prohibitedKeywords = listOf(
        "frp",
        "bypass",
        "google_account",
        "mdm",
        "knox_unlock",
        "anti-theft",
        "antitheft",
        "imei",
        "nvram",
        "efs_wipe",
        "rm -rf",
        "mkfs",
        "dd if=",
        "format ",
        "erase userdata",
        "erase persist",
        "erase frp",
        "flashing unlock_critical",
        "su -c",
        "magisk"
    )

    private val allowedReadOnlyPrefixes = listOf(
        "adb devices",
        "adb get-state",
        "adb get-serialno",
        "adb version",
        "adb shell getprop",
        "adb shell dumpsys battery",
        "adb shell dumpsys display",
        "adb shell pm list packages",
        "adb shell df",
        "adb shell uname",
        "fastboot devices",
        "fastboot --version",
        "fastboot getvar all",
        "fastboot getvar unlocked",
        "fastboot getvar product",
        "fastboot getvar current-slot",
        "fastboot getvar bootloader-version"
    )

    private val confirmationRequiredPrefixes = listOf(
        "adb reboot",
        "adb reboot recovery",
        "adb reboot bootloader",
        "adb reboot fastboot",
        "fastboot reboot",
        "fastboot reboot-bootloader",
        "fastboot reboot fastboot"
    )

    fun validate(rawInput: String): CommandValidationResult {
        val normalized = rawInput.trim().replace(Regex("\\s+"), " ")
        if (normalized.isEmpty()) {
            return CommandValidationResult.Blocked(
                rawCommand = rawInput,
                reasonFr = "Commande vide. Saisissez une commande ADB ou Fastboot autorisée."
            )
        }

        val lower = normalized.lowercase()

        if (shellMetacharacters.any { lower.contains(it) }) {
            return CommandValidationResult.Blocked(
                rawCommand = normalized,
                reasonFr = "Caractères shell chaînés ou redirections interdits (protection OWASP contre l'injection)."
            )
        }

        val matchedForbidden = prohibitedKeywords.firstOrNull { lower.contains(it) }
        if (matchedForbidden != null) {
            return CommandValidationResult.Blocked(
                rawCommand = normalized,
                reasonFr = "Action bloquée par la politique de sécurité : mot-clé non autorisé (« $matchedForbidden »). Aucun contournement FRP, MDM ou modification critique n'est permis."
            )
        }

        if (confirmationRequiredPrefixes.any { lower == it || lower.startsWith("$it ") }) {
            return CommandValidationResult.RequiresConfirmation(
                normalizedCommand = normalized,
                warningFr = "Cette commande modifie l'état d'alimentation ou le mode de démarrage de l'appareil. Confirmation explicite requise."
            )
        }

        if (allowedReadOnlyPrefixes.any { lower == it || lower.startsWith("$it ") }) {
            return CommandValidationResult.AllowedReadOnly(
                normalizedCommand = normalized,
                summaryFr = "Commande de lecture / diagnostic conforme à la liste blanche OWASP."
            )
        }

        return CommandValidationResult.Blocked(
            rawCommand = normalized,
            reasonFr = "Commande absente de la liste blanche autorisée. Seules les commandes de lecture système et de redémarrage standard sont acceptées."
        )
    }
}
