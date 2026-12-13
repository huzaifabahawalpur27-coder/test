package com.edgex.hyperoscontrol

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager

data class AppEntry(
    val packageName: String,
    val label: String,
    val versionName: String,
    val versionCode: Long,
    val isSystem: Boolean
)

class AppInventory(private val context: Context) {
    @Suppress("DEPRECATION")
    fun load(includeSystem: Boolean = false): List<AppEntry> {
        val pm = context.packageManager
        return pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
            .asSequence()
            .filter { includeSystem || (it.applicationInfo?.flags?.and(ApplicationInfo.FLAG_SYSTEM) == 0) }
            .map { info ->
                val appInfo = info.applicationInfo
                AppEntry(
                    packageName = info.packageName,
                    label = appInfo?.loadLabel(pm)?.toString() ?: info.packageName,
                    versionName = info.versionName.orEmpty(),
                    versionCode = if (android.os.Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong(),
                    isSystem = appInfo?.flags?.and(ApplicationInfo.FLAG_SYSTEM) != 0
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }
}
