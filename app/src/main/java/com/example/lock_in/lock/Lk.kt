package com.example.lock_in.lock

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.lock_in.data.Cred
import com.example.lock_in.data.Db
import com.example.lock_in.data.LCfg
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

// users/{uid}/lock/cfg. Workouts and meals add to bank here too
object Lk {
    private fun usr() = FirebaseAuth.getInstance().currentUser?.uid?.let { FirebaseFirestore.getInstance().collection(Db.USR).document(it) }
    private fun doc() = usr()?.collection(Db.LOCK)?.document("cfg")

    // Starts the lock service if locking is on and permissions are granted (used when the app opens)
    fun start(c: Context) {
        if (!Usg.has(c) || !Usg.ovl(c)) return
        doc()?.get()?.addOnSuccessListener {
            if (it.getBoolean("on") == true) ContextCompat.startForegroundService(c, Intent(c, LkSvc::class.java))
        }
    }

    // Calls cb with the current settings and again whenever they change
    fun lsn(cb: (LCfg) -> Unit): ListenerRegistration? = doc()?.addSnapshotListener { s, _ ->
        cb(s?.toObject(LCfg::class.java) ?: LCfg())
    }

    // Merge so only this field changes and bank is left alone
    fun on(v: Boolean) { doc()?.set(mapOf("on" to v, "ts" to System.currentTimeMillis()), SetOptions.merge()) }
    fun apps(l: List<String>) { doc()?.set(mapOf("apps" to l, "ts" to System.currentTimeMillis()), SetOptions.merge()) }
    // Reward settings, f is "wkm" or "nutm"
    fun rew(f: String, v: Int) { doc()?.set(mapOf(f to v, "ts" to System.currentTimeMillis()), SetOptions.merge()) }

    // Takes 1 minute out of time bank and logs it in credits
    fun spend(p: String) {
        val u = usr() ?: return
        val now = System.currentTimeMillis()
        val cr = u.collection(Db.CRED).document()
        FirebaseFirestore.getInstance().batch()
            .set(u.collection(Db.LOCK).document("cfg"), mapOf("bank" to FieldValue.increment(-1), "ts" to now), SetOptions.merge())
            .set(cr, Cred(cr.id, -1, "use", p, now))
            .commit()
    }
}
