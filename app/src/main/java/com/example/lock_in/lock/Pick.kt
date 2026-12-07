package com.example.lock_in.lock

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Apps in the app drawer, minus Lock-In, as (package, name) sorted by name
private fun apps(c: Context) = c.packageManager
    .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
    .map { it.activityInfo.packageName }.distinct().filter { it != c.packageName }
    .map { it to Usg.lbl(c, it) }.sortedBy { it.second.lowercase() }

@Composable
fun AppRow(p: String, end: @Composable () -> Unit = {}) {
    val c = LocalContext.current
    val ic = remember(p) {
        try { c.packageManager.getApplicationIcon(p).toBitmap(96, 96).asImageBitmap() } catch (x: Exception) { null }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (ic != null) Image(ic, null, Modifier.size(32.dp)) else Spacer(Modifier.size(32.dp))
        Text(Usg.lbl(c, p), Modifier.weight(1f).padding(start = 12.dp))
        end()
    }
}

@Composable
fun Pick(cur: List<String>, done: () -> Unit) {
    val c = LocalContext.current
    val all by produceState(listOf<Pair<String, String>>()) { value = withContext(Dispatchers.IO) { apps(c) } }
    var sel by remember { mutableStateOf(cur.toSet()) }
    fun tg(p: String) { sel = if (p in sel) sel - p else sel + p }

    AlertDialog(onDismissRequest = done,
        title = { Text("Choose apps to block") },
        text = {
            if (all.isEmpty()) CircularProgressIndicator()
            else LazyColumn(Modifier.heightIn(max = 400.dp)) {
                items(all, key = { it.first }) { (p, _) ->
                    Box(Modifier.clickable { tg(p) }.padding(vertical = 4.dp)) {
                        AppRow(p) { Checkbox(p in sel, { tg(p) }) }
                    }
                }
            }
        },
        confirmButton = { TextButton({ Lk.apps(sel.toList()); done() }) { Text("Save") } },
        dismissButton = { TextButton(done) { Text("Cancel") } })
}
