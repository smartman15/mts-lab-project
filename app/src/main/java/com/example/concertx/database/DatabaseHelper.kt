package com.example.concertx.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues
import com.example.concertx.model.Concert
import com.example.concertx.model.Transaction
import com.example.concertx.model.User

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "ConcertX.db"
        private const val DATABASE_VERSION = 2
    }

    // Enable Foreign Key
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    // Create Database Tables
    override fun onCreate(db: SQLiteDatabase) {

        // Table Users
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS Users (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Email VARCHAR(255),
                Username VARCHAR(255) UNIQUE,
                PhoneNumber VARCHAR(255),
                Password VARCHAR(255)
            )
        """.trimIndent())

        // Table Concerts
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS Concerts (
                ConcertID INTEGER PRIMARY KEY,
                Title VARCHAR(255),
                Artist VARCHAR(255),
                Venue VARCHAR(255),
                City VARCHAR(255),
                Latitude REAL,
                Longitude REAL,
                Date VARCHAR(255),
                Price INTEGER,
                Image VARCHAR(255),
                Description VARCHAR(255),
                Stock INTEGER
            )
        """.trimIndent())

        // Table Transaction
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS "Transaction" (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserID INTEGER,
                ConcertID INTEGER,
                Quantity INTEGER,
                FOREIGN KEY(UserID) REFERENCES Users(UserID),
                FOREIGN KEY(ConcertID) REFERENCES Concerts(ConcertID)
            )
        """.trimIndent())
    }

    // Register User
    fun registerUser(
        email: String,
        username: String,
        phoneNumber: String,
        password: String
    ): Boolean {
        val values = ContentValues().apply {
            put("Email", email)
            put("Username", username)
            put("PhoneNumber", phoneNumber)
            put("Password", password)
        }

        return try {
            writableDatabase.insertOrThrow("Users", null, values)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun checkUsernameExists(username: String): Boolean {
        return readableDatabase.rawQuery(
            "SELECT 1 FROM Users WHERE Username = ?",
            arrayOf(username)
        ).use { cursor ->
            cursor.moveToFirst()
        }
    }

    fun validateUser(username: String, password: String): Boolean {
        return readableDatabase.rawQuery(
            "SELECT 1 FROM Users WHERE Username = ? AND Password = ?",
            arrayOf(username, password)
        ).use { cursor ->
            cursor.moveToFirst()
        }
    }

    fun getUserPhoneNumber(username: String): String? {
        return readableDatabase.rawQuery(
            "SELECT PhoneNumber FROM Users WHERE Username = ?",
            arrayOf(username)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)
            } else {
                null
            }
        }
    }

    fun getUserId(username: String): Int {
        return readableDatabase.rawQuery(
            "SELECT UserID FROM Users WHERE Username = ?",
            arrayOf(username)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getInt(0)
            } else {
                -1
            }
        }
    }

    // Read a single User by UserID (password is not returned)
    fun getUserById(userId: Int): User? {
        return readableDatabase.rawQuery(
            "SELECT UserID, Email, Username, PhoneNumber FROM Users WHERE UserID = ?",
            arrayOf(userId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                User(
                    userId = cursor.getInt(0),
                    email = cursor.getString(1) ?: "",
                    username = cursor.getString(2) ?: "",
                    phoneNumber = cursor.getString(3) ?: ""
                )
            } else {
                null
            }
        }
    }

    // Save Concerts to SQLite Database
    fun saveConcerts(concerts: List<Concert>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (concert in concerts) {
                val values = ContentValues().apply {
                    put("ConcertID", concert.concertId)
                    put("Title", concert.title)
                    put("Artist", concert.artist)
                    put("Venue", concert.venue)
                    put("City", concert.city)
                    put("Latitude", concert.latitude)
                    put("Longitude", concert.longitude)
                    put("Date", concert.date)
                    put("Price", concert.price)
                    put("Image", concert.image)
                    put("Description", concert.description)
                    put("Stock", concert.stock)
                }
                db.insertWithOnConflict("Concerts", null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            db.endTransaction()
        }
    }

    // Read all Concerts from SQLite Database
    fun getAllConcerts(): List<Concert> = queryConcerts("SELECT * FROM Concerts", null)

    // Search cached Concerts by title, artist, or city (case-insensitive, partial match)
    fun searchConcerts(keyword: String): List<Concert> {
        val pattern = "%${keyword.trim()}%"
        return queryConcerts(
            "SELECT * FROM Concerts WHERE Title LIKE ? OR Artist LIKE ? OR City LIKE ?",
            arrayOf(pattern, pattern, pattern)
        )
    }

    private fun queryConcerts(sql: String, args: Array<String>?): List<Concert> {
        val concertList = mutableListOf<Concert>()
        val db = readableDatabase
        val cursor = db.rawQuery(sql, args)
        if (cursor.moveToFirst()) {
            do {
                val concert = Concert(
                    concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID")),
                    title = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
                    artist = cursor.getString(cursor.getColumnIndexOrThrow("Artist")),
                    venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
                    city = cursor.getString(cursor.getColumnIndexOrThrow("City")),
                    latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Latitude")),
                    longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Longitude")),
                    date = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
                    price = cursor.getInt(cursor.getColumnIndexOrThrow("Price")),
                    image = cursor.getString(cursor.getColumnIndexOrThrow("Image")),
                    description = cursor.getString(cursor.getColumnIndexOrThrow("Description")),
                    stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock"))
                )
                concertList.add(concert)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return concertList
    }

    // Read a single Concert by ConcertID from SQLite Database
    fun getConcertById(concertId: Int): Concert? {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM Concerts WHERE ConcertID = ?", arrayOf(concertId.toString()))
        var concert: Concert? = null
        if (cursor.moveToFirst()) {
            concert = Concert(
                concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID")),
                title = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
                artist = cursor.getString(cursor.getColumnIndexOrThrow("Artist")),
                venue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
                city = cursor.getString(cursor.getColumnIndexOrThrow("City")),
                latitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Latitude")),
                longitude = cursor.getDouble(cursor.getColumnIndexOrThrow("Longitude")),
                date = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
                price = cursor.getInt(cursor.getColumnIndexOrThrow("Price")),
                image = cursor.getString(cursor.getColumnIndexOrThrow("Image")),
                description = cursor.getString(cursor.getColumnIndexOrThrow("Description")),
                stock = cursor.getInt(cursor.getColumnIndexOrThrow("Stock"))
            )
        }
        cursor.close()
        return concert
    }

    /**
     * Atomically inserts a ticket transaction and decrements the concert's available stock.
     */
    fun purchaseTickets(userId: Int, concertId: Int, quantity: Int): Boolean {
        if (userId <= 0 || quantity <= 0) return false

        val db = writableDatabase
        db.beginTransaction()
        return try {
            val currentStock = db.rawQuery(
                "SELECT Stock FROM Concerts WHERE ConcertID = ?",
                arrayOf(concertId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else null
            } ?: return false

            if (currentStock < quantity) return false

            val transactionValues = ContentValues().apply {
                put("UserID", userId)
                put("ConcertID", concertId)
                put("Quantity", quantity)
            }
            val insertedId = db.insert(""""Transaction"""", null, transactionValues)
            if (insertedId == -1L) return false

            val stockValues = ContentValues().apply {
                put("Stock", currentStock - quantity)
            }
            val updatedRows = db.update(
                "Concerts",
                stockValues,
                "ConcertID = ?",
                arrayOf(concertId.toString())
            )
            if (updatedRows <= 0) return false

            db.setTransactionSuccessful()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Returns all transactions for the given user joined with concert details.
     */
    fun getTransactionsByUserId(userId: Int): List<Transaction> {
        val transactions = mutableListOf<Transaction>()
        val query = """
            SELECT t.TransactionID, t.UserID, t.ConcertID, t.Quantity,
                   c.Title, c.Venue, c.Date, c.Image
            FROM "Transaction" t
            INNER JOIN Concerts c ON t.ConcertID = c.ConcertID
            WHERE t.UserID = ?
            ORDER BY t.TransactionID DESC
        """.trimIndent()

        readableDatabase.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                transactions += Transaction(
                    transactionId = cursor.getInt(cursor.getColumnIndexOrThrow("TransactionID")),
                    userId = cursor.getInt(cursor.getColumnIndexOrThrow("UserID")),
                    concertId = cursor.getInt(cursor.getColumnIndexOrThrow("ConcertID")),
                    quantity = cursor.getInt(cursor.getColumnIndexOrThrow("Quantity")),
                    concertTitle = cursor.getString(cursor.getColumnIndexOrThrow("Title")),
                    concertVenue = cursor.getString(cursor.getColumnIndexOrThrow("Venue")),
                    concertDate = cursor.getString(cursor.getColumnIndexOrThrow("Date")),
                    concertImage = cursor.getString(cursor.getColumnIndexOrThrow("Image")) ?: ""
                )
            }
        }
        return transactions.toList()
    }

    /**
     * Updates the ticket quantity for an existing transaction.
     */
    fun updateTransactionQuantity(transactionId: Int, newQuantity: Int): Boolean {
        if (newQuantity <= 0) return false
        val values = ContentValues().apply {
            put("Quantity", newQuantity)
        }
        return writableDatabase.update(
            """"Transaction"""",
            values,
            "TransactionID = ?",
            arrayOf(transactionId.toString())
        ) > 0
    }

    /**
     * Deletes a transaction by its TransactionID.
     */
    fun deleteTransaction(transactionId: Int): Boolean =
        writableDatabase.delete(
            """"Transaction"""",
            "TransactionID = ?",
            arrayOf(transactionId.toString())
        ) > 0

    // Upgrade Database
    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Database migration will be handled here.
    }
}
