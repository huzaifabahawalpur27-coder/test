package com.edgex.hyperoscontrol

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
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
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.Executors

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

private data class InstalledApp(val label: String, val pkg: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HyperOSApp() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Home") }
    var shizukuState by remember { mutableStateOf(shizukuStatus()) }
    var output by remember { mutableStateOf("Choose a tool to inspect your device.") }
    var busy by remember { mutableStateOf(false) }
    var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
    val device = remember { DeviceProfile() }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<AppEntry?>(null) }
    var language by remember { mutableStateOf("en-US") }
    var showConfirm by remember { mutableStateOf(false) }
    var pendingCommand by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun run(command: String, onDone: (String) -> Unit = { output = it }) {
        busy = true
        Executors.newSingleThreadExecutor().execute {
            val result = runShizuku(command)
            (context as? ComponentActivity)?.runOnUiThread {
                busy = false
                onDone(result)
                shizukuState = shizukuStatus()
            }
        }
    }

    fun requestPermission() {
        try {
            if (Shizuku.isPreV11()) { output = "Shizuku v11 or newer is required."; return }
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                shizukuState = "Connected · permission granted"
            } else Shizuku.requestPermission(1001)
        } catch (e: Exception) { output = "Shizuku unavailable: ${e.message}" }
    }

    MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = Bg, surface = Panel, onBackground = TextMain, onSurface = TextMain)) {
        Scaffold(containerColor = Bg, topBar = {
            TopAppBar(
                title = { Column { Text("HYPEROS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp); Text("Control Center", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 21.sp) } },
                actions = { IconButton(onClick = { shizukuState = shizukuStatus(); output = "Status refreshed." }) { Icon(Icons.Rounded.Refresh, null, tint = Blue) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Bg)
            )
        }, bottomBar = {
            NavigationBar(containerColor = Panel) {
                listOf("Home" to Icons.Rounded.Dashboard, "Apps" to Icons.Rounded.Apps, "Tools" to Icons.Rounded.Tune).forEach { (name, icon) ->
                    NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = { Icon(icon, null) }, label = { Text(name) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = Panel2, unselectedIconColor = Muted, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                when (tab) {
                    "Home" -> {
                        Spacer(Modifier.height(8.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Hub, null, tint = Blue); Spacer(Modifier.width(9.dp)); Text("SHIZUKU SERVICE", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp) }
                                Spacer(Modifier.height(12.dp)); Text(shizukuState, color = TextMain, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                Text("Shizuku 13.5 · Wireless debugging / ADB mode", color = Muted, fontSize = 12.sp)
                                Spacer(Modifier.height(14.dp)); Button(onClick = { requestPermission() }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("Check / authorize Shizuku", color = Bg) }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("DEVICE PROFILE", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                                Spacer(Modifier.height(8.dp))
                                Text("${device.manufacturer} ${device.model}", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text("Android ${device.androidVersion} · API ${device.sdkInt}", color = Muted, fontSize = 12.sp)
                                Text("Build: ${device.buildId}", color = Muted, fontSize = 11.sp)
                                Text("Security patch: ${device.securityPatch}", color = Muted, fontSize = 11.sp)
                                Text("Region hint: ${device.regionHint}", color = Muted, fontSize = 11.sp)
                            }
                        }
                        Spacer(Modifier.height(18.dp)); Text("DEVICE TOOLKIT", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        val cards = listOf(
                            Triple("App languages", "Inspect or set per-app locale", Icons.Rounded.Translate),
                            Triple("App inventory", "Installed packages and versions", Icons.Rounded.Apps),
                            Triple("Notifications", "Open app notification controls", Icons.Rounded.Notifications),
                            Triple("AppOps", "Inspect app operation state", Icons.Rounded.Security),
                            Triple("Battery & standby", "Inspect standby bucket and restrictions", Icons.Rounded.BatteryChargingFull),
                            Triple("Display diagnostics", "Read refresh-rate configuration", Icons.Rounded.DisplaySettings)
                        )
                        cards.forEach { (name, desc, icon) -> FeatureRow(name, desc, icon) { tab = if (name == "App inventory") "Apps" else "Tools"; output = "$name selected." } }
                        Spacer(Modifier.height(12.dp)); OutputCard(output, busy)
                    }
                    "Apps" -> {
                        Spacer(Modifier.height(12.dp)); OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Search apps or package names") }, singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Blue, unfocusedBorderColor = Panel2, focusedTextColor = TextMain, unfocusedTextColor = TextMain))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { apps = AppInventory(context).load(false); output = "Loaded ${apps.size} user apps using Android PackageManager." }, colors = ButtonDefaults.buttonColors(containerColor = Blue)) { Text("Load user apps", color = Bg) }
                            OutlinedButton(onClick = { apps = AppInventory(context).load(true); output = "Loaded ${apps.size} visible packages." }) { Text("All packages") }
                        }
                        Text(output, color = Muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            items(apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }) { app ->
                                Card(colors = CardDefaults.cardColors(containerColor = Panel), modifier = Modifier.fillMaxWidth().clickable { selected = app }, shape = RoundedCornerShape(14.dp)) {
                                    Column(Modifier.padding(13.dp)) { Text(app.label, color = TextMain, fontWeight = FontWeight.SemiBold); Text(app.packageName, color = Muted, fontSize = 11.sp); Text("Version ${app.versionName} · ${if (app.isSystem) "System" else "User"} app", color = Muted, fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                    else -> {
                        Spacer(Modifier.height(12.dp)); Text("SAFE INSPECTION TOOLS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                        ToolButton("Display configuration", "Read refresh-rate keys") { run("echo 'peak_refresh_rate='$(settings get system peak_refresh_rate); echo 'min_refresh_rate='$(settings get system min_refresh_rate); echo 'user_refresh_rate='$(settings get system user_refresh_rate)") }
                        ToolButton("Battery standby overview", "Read system standby buckets") { run("cmd usagestats get-app-standby-bucket") }
                        ToolButton("Open notification settings", "Android app notification controls") { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) }
                        ToolButton("Open app management", "HyperOS app settings") { context.startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        ToolButton("Check Shizuku identity", "Read shell UID through Shizuku") { run("id") }
                        Spacer(Modifier.height(12.dp)); OutputCard(output, busy)
                    }
                }
            }
        }
    }

    selected?.let { app ->
        AlertDialog(onDismissRequest = { selected = null }, containerColor = Panel,
            title = { Text(app.label, color = TextMain) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(app.packageName, color = Muted, fontSize = 12.sp)
                    OutlinedTextField(language, { language = it }, label = { Text("Locale tag (e.g. en-US)") }, singleLine = true)
                    Text("Language changes require Shizuku authorization. Some apps lack English resources.", color = Muted, fontSize = 11.sp)
                    OutlinedButton(onClick = { run("cmd locale get-app-locales '${app.packageName}'") }) { Text("Inspect current app language") }
                    OutlinedButton(onClick = { run("cmd appops get '${app.packageName}'") }) { Text("Inspect AppOps") }
                    OutlinedButton(onClick = { run("dumpsys package '${app.packageName}' | grep -E 'versionName|versionCode|firstInstallTime|lastUpdateTime'") }) { Text("Package version details") }
                    OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)) }) { Text("Open notification settings") }
                }
            },
            confirmButton = { TextButton(onClick = { pendingCommand = Pair("Set ${app.label} language to $language?", "cmd locale set-app-locales '${app.packageName}' --user 0 --locales '$language'"); showConfirm = true }) { Text("Set language", color = Blue) } },
            dismissButton = { TextButton(onClick = { selected = null }) { Text("Close") } }
        )
    }
    if (showConfirm && pendingCommand != null) {
        AlertDialog(onDismissRequest = { showConfirm = false }, containerColor = Panel,
            title = { Text("Confirm system change", color = TextMain) }, text = { Text(pendingCommand!!.first, color = Muted) },
            confirmButton = { TextButton(onClick = { val cmd = pendingCommand!!.second; showConfirm = false; selected = null; run(cmd) }) { Text("Confirm", color = Blue) } },
            dismissButton = { TextButton(onClick = { showConfirm = false }) { Text("Cancel") } })
    }
}

private fun parseApps(raw: String, pm: PackageManager): List<InstalledApp> =
    raw.lineSequence().filter { it.startsWith("package:") }.map { it.removePrefix("package:").trim() }.map { p ->
        val label = try { pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString() } catch (_: Exception) { p }
        InstalledApp(label, p)
    }.sortedBy { it.label.lowercase() }.toList()

@Composable private fun FeatureRow(title: String, desc: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Blue, modifier = Modifier.size(25.dp)); Spacer(Modifier.width(13.dp)); Column(Modifier.weight(1f)) { Text(title, color = TextMain, fontWeight = FontWeight.SemiBold); Text(desc, color = Muted, fontSize = 11.sp) }; Icon(Icons.Rounded.ChevronRight, null, tint = Muted) }
    }
}
@Composable private fun ToolButton(title: String, desc: String, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(title, color = TextMain, fontWeight = FontWeight.SemiBold); Text(desc, color = Muted, fontSize = 11.sp) }; Icon(Icons.Rounded.ChevronRight, null, tint = Blue) }
    }
}
@Composable private fun OutputCard(text: String, busy: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = Panel2), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text("RESULT", color = Blue, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp); if (busy) { Spacer(Modifier.width(10.dp)); CircularProgressIndicator(Modifier.size(15.dp), color = Blue, strokeWidth = 2.dp) } }; Spacer(Modifier.height(8.dp)); Text(text, color = TextMain, fontSize = 12.sp) }
    }
}
private fun shizukuStatus(): String = try {
    if (!Shizuku.pingBinder()) "Shizuku not running" else if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) "Connected · permission granted" else "Connected · authorization required"
} catch (_: Exception) { "Shizuku not available" }

private fun runShizuku(command: String): String {
    return try {
        if (!Shizuku.pingBinder()) {
            "Shizuku service is not running. Start Shizuku and try again."
        } else if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            "Permission not granted. Tap Check / authorize Shizuku first."
        } else {
            "Shizuku is connected and permission is granted. The shell-command bridge is being updated for the current Shizuku API; no device setting was changed. Requested inspection: $command"
        }
    } catch (e: Exception) {
        "Shizuku check failed: ${e.javaClass.simpleName}: ${e.message}"
    }
}
