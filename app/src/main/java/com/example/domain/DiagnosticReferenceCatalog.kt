package com.example.domain

import com.example.core.model.AdbFastbootPreset
import com.example.core.model.BrandDiagnosticProfile
import com.example.core.model.DriverReferenceItem

object DiagnosticReferenceCatalog {

    val adbFastbootPresets: List<AdbFastbootPreset> = listOf(
        AdbFastbootPreset(
            id = "adb_devices",
            toolType = "ADB",
            titleFr = "Lister les appareils ADB",
            command = "adb devices",
            descriptionFr = "Vérifie la détection USB et l'autorisation de débogage RSA.",
            isSensitive = false
        ),
        AdbFastbootPreset(
            id = "adb_model",
            toolType = "ADB",
            titleFr = "Lire modèle et version Android",
            command = "adb shell getprop ro.product.model",
            descriptionFr = "Lit la propriété système autorisée du modèle constructeur.",
            isSensitive = false
        ),
        AdbFastbootPreset(
            id = "adb_battery",
            toolType = "ADB",
            titleFr = "État détaillé batterie",
            command = "adb shell dumpsys battery",
            descriptionFr = "Affiche tension, température, santé et source d'alimentation.",
            isSensitive = false
        ),
        AdbFastbootPreset(
            id = "adb_packages",
            toolType = "ADB",
            titleFr = "Lister paquets tiers",
            command = "adb shell pm list packages -3",
            descriptionFr = "Énumère les applications installées par l'utilisateur.",
            isSensitive = false
        ),
        AdbFastbootPreset(
            id = "adb_reboot_normal",
            toolType = "ADB",
            titleFr = "Redémarrage normal",
            command = "adb reboot",
            descriptionFr = "Redémarre proprement le smartphone sous Android.",
            isSensitive = true
        ),
        AdbFastbootPreset(
            id = "adb_reboot_recovery",
            toolType = "ADB",
            titleFr = "Redémarrer en Recovery",
            command = "adb reboot recovery",
            descriptionFr = "Bascule vers le mode de récupération officiel pour maintenance.",
            isSensitive = true
        ),
        AdbFastbootPreset(
            id = "adb_reboot_bootloader",
            toolType = "ADB",
            titleFr = "Redémarrer en Bootloader",
            command = "adb reboot bootloader",
            descriptionFr = "Bascule vers le mode Fastboot / Bootloader.",
            isSensitive = true
        ),
        AdbFastbootPreset(
            id = "fb_devices",
            toolType = "FASTBOOT",
            titleFr = "Détecter appareil Fastboot",
            command = "fastboot devices",
            descriptionFr = "Vérifie la communication en mode bootloader.",
            isSensitive = false
        ),
        AdbFastbootPreset(
            id = "fb_getvar_all",
            toolType = "FASTBOOT",
            titleFr = "Variables bootloader",
            command = "fastboot getvar all",
            descriptionFr = "Consulte slot actif, version bootloader et état de verrouillage.",
            isSensitive = false
        ),
        AdbFastbootPreset(
            id = "fb_getvar_slot",
            toolType = "FASTBOOT",
            titleFr = "Vérifier slot A/B actif",
            command = "fastboot getvar current-slot",
            descriptionFr = "Indique la partition active sur les appareils Seamless Update.",
            isSensitive = false
        ),
        AdbFastbootPreset(
            id = "fb_reboot",
            toolType = "FASTBOOT",
            titleFr = "Quitter Fastboot",
            command = "fastboot reboot",
            descriptionFr = "Relance le système Android depuis Fastboot.",
            isSensitive = true
        )
    )

