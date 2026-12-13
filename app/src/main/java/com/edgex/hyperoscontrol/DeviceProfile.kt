package com.edgex.hyperoscontrol

import android.os.Build

data class DeviceProfile(
    val manufacturer: String = Build.MANUFACTURER.orEmpty(),
    val model: String = Build.MODEL.orEmpty(),
    val device: String = Build.DEVICE.orEmpty(),
    val product: String = Build.PRODUCT.orEmpty(),
    val androidVersion: String = Build.VERSION.RELEASE.orEmpty(),
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val securityPatch: String = Build.VERSION.SECURITY_PATCH.orEmpty(),
    val buildId: String = Build.DISPLAY.orEmpty(),
    val fingerprint: String = Build.FINGERPRINT.orEmpty(),
    val incremental: String = Build.VERSION.INCREMENTAL.orEmpty()
) {
    val isXiaomi: Boolean get() = manufacturer.contains("Xiaomi", true) ||
        manufacturer.contains("Redmi", true) || manufacturer.contains("POCO", true)

    val likelyHyperOs: Boolean get() = buildId.contains("OS", true) ||
        fingerprint.contains("xiaomi", true)

    val regionHint: String get() = when {
        buildId.contains("CN", true) || fingerprint.contains("CN", true) -> "China (build hint)"
        buildId.contains("MI", true) || fingerprint.contains("GLOBAL", true) -> "Global/other (build hint)"
        else -> "Unknown — verify from build number"
    }
}
