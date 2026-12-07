package com.example.lock_in.lock

import android.content.Intent
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.lock_in.data.LCfg
import kotlinx.coroutines.delay

@Composable
fun Lck() {
    val c = LocalContext.current
    var ua by remember { mutableStateOf(false) }
    var ov by remember { mutableStateOf(false) }
    var nt by remember { mutableStateOf(false) }
    // Recheck so theat rows update after coming back from Settings
    LaunchedEffect(Unit) {
        while (true) { ua = Usg.has(c); ov = Usg.ovl(c); nt = Usg.ntf(c); delay(1000) }
    }
    var cfg by remember { mutableStateOf(LCfg()) }
    var pk by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val l = Lk.lsn { cfg = it }
        onDispose { l?.remove() }
    }
    // Also it should restarts the service if the phone stopped it
    LaunchedEffect(cfg.on, ua, ov, nt) {
        if (cfg.on && ua && ov) ContextCompat.startForegroundService(c, Intent(c, LkSvc::class.java))
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Screen Time", style = MaterialTheme.typography.headlineSmall)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Earned time", style = MaterialTheme.typography.titleMedium)
                Text(fmt(cfg.bank * 60_000L),style = MaterialTheme.typography.headlineMedium)
            }
        }
        Prm("Usage access", ua) { Usg.gUsg(c) }
        Prm("Display over other apps", ov) { Usg.gOvl(c) }
        // Only Android 13+ asks for this. Locking works without it, the notification is just hidden
        if (Build.VERSION.SDK_INT >= 33) Prm("Notifications", nt) { Usg.gNtf(c) }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Locking", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(cfg.on, { Lk.on(it) }, enabled = ua && ov)
        }

        Text("Blocked apps", style=MaterialTheme.typography.titleMedium)
        if (cfg.apps.isEmpty()) Text("No apps picked yet.")
        cfg.apps.forEach { AppRow(it) }
        Button({ pk = true }, Modifier.fillMaxWidth()) { Text("Choose apps") }

        Text("Rewards", style = MaterialTheme.typography.titleMedium)
        Stp("Minutes per workout set", cfg.wkm, 1..10, 1) { Lk.rew("wkm", it) }
        Stp("Minutes per nutrition goal", cfg.nutm, 0..60, 5) { Lk.rew("nutm", it) }
    }
    if (pk) Pick(cfg.apps) { pk = false }
}

@Composable
fun Prm(nm: String, ok: Boolean, fix: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(nm)
            Text(if (ok) "Granted" else "Not granted", style = MaterialTheme.typography.bodySmall,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        }
        if (!ok) Button(fix) { Text("Grant") }
    }
}

// Label with - and + buttons, keeps v inside r
@Composable
private fun Stp(nm: String, v: Int, r: IntRange, st: Int, set: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(nm, Modifier.weight(1f))
        OutlinedButton({ set((v - st).coerceIn(r)) }, enabled = v > r.first) { Text("−") }
        Text("$v", Modifier.width(40.dp), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        OutlinedButton({ set((v + st).coerceIn(r)) }, enabled = v < r.last) { Text("+") }
    }
}

fun fmt(ms: Long): String {
    val m = ms / 60000
    return if (m >= 60) "${m / 60}h ${m % 60}m" else "${m}m"
}
