package com.example.concertx

import com.example.concertx.model.Concert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.text.NumberFormat
import java.util.Locale

class ConcertUnitTest {

    @Test
    fun concertModel_creation_isCorrect() {
        val concert = Concert(
            concertId = 1,
            title = "Lany: A Beautiful Blur World Tour",
            artist = "Lany",
            venue = "Indonesia Arena",
            city = "Jakarta",
            latitude = -6.2153,
            longitude = 106.8036,
            date = "2026-10-29",
            price = 1500000,
            image = "lany",
            description = "Lany brings their dreamy synth-pop sound to Jakarta.",
            stock = 200
        )

        assertNotNull(concert)
        assertEquals(1, concert.concertId)
        assertEquals("Lany: A Beautiful Blur World Tour", concert.title)
        assertEquals("Lany", concert.artist)
        assertEquals(-6.2153, concert.latitude, 0.0001)
        assertEquals(1500000, concert.price)
        assertEquals(200, concert.stock)
    }

    @Test
    fun concertPrice_rupiahFormatting_isCorrect() {
        val price = 1500000
        val rupiahFormat = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("id").setRegion("ID").build())
        val formattedPrice = rupiahFormat.format(price)

        assertNotNull(formattedPrice)
        assertEquals(true, formattedPrice.contains("1.500.000") || formattedPrice.contains("1,500,000"))
    }
}
