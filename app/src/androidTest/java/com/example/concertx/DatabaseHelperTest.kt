package com.example.concertx

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.model.Concert
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseHelperTest {

    private lateinit var dbHelper: DatabaseHelper

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        dbHelper = DatabaseHelper(context)
    }

    @After
    fun tearDown() {
        dbHelper.close()
    }

    @Test
    fun database_saveAndGetConcertById_isCorrect() {
        val testConcert = Concert(
            concertId = 999,
            title = "Test Concert Tour",
            artist = "Test Artist",
            venue = "Test Venue",
            city = "Test City",
            latitude = -6.1234,
            longitude = 106.5678,
            date = "2026-12-31",
            price = 500000,
            image = "test_image",
            description = "Test Description",
            stock = 50
        )

        dbHelper.saveConcerts(listOf(testConcert))

        val retrieved = dbHelper.getConcertById(999)
        assertNotNull(retrieved)
        assertEquals(999, retrieved?.concertId)
        assertEquals("Test Concert Tour", retrieved?.title)
        assertEquals("Test Artist", retrieved?.artist)
        assertEquals(-6.1234, retrieved?.latitude ?: 0.0, 0.0001)
        assertEquals(500000, retrieved?.price)
        assertEquals(50, retrieved?.stock)
    }

    @Test
    fun database_getConcertById_notFound_returnsNull() {
        val retrieved = dbHelper.getConcertById(-999)
        assertNull(retrieved)
    }

    @Test
    fun database_searchConcerts_matchesTitleArtistCity() {
        val testConcert = Concert(
            concertId = 997,
            title = "Zzsearch Unique Tour",
            artist = "Qqartist",
            venue = "Test Venue",
            city = "Xxcity",
            date = "2026-12-31",
            price = 100000,
            description = "Test Description",
            stock = 5
        )
        dbHelper.saveConcerts(listOf(testConcert))

        assertTrue(dbHelper.searchConcerts("zzSEARCH").any { it.concertId == 997 })
        assertTrue(dbHelper.searchConcerts("qqart").any { it.concertId == 997 })
        assertTrue(dbHelper.searchConcerts("xxCity").any { it.concertId == 997 })
        assertTrue(dbHelper.searchConcerts("no-such-concert-keyword").isEmpty())
    }

    @Test
    fun database_getUserById_returnsProfileData() {
        val uniqueUser = "profile_user_${System.currentTimeMillis()}"
        assertTrue(dbHelper.registerUser("profile@example.com", uniqueUser, "081298765432", "password123"))
        val userId = dbHelper.getUserId(uniqueUser)

        val user = dbHelper.getUserById(userId)
        assertNotNull(user)
        assertEquals(uniqueUser, user?.username)
        assertEquals("profile@example.com", user?.email)
        assertEquals("081298765432", user?.phoneNumber)

        assertNull(dbHelper.getUserById(-1))
    }

    @Test
    fun database_transactionCrud_worksAndUpdatesStock() {
        val uniqueUser = "tx_user_${System.currentTimeMillis()}"
        assertTrue(dbHelper.registerUser("tx@example.com", uniqueUser, "081234567890", "password123"))
        val userId = dbHelper.getUserId(uniqueUser)
        assertTrue(userId > 0)

        val testConcert = Concert(
            concertId = 998,
            title = "Transaction Test Concert",
            artist = "Test Artist",
            venue = "Indonesia Arena",
            city = "Jakarta",
            latitude = -6.2153,
            longitude = 106.8036,
            date = "2026-12-31",
            price = 500000,
            image = "",
            description = "Test Description",
            stock = 10
        )
        dbHelper.saveConcerts(listOf(testConcert))

        assertFalse(dbHelper.purchaseTickets(userId, 998, 11))
        assertTrue(dbHelper.purchaseTickets(userId, 998, 3))

        val updatedConcert = dbHelper.getConcertById(998)
        assertEquals(7, updatedConcert?.stock)

        val transactions = dbHelper.getTransactionsByUserId(userId)
        assertEquals(1, transactions.size)
        val txId = transactions.first().transactionId
        assertEquals(3, transactions.first().quantity)

        assertTrue(dbHelper.updateTransactionQuantity(txId, 5))
        assertEquals(5, dbHelper.getTransactionsByUserId(userId).first().quantity)

        assertTrue(dbHelper.deleteTransaction(txId))
        assertTrue(dbHelper.getTransactionsByUserId(userId).isEmpty())
    }
}
