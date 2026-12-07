package com.example.lock_in.wrk

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.lock_in.data.ExSt
import com.example.lock_in.data.LCfg
import com.example.lock_in.data.Rtn
import com.example.lock_in.data.Wkt
import com.example.lock_in.lock.Lk
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class Sc {
  data object Ls : Sc()
  data class Pr(val ct: Cat) : Sc()
  data class Bd(val rt: Rtn?) : Sc()
  data class Go(val rt: Rtn) : Sc()
}

@Composable
fun Wrk(vm: WkVm = viewModel()) {
    var sc by remember { mutableStateOf<Sc>(Sc.Ls) }
    LaunchedEffect(Unit) { vm.ldC(); vm.lsn() }
    BackHandler(sc != Sc.Ls && sc !is Sc.Go) { sc = Sc.Ls }
    when (val cu = sc) {
        is Sc.Ls -> Lst(vm, { sc = Sc.Pr(it) }, { sc = Sc.Bd(it) }, { sc = Sc.Go(it) })
        is Sc.Pr -> Prs(cu.ct, vm, { sc = Sc.Ls }, { sc = Sc.Go(it) }, { sc = Sc.Bd(it) })
        is Sc.Bd -> Bld(cu.rt, vm) { sc = Sc.Ls }
        is Sc.Go ->  Ses(cu.rt, vm) { sc = Sc.Ls }
    }
}

@Composable
private fun Lst(vm: WkVm, pr: (Cat) -> Unit, bd: (Rtn?) -> Unit, go: (Rtn) -> Unit) {
    val cts by vm.cts.collectAsState()
    val rts by vm.rts.collectAsState()
    val hst by vm.hst.collectAsState()
    val ld by vm.ld.collectAsState()
    val err by vm.err.collectAsState()
    var del by remember { mutableStateOf<Rtn?>(null) }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Workouts", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                Button({ bd(null) }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("New routine") }
            }
        }
        item { Sec("Presets by muscle group") }
        if (cts.isEmpty()) item {
            if (ld) CircularProgressIndicator()
            else Row(verticalAlignment = Alignment.CenterVertically) { Text(err ?: "Nothing here yet", Modifier.weight(1f)); TextButton({ vm.ldC() }) { Text("Retry") } }
        }
        items(cts.chunked(2)) { rw ->
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rw.forEach { ct ->
                Card(Modifier.weight(1f).clickable { pr(ct) }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(ct.nm ?: "", fontWeight = FontWeight.SemiBold)
                        Text("Preset", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (rw.size == 1) Spacer(Modifier.weight(1f))
          }
        }

        item { Sec("My routines") }
        if (rts.isEmpty()) item { Text("No routines yet. Tap New routine or save a preset.", style = MaterialTheme.typography.bodyMedium) }
        items(rts, key = { it.id }) { rt -> RCd(rt, { go(rt) }, { bd(rt) }, { del = rt }) }

        item { Sec("History") }
        if (hst.isEmpty()) item { Text("No workouts yet.") }
        items(hst, key = { it.id }) { HCd(it) }
    }

    del?.let { rt ->
        AlertDialog(onDismissRequest = { del = null },
            confirmButton = { TextButton({ vm.dlR(rt.id); del = null }) { Text("Delete") } },
            dismissButton = { TextButton({ del = null }) { Text("Cancel") } },
            title = { Text("Delete routine?") }, text = { Text(rt.nm) })
    }
}

@Composable
private fun Sec(tx: String) = Text(tx, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium)

@Composable
private fun RCd(rt: Rtn, go: () -> Unit, ed: () -> Unit, dl: () -> Unit) {
  Card(Modifier.fillMaxWidth()) {
    Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(rt.nm, fontWeight = FontWeight.SemiBold)
            Text("${rt.ex.size} exercises", style = MaterialTheme.typography.bodySmall)
        }
        IconButton(ed) { Icon(Icons.Default.Edit, "Edit") }
        IconButton(dl) { Icon(Icons.Default.Delete, "Delete") }
        FilledTonalButton(go) { Text("Start") }
    }
  }
}

@Composable
private fun HCd(wk: Wkt) {
    val ss = wk.ex.sumOf { it.sets }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row { Text(wk.nm, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Text("+${wk.earn} min", color = MaterialTheme.colorScheme.primary) }
            Text("${wk.day}  |  ${wk.min} min  |  $ss sets", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Prs(ct: Cat, vm: WkVm, bk: () -> Unit, go: (Rtn) -> Unit, ed: (Rtn) -> Unit) {
    val cx = LocalContext.current
    val mp by vm.exs.collectAsState()
    val err by vm.err.collectAsState()
    val cid = ct.id ?: 0
    LaunchedEffect(cid) { vm.ldE(cid) }
    val ls = mp[cid]
    val rt = remember(ls) { ls?.let { pre(ct.nm ?: "Full body", it) } }

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { TextButton(bk) { Text("< Back") } }
        item { Text("${ct.nm ?: ""} preset", style = MaterialTheme.typography.headlineSmall) }
        if (rt == null) item {
            if (err != null) Row(verticalAlignment = Alignment.CenterVertically) { Text(err!!, Modifier.weight(1f)); TextButton({ vm.ldE(cid) }) { Text("Retry") } }
            else CircularProgressIndicator()
        } else if (rt.ex.isEmpty()) item { Text("No exercises found for this group.") }
        else {
            items(rt.ex) { ex ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp)) { Text(ex.nm, Modifier.weight(1f)); Text("${ex.sets} x ${ex.reps}") }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ go(rt) }, Modifier.weight(1f)) { Text("Start") }
                    OutlinedButton({ vm.svR(rt); Toast.makeText(cx, "Saved to My routines", Toast.LENGTH_SHORT).show() }, Modifier.weight(1f)) { Text("Save") }
                    OutlinedButton({ ed(rt) }, Modifier.weight(1f)) { Text("Edit") }
                }
            }
        }
    }
}

