package com.example.lock_in.wrk

import com.example.lock_in.data.ExSt
import com.example.lock_in.data.Rtn
import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.Locale

data class Cat(@SerializedName("id") val id: Int?, @SerializedName("name") val nm: String?)

data class Pg<T>(
  @SerializedName("count") val cnt: Int?,
  @SerializedName("next")  val nx: String?,
  @SerializedName("results") val rs: List<T>?
)

data class Tr(@SerializedName("name") val nm: String?,@SerializedName("language") val lg: Int?)
data class Eq(@SerializedName("name") val nm: String?)
data class Im(@SerializedName("image") val url: String?)

data class ExI(
    @SerializedName("id") val id: Int?,
    @SerializedName("category") val cat: Cat?,
    @SerializedName("equipment")   val eq: List<Eq>?,
    @SerializedName("images") val img: List<Im>?,
    @SerializedName("translations") val trs: List<Tr>?)

data class Xe(val id: Int, val nm: String, val gp: String, val eq: String, val hi: Boolean)

interface WgS {
    @GET("exercisecategory/")
    suspend fun cts(@Query("format") fmt: String = "json"): Pg<Cat>

    @GET("exerciseinfo/") suspend fun exs(@Query("category") ct: Int, @Query("limit") lim: Int = 200, @Query("format") fmt:String="json"): Pg<ExI>
}

object Wg {
  val api: WgS by lazy {
      Retrofit.Builder().baseUrl("https://wger.de/api/v2/")
          .addConverterFactory(GsonConverterFactory.create()).build().create(WgS::class.java)
  }
}

fun ExI.tx(): Xe? {
    val en = trs?.firstOrNull { it.lg == 2 && !it.nm.isNullOrBlank() }?.nm?.trim() ?: return null
    val ix = id ?: return null
    return Xe(ix, en.replaceFirstChar { it.uppercase() }, cat?.nm ?: "", eq?.mapNotNull { it.nm }?.joinToString(", ") ?: "", !img.isNullOrEmpty())
}

fun sr(gp: String) = when (gp.lowercase()) { "abs", "calves" -> 3 to 15 ; "cardio" -> 1 to 20 ; else -> 3 to 10 }

fun pre(gp: String, ls: List<Xe>, mx: Int = 6): Rtn {
  val (st, rp) = sr(gp)
  val pk = ls.sortedWith(compareByDescending<Xe> { it.hi }.thenBy { it.id }).take(mx)
  return Rtn(nm = "$gp day", grp = gp, pre = true, ex = pk.map { ExSt(it.id.toString(), it.nm, st, rp, 0.0) })
}

// pm = minutes per set from the user's reward settings
fun ern(ds: Int, pm: Int = 2) = (ds*pm).coerceIn(0, 60)

fun fw(dd: Double) = if (dd % 1.0 == 0.0) dd.toLong().toString() else String.format(Locale.US, "%.1f", dd)
