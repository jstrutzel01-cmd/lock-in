package com.example.lock_in.data

import android.content.Context
import androidx.core.content.edit
import com.google.firebase.firestore.FirebaseFirestore

object Prf {
    private const val F = "lockin_profile"
    private fun sp(c: Context) = c.getSharedPreferences(F, Context.MODE_PRIVATE)
    private fun doc(id: String) = FirebaseFirestore.getInstance().collection(Db.USR).document(id)

    // Saves on the phone and in Firestore
    fun sv(c: Context, u: Usr) { loc(c, u); doc(u.uid).set(u) }

    // Copies the Firestore profile to this phone if it isn't here yet (e.g. signing in on a new device)
    fun pull(c: Context, id: String, cb: () -> Unit) {
        if (ok(c, id)) return cb()
        doc(id).get().addOnCompleteListener { t ->
            if (t.isSuccessful) t.result.toObject(Usr::class.java)?.let { loc(c, it) }
            cb()
        }
    }

    private fun loc(c: Context, u: Usr) = sp(c).edit {
        putString("uid", u.uid); putString("nm", u.nm); putString("em",u.em)
        putInt("age", u.age); putString("sex", u.sex)
        putFloat("ht", u.ht.toFloat())
        putFloat("wt", u.wt.toFloat())
        putString("act",u.act);putString("goal",u.goal)
        putInt("kcal", u.kcal); putInt("pro", u.pro); putInt("carb", u.carb); putInt("fat", u.fat)
        putBoolean("onb", u.onb); putLong("ts", u.ts)
    }

    fun ld(c: Context): Usr? {
        val s = sp(c)
        val id = s.getString("uid", null) ?: return null
        return Usr(id, s.getString("nm","")!!, s.getString("em","")!!, s.getInt("age",0), s.getString("sex","M")!!,
            s.getFloat("ht",0f).toDouble(), s.getFloat("wt", 0f).toDouble(),
            s.getString("act","MOD")!!, s.getString("goal","KEEP")!!,
            s.getInt("kcal",0), s.getInt("pro",0), s.getInt("carb",0), s.getInt("fat",0),
            s.getBoolean("onb",false), s.getLong("ts",0))
    }

    fun ok(c: Context, id: String) : Boolean {
        val u = ld(c) ?: return false
        return u.uid == id && u.onb
    }
    fun clr(c: Context) = sp(c).edit { clear() }
}
