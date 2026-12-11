// CookForge — test della lettura dei dati del server e della lista ingredienti. © Roberto Di Flumeri
package com.cookforge.app

import com.cookforge.app.dati.Bozza
import com.cookforge.app.dati.Ingrediente
import com.cookforge.app.dati.Lettore
import com.cookforge.app.dati.ListaIngredienti
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelliTest {
    @Test
    fun divideGliIngredientiScritti() {
        assertEquals(listOf("zucchine", "uova", "parmigiano"), ListaIngredienti.dividi("Zucchine, uova e parmigiano"))
        assertEquals(listOf("pasta", "pomodori"), ListaIngredienti.dividi("pasta; pomodori\n pasta"))
        assertEquals(emptyList<String>(), ListaIngredienti.dividi(" , ; "))
    }

    @Test
    fun aggiungeSenzaDoppioni() {
        assertEquals(listOf("uova", "zucchine"), ListaIngredienti.aggiungi(listOf("uova"), listOf("Zucchine", "uova", " ")))
    }

    @Test
    fun leggeUnaRicettaDelServer() {
        val o = JSONObject(
            """{"id":7,"title":"Frittata","intro":"Veloce","photo":null,"minutes":20,"servings":2,"difficulty":"facile",
            "tags":["vegetariana","veloce"],"ai_assisted":true,"likes":3,"cooked":5,"week_cooked":null,"comments":1,
            "author":{"id":3,"name":"Roberto","avatar":null},"liked":true,"favorite":false,"cooked_today":false,
            "url":"https://www.aiforge-community.it/cookforge/ricetta/7-frittata","match":2,
            "ingredients":[{"name":"zucchine","qty":"300 g"},{"name":"","qty":"x"}],"steps":["Taglia",""],"mine":true}""",
        )
        val r = Lettore.ricetta(o)
        assertEquals("Frittata", r.titolo)
        assertNull(r.foto)
        assertNull(r.cucinataSettimana)
        assertEquals(2, r.corrispondenze)
        assertEquals(listOf(Ingrediente("zucchine", "300 g")), r.ingredienti)
        assertEquals(listOf("Taglia"), r.passaggi)
        assertTrue(r.conIa && r.piace && r.mia)
        assertEquals("Roberto", r.autore.nome)
    }

    @Test
    fun bozzaDellIaResta() {
        val b = Lettore.bozzaIa(JSONObject("""{"title":"Pasta","difficulty":"impossibile","servings":0,"ingredients":[],"steps":["Cuoci"]}"""))
        assertTrue(b.conIa)
        assertEquals("facile", b.difficolta)
        assertEquals(2, b.porzioni)
        assertEquals(listOf(Ingrediente("")), b.ingredienti)
    }

    @Test
    fun jsonDaInviareScartaLeRigheVuote() {
        val j = Lettore.json(Bozza(titolo = " Torta ", ingredienti = listOf(Ingrediente("farina", "200 g"), Ingrediente(" ")), passaggi = listOf("Impasta", " ")))
        assertEquals("Torta", j.getString("title"))
        assertEquals(1, j.getJSONArray("ingredients").length())
        assertEquals(1, j.getJSONArray("steps").length())
        assertFalse(j.has("id"))
        assertFalse(j.getBoolean("ai_assisted"))
    }
}
