package com.example.concertx

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.utils.QuantityValidationResult
import com.example.concertx.utils.SessionManager
import com.example.concertx.utils.TransactionValidator
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.appbar.MaterialToolbar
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

        // Back button in the top bar returns to the previous page
        findViewById<MaterialToolbar>(R.id.toolbarDetail).setNavigationOnClickListener { finish() }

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
        val etQuantity = findViewById<EditText>(R.id.etQuantity)
        val btnBuyTicket = findViewById<Button>(R.id.btnBuyTicket)
        val sessionManager = SessionManager(this)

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

        // Google Maps: show a marker at the concert venue
        val mapFragment = supportFragmentManager.findFragmentById(R.id.mapFragment) as SupportMapFragment
        mapFragment.getMapAsync { googleMap ->
            val venueLocation = LatLng(concert.latitude, concert.longitude)
            googleMap.addMarker(MarkerOptions().position(venueLocation).title(concert.venue))
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(venueLocation, 15f))
            googleMap.uiSettings.isZoomControlsEnabled = true
        }

        btnBuyTicket.isEnabled = false
        etQuantity.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                btnBuyTicket.isEnabled = TransactionValidator.isPositiveQuantity(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        btnBuyTicket.setOnClickListener {
            val userId = sessionManager.getUserId()
            if (userId <= 0) {
                Toast.makeText(this, "User session invalid. Please log in again.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val latestConcert = dbHelper.getConcertById(concertId) ?: concert
            when (val validation = TransactionValidator.validateQuantity(etQuantity.text.toString(), latestConcert.stock)) {
                is QuantityValidationResult.Invalid -> {
                    Toast.makeText(this, validation.message, Toast.LENGTH_SHORT).show()
                }
                is QuantityValidationResult.Valid -> {
                    val success = dbHelper.purchaseTickets(userId, latestConcert.concertId, validation.quantity)
                    if (success) {
                        val updatedStock = (latestConcert.stock - validation.quantity).coerceAtLeast(0)
                        tvDetailStock.text = "Stock: $updatedStock tickets left"
                        etQuantity.text.clear()
                        Toast.makeText(
                            this,
                            "Successfully purchased ${validation.quantity} ticket(s) for ${latestConcert.title}!",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(this, "Failed to process purchase. Please try again.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}
