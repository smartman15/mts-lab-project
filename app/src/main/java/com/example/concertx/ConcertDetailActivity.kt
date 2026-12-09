package com.example.concertx

import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import java.text.NumberFormat
import java.util.Locale

class ConcertDetailActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper

    companion object {
        const val EXTRA_CONCERT_ID = "extra_concert_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_concert_detail)

        dbHelper = DatabaseHelper(this)

        val concertId = intent.getIntExtra(EXTRA_CONCERT_ID, -1)
        if (concertId == -1) {
            Toast.makeText(this, "Invalid Concert Details!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val concert = dbHelper.getConcertById(concertId)
        if (concert == null) {
            Toast.makeText(this, "Concert not found in database!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val ivDetailPoster = findViewById<ImageView>(R.id.ivDetailPoster)
        val tvDetailTitle = findViewById<TextView>(R.id.tvDetailTitle)
        val tvDetailArtist = findViewById<TextView>(R.id.tvDetailArtist)
        val tvDetailDateLocation = findViewById<TextView>(R.id.tvDetailDateLocation)
        val tvDetailCoordinates = findViewById<TextView>(R.id.tvDetailCoordinates)
        val tvDetailDescription = findViewById<TextView>(R.id.tvDetailDescription)
        val tvDetailPrice = findViewById<TextView>(R.id.tvDetailPrice)
        val tvDetailStock = findViewById<TextView>(R.id.tvDetailStock)
        val btnBuyTicket = findViewById<Button>(R.id.btnBuyTicket)

        tvDetailTitle.text = concert.title
        tvDetailArtist.text = concert.artist
        tvDetailDateLocation.text = "📅 ${concert.date} • ${concert.venue}, ${concert.city}"
        tvDetailCoordinates.text = "📍 Lat: ${concert.latitude}, Long: ${concert.longitude}"
        tvDetailDescription.text = concert.description

        val rupiahFormat = NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("id").setRegion("ID").build())
        tvDetailPrice.text = rupiahFormat.format(concert.price)
        tvDetailStock.text = "Stock: ${concert.stock} tickets left"

        if (concert.image.isNotEmpty()) {
            val resourceId = resources.getIdentifier(concert.image, "drawable", packageName)
            if (resourceId != 0) {
                ivDetailPoster.setImageResource(resourceId)
            }
        }

        btnBuyTicket.setOnClickListener {
            Toast.makeText(this, "Proceeding to purchase for ${concert.title}", Toast.LENGTH_SHORT).show()
        }
    }
}