private class Br(ex: ExSt) {
    val eid = ex.eid
    val nm = ex.nm
    var st by mutableStateOf(ex.sets.toString())
    var rp by mutableStateOf(ex.reps.toString())
    var wt by mutableStateOf(if (ex.wt > 0) fw(ex.wt) else "")
    fun exs() = ExSt(eid, nm, st.toIntOrNull()?.coerceIn(1, 20) ?: 3, rp.toIntOrNull()?.coerceIn(1,100) ?: 10, wt.toDoubleOrNull() ?: 0.0)
}

@Composable
private fun Bld(src: Rtn?, vm: WkVm, bk: () -> Unit) {
    val cx = LocalContext.current
    val cts by vm.cts.collectAsState()
    val mp by vm.exs.collectAsState()
    var nm by remember { mutableStateOf(src?.nm ?: "") }
    val ls = remember { mutableStateListOf<Br>().apply { src?.ex?.forEach { add(Br(it)) } } }
    var cid by remember { mutableStateOf(cts.firstOrNull()?.id) }
    var qy by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.ldC() }
    LaunchedEffect(cts) { if (cid == null) cid = cts.firstOrNull()?.id }
    LaunchedEffect(cid) { cid?.let { vm.ldE(it) } }
    val ci = cid
    val all = if (ci == null) null else mp[ci]
    val pool = all.orEmpty().filter { qy.isBlank() || it.nm.contains(qy.trim(), true) }.take(40)

    LazyColumn(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(bk) { Text("< Back") }
                Spacer(Modifier.weight(1f))
                Button({
                    vm.svR(Rtn(id = src?.id ?: "", nm = nm.trim(), grp = "Custom", ex = ls.map { it.exs() }))
                    Toast.makeText(cx, "Routine saved", Toast.LENGTH_SHORT).show()
                    bk()
                }, enabled = nm.isNotBlank() && ls.isNotEmpty()) { Text("Save") }
            }
        }
        item { Text(if (src?.id.isNullOrEmpty()) "New routine" else "Edit routine", style = MaterialTheme.typography.headlineSmall) }
        item { OutlinedTextField(nm, { nm = it }, Modifier.fillMaxWidth(), label = { Text("Routine name") }, singleLine = true) }
        item { Text("Exercises (${ls.size})", style = MaterialTheme.typography.titleMedium) }
        if (ls.isEmpty()) item { Text("Pick a muscle group below and add some exercises.", style = MaterialTheme.typography.bodySmall) }
        itemsIndexed(ls) { ix, br ->
            Card(Modifier.fillMaxWidth()) {
              Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(br.nm, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    IconButton({ ls.removeAt(ix) }) { Icon(Icons.Default.Close, "Remove") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NF(br.st, { br.st = it }, "Sets", Modifier.weight(1f))
                    NF(br.rp, { br.rp = it }, "Reps", Modifier.weight(1f))
                    NF(br.wt, { br.wt = it }, "lb", Modifier.weight(1f), true)
                }
              }
            }
        }

        item { Text("Add exercises", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium) }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(cts) { ct -> FilterChip(cid == ct.id, { cid = ct.id }, { Text(ct.nm ?: "") }) }
            }
        }
        item { OutlinedTextField(qy, { qy = it }, Modifier.fillMaxWidth(), label = { Text("Search") }, singleLine = true) }
        if (ci != null && all == null) item { CircularProgressIndicator() }
        items(pool, key = { it.id }) { xe ->
            val has = ls.any { it.eid == xe.id.toString() }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(xe.nm)
                    if (xe.eq.isNotBlank()) Text(xe.eq, style = MaterialTheme.typography.bodySmall)
                }
                if (has) Icon(Icons.Default.Check, "Added")
                else IconButton({ val (st, rp) = sr(xe.gp); ls.add(Br(ExSt(xe.id.toString(), xe.nm, st, rp, 0.0))) }) { Icon(Icons.Default.Add, "Add") }
            }
        }
    }
}

private class St(ir: Int, iw: Double) {
    var rp by mutableStateOf(ir.toString())
    var wt by mutableStateOf(if (iw > 0) fw(iw) else "")
    var dn by mutableStateOf(false)
}

