package com.example.lock_in.lock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.example.lock_in.MainActivity
import com.example.lock_in.data.LCfg
import com.google.firebase.firestore.ListenerRegistration

// Runs while locking is on. Checks the open app every second and shows the lock screen if it's blocked and there are no minutes left
class LkSvc : Service() {
    private val CH = "lock"
    private var cfg = LCfg()
    private var l: ListenerRegistration? = null
    private var cur: String? = null
    private var sec = 0
    private lateinit var n: Notification
    private val h = Handler(Looper.getMainLooper())
    private val tick = object : Runnable { override fun run() { chk(); h.postDelayed(this, 1000) } }

    override fun onBind(i: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26)
            getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CH, "Lock", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        n = NotificationCompat.Builder(this, CH).setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle("Lock-In is watching your blocked apps").setContentIntent(pi).setOngoing(true).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE) else startForeground(1, n)

        // Stops when locking is turned off or the user signs out
        l = Lk.lsn { cfg = it; if (!it.on) stopSelf() }
        if (l == null) { stopSelf(); return }
        cur = Usg.top(this)
        h.post(tick)
    }

    // Post the notification again in case notifications were just turned on
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        getSystemService(NotificationManager::class.java).notify(1, n)
        return START_NOT_STICKY
    }

    private fun chk() {
        // Most recent app opened in the last few seconds, otherwise keep the last one we saw
        Usg.rec(this, 5000).firstOrNull()?.let { cur = it.first }
        val p = cur ?: return
        // Screen off shouldnt count as using the app
        if (!getSystemService(PowerManager::class.java).isInteractive) return
        if (!cfg.on || p !in cfg.apps) return
        if (cfg.bank <= 0) {
            startActivity(Intent(this, LkAct::class.java).putExtra("p", p).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        // Every 60 seconds in a blocked app costs 1 minute
        if (++sec >= 60) { sec = 0; Lk.spend(p) }
    }

    override fun onDestroy() { h.removeCallbacks(tick); l?.remove(); super.onDestroy() }
}