    val driverReferences: List<DriverReferenceItem> = listOf(
        DriverReferenceItem(
            id = "google_usb",
            vendorName = "Google / Android générique",
            vendorIdHex = "0x18D1",
            chipsetOrProtocol = "ADB / Fastboot Interface",
            officialPackageName = "Google USB Driver (Android SDK)",
            supportedModes = "ADB, Fastboot, Sideload",
            installStepsFr = listOf(
                "Télécharger depuis Android Studio SDK Manager ou developer.android.com.",
                "Ouvrir le Gestionnaire de périphériques Windows.",
                "Mettre à jour le pilote sur android_winusb.inf en mode ADB ou Bootloader."
            )
        ),
        DriverReferenceItem(
            id = "samsung_usb",
            vendorName = "Samsung",
            vendorIdHex = "0x04E8",
            chipsetOrProtocol = "MTP / ADB / Download Mode",
            officialPackageName = "Samsung Android USB Driver for Windows",
            supportedModes = "ADB, MTP, Mode Download officiel",
            installStepsFr = listOf(
                "Installer le package officiel Samsung USB Driver ou Smart Switch.",
                "Redémarrer Windows si le périphérique reste en Triangle Jaune.",
                "Vérifier la présence du port Modem / ADB dans le Gestionnaire de périphériques."
            )
        ),
        DriverReferenceItem(
            id = "qualcomm_usb",
            vendorName = "Qualcomm Snapdragon",
            vendorIdHex = "0x05C6",
            chipsetOrProtocol = "HS-USB Diagnostics / QDLoader",
            officialPackageName = "Qualcomm USB Composite Driver",
            supportedModes = "Diagnostic série, Fastboot, ADB",
            installStepsFr = listOf(
                "Installer uniquement les pilotes signés WHQL du constructeur de l'appareil.",
                "Utiliser un câble USB-C / USB 2.0 court directement sur la carte mère.",
                "Contrôler la signature numérique du pilote sous Windows 10/11 64 bits."
            )
        ),
        DriverReferenceItem(
            id = "mediatek_usb",
            vendorName = "MediaTek (MTK)",
            vendorIdHex = "0x0E8D",
            chipsetOrProtocol = "USB VCOM / Preloader",
            officialPackageName = "MediaTek USB VCOM Driver",
            supportedModes = "ADB, Fastboot, Diagnostic VCOM",
            installStepsFr = listOf(
                "Installer le pilote MediaTek VCOM signé par le fabricant.",
                "Observer la détection brève du port COM lors du branchement appareil éteint.",
                "Vérifier le bon câblage et la charge minimale de 40 %."
            )
        ),
        DriverReferenceItem(
            id = "xiaomi_usb",
            vendorName = "Xiaomi / Redmi / POCO",
            vendorIdHex = "0x2717",
            chipsetOrProtocol = "ADB / Fastboot / Mi Assistant",
            officialPackageName = "Xiaomi USB Driver (Mi Flash officiel)",
            supportedModes = "ADB, Fastboot, Mi Assistant Recovery",
            installStepsFr = listOf(
                "Installer les pilotes intégrés à l'outil officiel Mi Flash.",
                "Activer le débogage USB uniquement pour le diagnostic autorisé.",
                "Utiliser fastboot devices pour valider la détection."
            )
        ),
        DriverReferenceItem(
            id = "oppo_usb",
            vendorName = "OPPO / Realme / OnePlus",
            vendorIdHex = "0x22D9 / 0x2A70",
            chipsetOrProtocol = "ADB / Fastboot / ColorOS Recovery",
            officialPackageName = "OPPO / OnePlus USB Driver",
            supportedModes = "ADB, MTP, ColorOS Recovery",
            installStepsFr = listOf(
                "Installer le pilote constructeur officiel compatible Windows 10/11.",
                "Sur ColorOS, autoriser le transfert de fichiers (MTP) lors de la connexion USB.",
                "Valider l'empreinte RSA sur l'écran du smartphone."
            )
        ),
        DriverReferenceItem(
            id = "transsion_usb",
            vendorName = "TECNO / Infinix / itel",
            vendorIdHex = "0x0E8D / 0x1782",
            chipsetOrProtocol = "MediaTek / Unisoc HiOS & XOS",
            officialPackageName = "Pilotes officiels MediaTek & Unisoc",
            supportedModes = "ADB, Fastboot, Diagnostic usine autorisé",
            installStepsFr = listOf(
                "Identifier d'abord le SoC (MediaTek ou Unisoc) via MobileRepair Pro.",
                "Installer le pilote VCOM ou SCI correspondant signé numériquement.",
                "Vérifier les ports COM dans le Gestionnaire de périphériques."
            )
        )
    )

