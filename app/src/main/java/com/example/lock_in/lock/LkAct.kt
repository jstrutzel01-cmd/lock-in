package com.example.lock_in.lock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.lock_in.MainActivity
import com.example.lock_in.ui.theme.LTh

// Shown on top of a blocked app when there's no screen time left
class LkAct : ComponentActivity() {
    private var p by mutableStateOf("")

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        p = intent.getStringExtra("p") ?: ""
        //Back goes home so it can't be used to get into the blocked app
        onBackPressedDispatcher.addCallback(this) { home() }
        setContent { LTh { Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) {
                if (p.isNotEmpty()) AppRow(p)
                Text("You're out of screen time", style = MaterialTheme.typography.headlineMedium)
                Text("Finish a workout or hit your nutrition goals in Lock-In to earn more.")
                Button({ startActivity(Intent(this@LkAct, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); finish() }, Modifier.fillMaxWidth()) { Text("Earn time") }
                OutlinedButton({ home() }, Modifier.fillMaxWidth()) { Text("Close") }
            }
        } } }
    }

    override fun onNewIntent(i: Intent) {
        super.onNewIntent(i)
        p = i.getStringExtra("p") ?: p
    }

    private fun home() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
