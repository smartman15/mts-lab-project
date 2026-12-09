package com.example.concertx.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.content.ContentValues
import com.example.concertx.model.Concert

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
    fun getAllConcerts(): List<Concert> {
        val concertList = mutableListOf<Concert>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT * FROM Concerts", null)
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

    // Upgrade Database
    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Database migration will be handled here.
    }
}
