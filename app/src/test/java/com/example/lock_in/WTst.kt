package com.example.lock_in

import com.example.lock_in.wrk.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.*
import org.junit.Test

class WTst {

    private val js = """
    {"count":2,"next":null,"previous":null,"results":[
      {"id":192,"uuid":"ab","category":{"id":11,"name":"Chest"},
       "muscles":[{"id":4,"name":"Pectoralis major","name_en":"Chest","is_front":true}],
       "equipment":[{"id":1,"name":"Barbell"},{"id":8,"name":"Bench"}],
       "images":[{"id":1,"image":"https://wger.de/media/a.png","is_main":true}],
       "translations":[{"id":5,"name":"Bankdrücken","language":1},{"id":6,"name":"bench press","language":2}]},
      {"id":300,"category":{"id":11,"name":"Chest"},"equipment":[],"images":[],
       "translations":[{"id":7,"name":"Pompes","language":12}]}
    ]}
    """

    @Test fun prs() {
        val pg: Pg<ExI> = Gson().fromJson(js, object : TypeToken<Pg<ExI>>() {}.type)
        assertEquals(2, pg.cnt)
        val xs = pg.rs!!.map { it.tx() }
        assertEquals(Xe(192, "Bench press", "Chest", "Barbell, Bench", true), xs[0])
        assertNull(xs[1])
    }

    @Test fun cat() {
        val pg: Pg<Cat> = Gson().fromJson("""{"count":1,"next":null,"results":[{"id":11,"name":"Chest"}]}""", object : TypeToken<Pg<Cat>>() {}.type)
        assertEquals(Cat(11, "Chest"), pg.rs!![0])
    }

    @Test
    fun pick() {
        val ls = (1..10).map { Xe(it, "Ex $it", "Chest", "", it % 3 == 0) }
        val rt = pre("Chest", ls)
        assertEquals("Chest day", rt.nm)
        assertTrue(rt.pre)
        assertEquals(6, rt.ex.size)
        assertEquals(listOf("3", "6", "9", "1", "2", "4"), rt.ex.map { it.eid })
        assertTrue(rt.ex.all { it.sets == 3 && it.reps == 10 })
    }

    @Test fun reps() {
        assertEquals(3 to 15, sr("Abs")); assertEquals(1 to 20, sr("Cardio"))
        assertEquals(3 to 10, sr("Back"))
    }

    @Test
    fun earn() {
        assertEquals(0, ern(0))
        assertEquals(24, ern(12))
        assertEquals(60, ern(45))
    }

    @Test fun fmt() {
        assertEquals("135", fw(135.0)); assertEquals("22.5", fw(22.5))
    }
}
