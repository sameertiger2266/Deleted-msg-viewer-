package com.sameer.deletedmessageviewer.data.model

object SupportedPackages {
    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    val ALL: Set<String> = setOf(WHATSAPP, WHATSAPP_BUSINESS)

    fun displayNameFor(packageName: String): String = when (packageName) {
        WHATSAPP -> "WhatsApp"
        WHATSAPP_BUSINESS -> "WhatsApp Business"
        else -> "Unsupported App"
    }

    fun shortNameFor(packageName: String): String = when (packageName) {
        WHATSAPP -> "WhatsApp"
        WHATSAPP_BUSINESS -> "WA Business"
        else -> packageName
    }

    fun isSupported(packageName: String?): Boolean = packageName in ALL
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UserPreferences(
    val monitoringEnabled: Boolean = true,
    val whatsappEnabled: Boolean = true,
    val whatsappBusinessEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    fun isPackageEnabled(packageName: String): Boolean {
        if (!monitoringEnabled) return false
        return when (packageName) {
            SupportedPackages.WHATSAPP -> whatsappEnabled
            SupportedPackages.WHATSAPP_BUSINESS -> whatsappBusinessEnabled
            else -> false
        }
    }

    val activePackageCount: Int
        get() {
            if (!monitoringEnabled) return 0
            return (if (whatsappEnabled) 1 else 0) + (if (whatsappBusinessEnabled) 1 else 0)
        }
}
