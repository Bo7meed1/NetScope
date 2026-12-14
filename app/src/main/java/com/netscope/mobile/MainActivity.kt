package com.netscope.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Locale

private val AR = mapOf("home" to "الرئيسية", "tests" to "الاختبارات", "games" to "الألعاب", "devices" to "الأجهزة",
    "history" to "السجل", "settings" to "الإعدادات", "run" to "ابدأ الفحص", "running" to "جارٍ الفحص…",
    "router" to "الراوتر", "internet" to "الإنترنت", "dns" to "DNS", "ping" to "زمن الاستجابة", "jitter" to "التذبذب",
    "loss" to "فقدان الحزم", "score" to "جودة الشبكة", "na" to "غير متاح", "ok" to "متاح", "lang" to "English",
    "target" to "مضيف الفحص", "gw" to "عنوان الراوتر", "soon" to "هذه الشاشة تُبنى في مرحلة لاحقة ولا تعرض أي بيانات الآن.",
    "empty" to "ابدأ فحصاً لترى النتائج.", "note" to "الراوتر والإنترنت وDNS تُفحص كلٌّ على حدة. الطريقة: ")
private val EN = mapOf("home" to "Home", "tests" to "Tests", "games" to "Gaming", "devices" to "Devices",
    "history" to "History", "settings" to "Settings", "run" to "Run check", "running" to "Checking…",
    "router" to "Router", "internet" to "Internet", "dns" to "DNS", "ping" to "Latency", "jitter" to "Jitter",
    "loss" to "Packet loss", "score" to "Network quality", "na" to "Unavailable", "ok" to "Available", "lang" to "العربية",
    "target" to "Check host", "gw" to "Router address", "soon" to "This screen is built in a later stage and shows no data yet.",
    "empty" to "Run a check to see results.", "note" to "Router, internet and DNS are checked separately. Method: ")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

@Composable
fun App() {
    var ar by remember { mutableStateOf(true) }
    var host by remember { mutableStateOf("1.1.1.1") }
    var gw by remember { mutableStateOf("192.168.0.1") }
    var tab by remember { mutableStateOf(0) }
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) darkColorScheme(primary = Color(0xFF0A84FF), background = Color.Black, surface = Color(0xFF1C1C1E))
    else lightColorScheme(primary = Color(0xFF0A6CFF), background = Color(0xFFF2F2F7), surface = Color.White)
    val dict = if (ar) AR else EN
    val s: (String) -> String = { dict[it] ?: it }
    val tabs = listOf("home" to Icons.Filled.Home, "tests" to Icons.Filled.Search, "games" to Icons.Filled.Star,
        "devices" to Icons.Filled.Phone, "history" to Icons.Filled.List, "settings" to Icons.Filled.Settings)
    CompositionLocalProvider(LocalLayoutDirection provides if (ar) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        MaterialTheme(colorScheme = scheme) {
            Scaffold(containerColor = scheme.background, bottomBar = {
                NavigationBar(containerColor = scheme.surface) {
                    tabs.forEachIndexed { i, (k, ic) ->
                        NavigationBarItem(selected = tab == i, onClick = { tab = i },
                            icon = { Icon(ic, null) }, label = { Text(s(k), fontSize = 10.sp, maxLines = 1) })
                    }
                }
            }) { pad ->
                Box(Modifier.padding(pad)) {
                    when (tab) {
                        0 -> Home(s, host, gw)
                        5 -> SettingsScreen(s, host, gw, { host = it }, { gw = it }) { ar = !ar }
                        else -> Column(Modifier.padding(20.dp)) {
                            Text(s(tabs[tab].first), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(12.dp)); Text(s("soon"))
                        }
                    }
                }
            }
        }
    }
}

private fun f(v: Double?, u: String, na: String) = v?.let { String.format(Locale.US, "%.1f %s", it, u) } ?: na

@Composable
fun Row2(label: String, value: String, good: Boolean?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 16.sp)
        Text((if (good == true) "● " else if (good == false) "○ " else "") + value, fontSize = 16.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun Home(s: (String) -> String, host: String, gw: String) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var rep by remember { mutableStateOf<Report?>(null) }
    val na = s("na")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(s("home"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
        val r = rep
        if (r == null) Text(s("empty")) else {
            val sc = Probe.score(r.net)
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp)) {
                    Text(s("score"), fontSize = 15.sp)
                    Text(sc?.toString() ?: "—", fontSize = 56.sp, fontWeight = FontWeight.Bold)
                }
            }
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Row2(s("router"), if (r.gateway != null) f(r.gateway, "ms", na) else na, r.gateway != null)
                    Row2(s("internet"), if (r.net.avg != null) s("ok") else na, r.net.avg != null)
                    Row2(s("dns"), if (r.dns != null) f(r.dns, "ms", na) else na, r.dns != null)
                    Row2(s("ping"), f(r.net.avg, "ms", na), null)
                    Row2(s("jitter"), f(r.net.jitter, "ms", na), null)
                    Row2(s("loss"), f(r.net.loss, "%", na), null)
                }
            }
            Text(s("note") + r.net.method, fontSize = 13.sp)
        }
        Button(onClick = {
            scope.launch { busy = true; val g = Probe.gateway(gw); val d = Probe.dns(); rep = Report(g, d, Probe.series(host)); busy = false }
        }, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) {
            Text(if (busy) s("running") else s("run"))
        }
    }
}

@Composable
fun SettingsScreen(s: (String) -> String, host: String, gw: String, onHost: (String) -> Unit, onGw: (String) -> Unit, onLang: () -> Unit) {
    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(s("settings"), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(host, onHost, label = { Text(s("target")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(gw, onGw, label = { Text(s("gw")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = onLang) { Text(s("lang")) }
    }
}
