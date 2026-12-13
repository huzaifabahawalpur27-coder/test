package com.edgex.hyperoscontrol

enum class SupportState { SUPPORTED, LIMITED, UNSUPPORTED, PERMISSION_REQUIRED, UNKNOWN }

data class Capability(
    val id: String,
    val title: String,
    val state: SupportState,
    val explanation: String,
    val requiredPrivilege: String = "Normal app"
)

object FeatureCatalog {
    fun foundation(): List<Capability> = listOf(
        Capability("device_profile", "Device / ROM profile", SupportState.SUPPORTED, "Read from Android build properties."),
        Capability("app_inventory", "Installed app inventory", SupportState.SUPPORTED, "Uses PackageManager; Android may limit visibility."),
        Capability("notifications", "Notification settings", SupportState.SUPPORTED, "Opens Android notification settings."),
        Capability("app_locale", "Per-app language", SupportState.UNKNOWN, "Support depends on Android version, target app and ROM implementation.", "Shizuku / shell may be required"),
        Capability("app_ops", "AppOps inspection", SupportState.PERMISSION_REQUIRED, "Privileged inspection adapter is not yet enabled.", "Shizuku / shell"),
        Capability("display", "Refresh-rate controls", SupportState.LIMITED, "Some values are readable; supported write paths vary by device and ROM."),
        Capability("debloat", "System app removal", SupportState.UNSUPPORTED, "Not enabled until package safety checks and recovery workflow are implemented.", "Shizuku / shell")
    )
}
