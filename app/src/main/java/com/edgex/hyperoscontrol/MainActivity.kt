package com.edgex.hyperoscontrol

import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rikka.shizuku.Shizuku

private val Bg = Color(0xFF090E19)
private val Panel = Color(0xFF131D2D)
private val Panel2 = Color(0xFF1A2940)
private val Blue = Color(0xFF55A6FF)
private val TextMain = Color(0xFFF1F5FC)
private val Muted = Color(0xFF9AAAC0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HyperOSApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HyperOSApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Home") }
    var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
    var query by remember { mutableStateOf("") }
    var includeSystem by remember { mutableStateOf(false) }
    var auditQuery by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppEntry?>(null) }
    var result by remember { mutableStateOf("Choose a feature to get started.") }
    val device = remember { DeviceProfile() }
    val shizuku = remember { shizukuStatus() }

    fun launchSettings(action: String, packageName: String? = null) {
        try {
            val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (packageName != null) { if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) intent.data = android.net.Uri.parse("package:$packageName") else intent.putExtra(Settings.EXTRA_APP_PACKAGE, packageName) }
            context.startActivity(intent)
            result = "Opened Android settings. Complete or cancel the action there."
        } catch (e: Exception) {
            result = "This settings page is not available on this ROM: ${e.message}"
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Bg, surface = Panel, onBackground = TextMain, onSurface = TextMain)) {
        Scaffold(containerColor = Bg, topBar = {
            TopAppBar(
                title = { Column {
                    Text("HYPEROS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Control Center", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                } },
                actions = { IconButton(onClick = { result = "Refreshed · ${shizukuStatus()}" }) { Icon(Icons.Rounded.Refresh, null, tint = Blue) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg)
            )
        }, bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf("Home" to Icons.Rounded.Dashboard, "Apps" to Icons.Rounded.Apps, "Tools" to Icons.Rounded.Tune, "Updates" to Icons.Rounded.SystemUpdate).forEach { (name, icon) ->
                    NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = { Icon(icon, null) }, label = { Text(name) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Panel2, unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                when (tab) {
                    "Home" -> {
                        Spacer(Modifier.height(10.dp))
                        InfoCard("DEVICE PROFILE", "${device.manufacturer} ${device.model}\nAndroid ${device.androidVersion} · API ${device.sdkInt}\nBuild: ${device.buildId}\nSecurity patch: ${device.securityPatch}\nROM region: ${device.regionHint}")
                        Spacer(Modifier.height(10.dp))
                        InfoCard("SHIZUKU MANAGER", shizuku + "\nPrivileged tools remain locked until the UserService bridge is verified.")
                        FeatureRow("App Manager", "Installed apps, versions and app settings", Icons.Rounded.Apps) { tab = "Apps" }
                        FeatureRow("Debloat Center", "Audit system packages with protected-app warnings", Icons.Rounded.DeleteSweep) { tab = "Audit"; apps = AppInventory(context).load(true) }
                        FeatureRow("Customization", "Display, sound, navigation and status settings", Icons.Rounded.Palette) { tab = "Tools" }
                        FeatureRow("Battery Lab", "Battery health signals and standby settings", Icons.Rounded.BatteryChargingFull) { tab = "Tools" }
                        FeatureRow("System Information", "Hardware, ROM, build and security details", Icons.Rounded.Memory) { result = systemInfo(device) }
                        FeatureRow("Update Center", "Check Android / HyperOS system update", Icons.Rounded.SystemUpdate) { tab = "Updates" }
                        Spacer(Modifier.height(10.dp)); OutputCard(result)
                    }
                    "Apps" -> {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search apps or package names") }, singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                            Button(onClick = { includeSystem = false; apps = AppInventory(context).load(false); result = "Loaded ${apps.size} user apps." }) { Text("Load user apps") }
                            OutlinedButton(onClick = { includeSystem = true; apps = AppInventory(context).load(true); result = "Loaded ${apps.size} visible packages." }) { Text("All packages") }
                        }
                        Text(result, color = Muted, fontSize = 12.sp)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }) { app ->
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth().clickable { selected = app }, shape = RoundedCornerShape(14.dp)) {
                                    Column(Modifier.padding(13.dp)) {
                                        Text(app.label, color = TextMain, fontWeight = FontWeight.SemiBold)
                                        Text(app.packageName, color = Muted, fontSize = 11.sp)
                                        Text("Version ${app.versionName} · ${if (app.isSystem) "System" else "User"} app", color = Muted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                    "Tools" -> {
                        Spacer(Modifier.height(8.dp)); Text("DEVICE & CUSTOMIZATION", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        FeatureRow("Display diagnostics", "Read refresh-rate and brightness keys", Icons.Rounded.DisplaySettings) { result = displayDiagnostics(context) }
                        FeatureRow("Display settings", "Open screen and refresh-rate settings", Icons.Rounded.DisplaySettings) { launchSettings(Settings.ACTION_DISPLAY_SETTINGS) }
                        FeatureRow("Battery diagnostics", "Read charge level, status and battery saver", Icons.Rounded.BatteryChargingFull) { result = batteryDiagnostics(context) }
                        FeatureRow("Battery settings", "Battery usage, optimization and background controls", Icons.Rounded.BatteryChargingFull) { launchSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS) }
                        FeatureRow("App notification access", "Notification listener access controls", Icons.Rounded.Notifications) { launchSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
                        FeatureRow("App notification settings", "Notification settings for this app", Icons.Rounded.NotificationsActive) { launchSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS, context.packageName) }
                        FeatureRow("App management", "Installed apps and app-specific controls", Icons.Rounded.SettingsApplications) { launchSettings(Settings.ACTION_APPLICATION_SETTINGS) }
                        FeatureRow("App permissions", "Open Android app details and permissions", Icons.Rounded.Security) { launchSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, context.packageName) }
                        FeatureRow("Sound & vibration", "System sound and haptic settings", Icons.Rounded.VolumeUp) { launchSettings(Settings.ACTION_SOUND_SETTINGS) }
                        FeatureRow("Navigation & accessibility", "System navigation and accessibility settings", Icons.Rounded.Accessibility) { launchSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
                        FeatureRow("Debloat Center", "Review system packages and protected components", Icons.Rounded.DeleteSweep) { tab = "Audit"; apps = AppInventory(context).load(true) }
                        FeatureRow("Shizuku diagnostics", "Connection and authorization status", Icons.Rounded.Hub) { result = shizukuStatus() + "\nShell execution and privileged operations are not enabled in this build." }
                        Spacer(Modifier.height(12.dp)); OutputCard(result)
                    }
                    "Audit" -> {
                        Spacer(Modifier.height(8.dp))
                        InfoCard("SAFE PACKAGE AUDIT", "Review-only inventory. Core Android, System UI, telephony, security and Xiaomi framework packages must not be removed casually. Nothing is disabled or uninstalled here.")
                        OutlinedTextField(auditQuery, { auditQuery = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Filter package name or app") }, singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                            Button(onClick = { apps = AppInventory(context).load(true); result = "Loaded ${apps.size} visible packages." }) { Text("Refresh audit") }
                            OutlinedButton(onClick = { apps = apps.filter { it.isSystem } }) { Text("System only") }
                        }
                        Text("${apps.count { it.isSystem }} system · ${apps.count { !it.isSystem }} user packages", color = Muted, fontSize = 11.sp)
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(apps.filter { it.isSystem && (it.label.contains(auditQuery, true) || it.packageName.contains(auditQuery, true)) }) { app ->
                                val protected = isProtectedPackage(app.packageName)
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth().clickable { selected = app }, shape = RoundedCornerShape(13.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(app.label, color = TextMain, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            Text(if (protected) "PROTECTED" else "REVIEW", color = if (protected) Color(0xFFFFB86B) else Blue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Text(app.packageName, color = Muted, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        Spacer(Modifier.height(10.dp))
                        InfoCard("UPDATE CENTER", "Current build: ${device.buildId}\nAndroid: ${device.androidVersion}\nSecurity patch: ${device.securityPatch}\n\nUse the official system updater to check for updates. This app does not install firmware.")
                        FeatureRow("Check system update", "Open the ROM's official update screen", Icons.Rounded.SystemUpdate) { launchSettings("android.settings.SYSTEM_UPDATE_SETTINGS") }
                        FeatureRow("Software information", "Android version and build details", Icons.Rounded.Info) { launchSettings(Settings.ACTION_DEVICE_INFO_SETTINGS) }
                        FeatureRow("Verified changelog", "No remote changelog feed configured yet", Icons.Rounded.Article) { result = "A verified update feed has not been connected. No changelog is fabricated." }
                        OutputCard(result)
                    }
                }
            }
        }
    }

    selected?.let { app ->
        AlertDialog(onDismissRequest = { selected = null }, containerColor = Panel,
            title = { Text(app.label, color = TextMain) },
            text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(app.packageName, color = Muted, fontSize = 12.sp)
                Text("Version: ${app.versionName}\nVersion code: ${app.versionCode}\nType: ${if (app.isSystem) "System" else "User"}", color = TextMain)
                Text("Advanced controls (locale, AppOps, freeze and uninstall) require the verified Shizuku service or Android's own app controls.", color = Muted, fontSize = 11.sp)
            } },
            confirmButton = { TextButton(onClick = {
                val packageName = app.packageName
                selected = null
                try {
                    val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                    if (launchIntent != null) context.startActivity(launchIntent)
                    else result = "No launcher activity is available for $packageName."
                } catch (e: Exception) { result = "Could not launch app: ${e.message}" }
            }) { Text("Launch app", color = Blue) },
            dismissButton = { Row {
                TextButton(onClick = { selected = null; launchSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app.packageName) }) { Text("App info", color = Blue) }
                TextButton(onClick = { selected = null }) { Text("Close", color = Muted) }
            } }
        )
    }
}

@Composable private fun InfoCard(title: String, body: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Column(Modifier.padding(16.dp)) { Text(title, color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp); Spacer(Modifier.height(8.dp)); Text(body, color = TextMain, fontSize = 13.sp, lineHeight = 20.sp) }
    }
}
@Composable private fun FeatureRow(title: String, desc: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Blue, modifier = Modifier.size(25.dp)); Spacer(Modifier.width(13.dp)); Column(Modifier.weight(1f)) { Text(title, color = TextMain, fontWeight = FontWeight.SemiBold); Text(desc, color = Muted, fontSize = 11.sp) }; Icon(Icons.Rounded.ChevronRight, null, tint = Blue) }
    }
}
@Composable private fun OutputCard(text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(Modifier.padding(14.dp)) { Text("STATUS", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(7.dp)); Text(text, color = TextMain, fontSize = 12.sp) }
    }
}
private fun shizukuStatus(): String = try {
    if (!Shizuku.pingBinder()) "Shizuku not running"
    else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) "Connected · permission granted"
    else "Connected · authorization required"
} catch (_: Exception) { "Shizuku status unavailable" }

private fun systemInfo(d: DeviceProfile): String =
    "Manufacturer: ${d.manufacturer}\nModel: ${d.model}\nDevice: ${d.device}\nProduct: ${d.product}\nAndroid: ${d.androidVersion} (API ${d.sdkInt})\nBuild: ${d.buildId}\nIncremental: ${d.incremental}\nSecurity patch: ${d.securityPatch}\nFingerprint: ${d.fingerprint}\nRegion: ${d.regionHint}"

private fun displayDiagnostics(context: android.content.Context): String {
    val resolver = context.contentResolver
    val keys = listOf("peak_refresh_rate", "min_refresh_rate", "user_refresh_rate", "screen_brightness", "screen_brightness_mode")
    return buildString {
        append("Display configuration (read-only)\n")
        keys.forEach { key -> append(key).append(": ").append(Settings.System.getString(resolver, key) ?: "not exposed").append('\n') }
        append("Open Display settings to change supported options.")
    }
}
private fun batteryDiagnostics(context: android.content.Context): String {
    return try {
        val manager = context.getSystemService(android.content.Context.BATTERY_SERVICE) as android.os.BatteryManager
        val level = manager.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val statusIntent = context.registerReceiver(null, android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED))
        val status = statusIntent?.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = statusIntent?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val charging = when (status) {
            android.os.BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            android.os.BatteryManager.BATTERY_STATUS_FULL -> "Full"
            android.os.BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            else -> "Unknown"
        }
        val saver = (context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager).isPowerSaveMode
        "Battery level: ${if (level >= 0) "$level%" else "Unavailable"}\nStatus: $charging\nPower source: ${if (plugged == 0) "Battery" else "External power"}\nBattery saver: ${if (saver) "On" else "Off"}\n\nBattery health/cycle count are not exposed on every ROM."
    } catch (e: Exception) { "Battery diagnostics unavailable: ${e.message}" }
}

private fun isProtectedPackage(packageName: String): Boolean {
    val protectedPrefixes = listOf(
        "android", "com.android.systemui", "com.android.phone", "com.android.providers",
        "com.android.server", "com.google.android.permissioncontroller",
        "com.miui.securitycenter", "com.miui.system", "com.xiaomi",
        "com.qualcomm", "com.mediatek"
    )
    return protectedPrefixes.any { packageName == it || packageName.startsWith("$it.") }
}