    val brandDiagnosticProfiles: List<BrandDiagnosticProfile> = listOf(
        BrandDiagnosticProfile(
            id = "samsung",
            brandName = "Samsung",
            subtitleFr = "One UI • Exynos & Snapdragon",
            recoveryComboFr = "Volume + + Bouton Marche (câble USB branché sur modèles récents)",
            downloadOrFastbootComboFr = "Mode Download : Volume + + Volume - maintenus au branchement USB",
            officialToolName = "Samsung Smart Switch / Recovery officiel",
            checklistItems = listOf(
                "Vérifier l'état matériel via *#0*# (écran, tactile, capteurs, haut-parleur)",
                "Contrôler l'intégrité du firmware officiel (AP/BL/CP/CSC) via SHA-256",
                "Vérifier le niveau de sécurité Knox et la version One UI",
                "Valider la santé batterie et la température thermique avant restauration"
            ),
            officialNotesFr = "Samsung n'utilise pas le protocole Fastboot standard mais le mode Download officiel. Utilisez toujours des firmwares officiels correspondant exactement au modèle (ex. SM-...) et au code région CSC."
        ),
        BrandDiagnosticProfile(
            id = "xiaomi",
            brandName = "Xiaomi / Redmi / POCO",
            subtitleFr = "MIUI & HyperOS • Snapdragon & MediaTek",
            recoveryComboFr = "Volume + + Bouton Marche au démarrage",
            downloadOrFastbootComboFr = "Mode Fastboot : Volume - + Bouton Marche au démarrage",
            officialToolName = "Mi Assistant / Mi Flash (officiel)",
            checklistItems = listOf(
                "Tester le menu CIT matériel intégré (Paramètres > À propos > Version du noyau x5)",
                "Vérifier l'état du bootloader avec fastboot getvar unlocked",
                "Contrôler l'archive Fastboot (.tgz) ou Recovery (.zip) par empreinte SHA-256",
                "Vérifier la correspondance exacte du nom de code appareil (ro.product.device)"
            ),
            officialNotesFr = "Le flash via Mi Flash sur bootloader verrouillé est réservé aux ROM officielles signées correspondant strictement à la région de l'appareil (Global, EEA, etc.)."
        ),
        BrandDiagnosticProfile(
            id = "oppo",
            brandName = "OPPO / Realme",
            subtitleFr = "ColorOS & Realme UI",
            recoveryComboFr = "Volume - + Bouton Marche jusqu'au logo",
            downloadOrFastbootComboFr = "Mode Fastboot (selon modèle) : Volume + + Volume - au branchement",
            officialToolName = "ColorOS Recovery / Mise à jour locale OTA officielle",
            checklistItems = listOf(
                "Exécuter le diagnostic matériel dans l'application Gestionnaire téléphone",
                "Vérifier la version ColorOS et le numéro de build exact",
                "Contrôler le SHA-256 du paquet OTA officiel (.zip / .ozip)",
                "Sauvegarder les données utilisateur avant toute réinitialisation Recovery"
            ),
            officialNotesFr = "Privilégiez la mise à jour locale ou l'outil de restauration officiel en centre agréé afin de préserver les partitions de calibration."
        ),
        BrandDiagnosticProfile(
            id = "transsion",
            brandName = "TECNO / Infinix",
            subtitleFr = "HiOS & XOS • MediaTek & Unisoc",
            recoveryComboFr = "Volume + + Bouton Marche puis relâcher Marche au logo",
            downloadOrFastbootComboFr = "Mode Fastboot : accessible depuis le menu Recovery officiel",
            officialToolName = "Mise à jour locale officielle HiOS/XOS & Carlcare Service",
            checklistItems = listOf(
                "Identifier la plateforme SoC (MediaTek Helio/Dimensity ou Unisoc Tiger)",
                "Vérifier les capteurs (proximité, accéléromètre, charge USB) après choc",
                "Contrôler le SHA-256 de l'archive officielle avant copie sur carte/mémoire",
                "Vérifier la charge batterie (> 40 %) avant toute opération système"
            ),
            officialNotesFr = "Les appareils TECNO et Infinix exigent une correspondance stricte du numéro de build (ex. X68xx-Hxxx) pour éviter toute incompatibilité d'affichage ou de modem."
        )
    )
}