private class En(val ex: ExSt) {
    val ss = mutableStateListOf<St>().apply { repeat(ex.sets.coerceAtLeast(1)) { add(St(ex.reps, ex.wt)) } }
}

@Composable
private fun Ses(rt: Rtn, vm: WkVm, bk: () -> Unit) {
    val cx = LocalContext.current
    val ens = remember(rt) { rt.ex.map { En(it) } }
    val beg = remember { System.currentTimeMillis() }
    var now by remember { mutableStateOf(beg) }
    var qt by remember { mutableStateOf(false) }
    var end by remember { mutableStateOf(false) }
    var won by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    // Minutes per set from the user's reward settings on the Lock tab
    var pm by remember { mutableStateOf(LCfg().wkm) }
    DisposableEffect(Unit) {
        val l = Lk.lsn { pm = it.wkm }
        onDispose { l?.remove() }
    }
    val dn = ens.sumOf { en -> en.ss.count { it.dn } }
    val tot = ens.sumOf { it.ss.size }
    BackHandler { if (dn == 0) bk() else qt = true }

    fun sav() {
        val ts = System.currentTimeMillis()
        val ex = ens.mapNotNull { en ->
            val ok = en.ss.filter { it.dn }
            if (ok.isEmpty()) null
            else en.ex.copy(sets = ok.size, reps = ok.maxOf { it.rp.toIntOrNull() ?: 0 }, wt = ok.maxOf { it.wt.toDoubleOrNull() ?: 0.0 })
        }
        val ea = ern(dn, pm)
        vm.fin(Wkt(rid = rt.id, nm = rt.nm, day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(ts)),
            min = ((ts - beg) / 60000).toInt().coerceAtLeast(1), ex = ex, earn = ea, ts = ts))
        won = ea
    }

    Column(Modifier.fillMaxSize()) {
      Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
          Column(Modifier.weight(1f)) {
              Text(rt.nm, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
              Text("$dn of $tot sets  |  +${ern(dn, pm)} min screen time", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
          }
          Text(tm(now - beg), style = MaterialTheme.typography.titleLarge)
      }
      LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Spacer(Modifier.height(2.dp)) }
        items(ens) { en ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(en.ex.nm, fontWeight = FontWeight.SemiBold)
                    en.ss.forEachIndexed { ix, se ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Set ${ix + 1}", Modifier.width(48.dp))
                            NF(se.rp, { se.rp = it }, "Reps", Modifier.weight(1f))
                            NF(se.wt, { se.wt = it }, "lb", Modifier.weight(1f), true)
                            Checkbox(se.dn, { se.dn = it })
                        }
                    }
                    TextButton({
                        val lt = en.ss.lastOrNull()
                        en.ss.add(St(lt?.rp?.toIntOrNull() ?: en.ex.reps, lt?.wt?.toDoubleOrNull() ?: en.ex.wt))
                    }) { Text("+ Add set") }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
      }
      HorizontalDivider()
      Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedButton({ if (dn == 0) bk() else qt = true }, Modifier.weight(1f)) { Text("Quit") }
          Button({
              when {
                  dn == 0 -> Toast.makeText(cx, "Check off the sets you did first", Toast.LENGTH_SHORT).show()
                  dn < tot -> end = true
                  else -> sav()
              }
          }, Modifier.weight(1f)) { Text(if (dn in 1 until tot) "Finish early" else "Finish") }
      }
    }

    if (qt) AlertDialog(onDismissRequest = { qt = false },
        title = { Text("Quit workout?") },
        text = { Text("You did $dn of $tot sets. Save them and earn ${ern(dn, pm)} min, or quit without saving.") },
        confirmButton = {
            Row {
                TextButton({ qt = false; bk() }) { Text("Don't save", color = MaterialTheme.colorScheme.error) }
                TextButton({ qt = false; sav() }) { Text("Save") }
            }
        },
        dismissButton = { TextButton({ qt = false }) { Text("Keep going") } })

    if (end) AlertDialog(onDismissRequest = { end = false },
        title = { Text("Finish early?") },
        text = { Text("You did $dn of $tot sets. You'll earn ${ern(dn, pm)} min of screen time.") },
        confirmButton = { TextButton({ end = false; sav() }) { Text("Save & finish") } },
        dismissButton = { TextButton({ end = false }) { Text("Keep going") } })

    won?.let { mn ->
        AlertDialog(onDismissRequest = { won = null; bk() },
            confirmButton = { TextButton({ won = null; bk() }) { Text("Nice") } },
            title = { Text("Workout saved") }, text = { Text("You earned $mn minutes of screen time.") })
    }
}

@Composable
private fun NF(vl: String, on: (String) -> Unit, lb: String, md: Modifier = Modifier, dec: Boolean = false) =
    OutlinedTextField(vl, { tx -> on(tx.filter { it.isDigit() || (dec && it == '.') }.take(5)) }, md, label = { Text(lb) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (dec) KeyboardType.Decimal else KeyboardType.Number))

private fun tm(ms: Long): String { val sx = ms / 1000; return "%d:%02d".format(sx / 60, sx % 60) }
