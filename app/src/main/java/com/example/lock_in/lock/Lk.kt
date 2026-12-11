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

object Lk {
    private fun usr() = FirebaseAuth.getInstance().currentUser?.uid?.let { FirebaseFirestore.getInstance().collection(Db.USR).document(it) }
    private fun doc() = usr()?.collection(Db.LOCK)?.document("cfg")

    fun start(c: Context) {
        if (!Usg.has(c) || !Usg.ovl(c)) return
        doc()?.get()?.addOnSuccessListener {
            if (it.getBoolean("on") == true) ContextCompat.startForegroundService(c, Intent(c, LkSvc::class.java))
        }
    }

    fun lsn(cb: (LCfg) -> Unit): ListenerRegistration? = doc()?.addSnapshotListener { s, _ ->
        cb(s?.toObject(LCfg::class.java) ?: LCfg())
    }

    fun on(v: Boolean) { doc()?.set(mapOf("on" to v, "ts" to System.currentTimeMillis()), SetOptions.merge()) }
    fun apps(l: List<String>) { doc()?.set(mapOf("apps" to l, "ts" to System.currentTimeMillis()), SetOptions.merge()) }
    fun rew(f: String, v: Int) { doc()?.set(mapOf(f to v, "ts" to System.currentTimeMillis()), SetOptions.merge()) }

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
