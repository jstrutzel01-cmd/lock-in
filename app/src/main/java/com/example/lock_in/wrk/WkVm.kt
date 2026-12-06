package com.example.lock_in.wrk

import androidx.lifecycle.ViewModel
import com.example.lock_in.data.Cred
import com.example.lock_in.data.Db
import com.example.lock_in.data.Rtn
import com.example.lock_in.data.Wkt
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class WkVm : ViewModel() {
    private val db = FirebaseFirestore.getInstance()
    private val au = FirebaseAuth.getInstance()
    private val sc = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lr: ListenerRegistration? = null
    private var lh: ListenerRegistration?=null

    val cts = MutableStateFlow<List<Cat>>(listOf())
    val exs = MutableStateFlow<Map<Int, List<Xe>>>(mapOf())
    val rts = MutableStateFlow<List<Rtn>>(listOf())
    val hst = MutableStateFlow<List<Wkt>>(listOf())
    val ld  = MutableStateFlow(false)
    val err = MutableStateFlow<String?>(null)

    private fun ur(): DocumentReference? = au.currentUser?.uid?.let { db.collection(Db.USR).document(it) }

    fun ldC() {
        if (cts.value.isNotEmpty() || ld.value) return
        ld.value = true; err.value = null
        sc.launch {
            try { cts.value = Wg.api.cts().rs.orEmpty().filter { it.id != null && !it.nm.isNullOrBlank() }.sortedBy { it.nm } }
            catch (ex: Exception) { err.value = "Couldn't load workouts, check your internet" }
            ld.value = false
        }
    }

    fun ldE(ct: Int) {
        if (exs.value.containsKey(ct)) return
        err.value = null
        sc.launch {
          try {
              val ls = Wg.api.exs(ct).rs.orEmpty().mapNotNull { it.tx() }.distinctBy { it.nm.lowercase() }.sortedBy { it.nm }
              exs.value = exs.value + (ct to ls)
          } catch (ex: Exception) { err.value = "Couldn't load exercises" }
        }
    }

    fun lsn() {
        val uu = ur() ?: return
        if (lr == null) lr = uu.collection(Db.RTN).addSnapshotListener { sn, er ->
            if (er != null) { err.value = er.message; return@addSnapshotListener }
            rts.value = sn?.documents?.mapNotNull { dc -> dc.toObject(Rtn::class.java)?.copy(id = dc.id) }.orEmpty().sortedBy { it.nm.lowercase() }
        }
        if (lh == null) lh = uu.collection(Db.WKT).orderBy("ts", Query.Direction.DESCENDING).limit(30)
            .addSnapshotListener { sn, er ->
                if (er != null) return@addSnapshotListener
                hst.value = sn?.documents?.mapNotNull { dc -> dc.toObject(Wkt::class.java)?.copy(id = dc.id) }.orEmpty()
            }
    }

    fun svR(rt: Rtn) {
        val cl = ur()?.collection(Db.RTN) ?: return
        val dr = if (rt.id.isBlank()) cl.document() else cl.document(rt.id)
        dr.set(rt.copy(id = dr.id, pre = false)).addOnFailureListener { err.value = "Couldn't save routine" }
    }

    fun dlR(id: String) {
        if (id.isBlank()) return
        ur()?.collection(Db.RTN)?.document(id)?.delete()
    }

    fun fin(wk: Wkt) {
        val uu = ur() ?: return
        val wr = uu.collection(Db.WKT).document()
        val bt = db.batch()
        bt.set(wr, wk.copy(id = wr.id))
        if (wk.earn > 0) {
            bt.set(uu.collection(Db.LOCK).document("cfg"), mapOf("bank" to FieldValue.increment(wk.earn.toLong()), "ts" to wk.ts), SetOptions.merge())
            val cr = uu.collection(Db.CRED).document()
            bt.set(cr, Cred(cr.id, wk.earn, "wkt", wr.id, wk.ts))
        }
        bt.commit().addOnFailureListener { err.value = "Couldn't save workout" }
    }

    override fun onCleared() { lr?.remove(); lh?.remove(); sc.cancel() }
}
