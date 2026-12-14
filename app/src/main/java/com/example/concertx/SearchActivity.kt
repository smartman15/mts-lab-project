package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.concertx.adapter.ConcertAdapter
import com.example.concertx.database.DatabaseHelper
import com.google.android.material.appbar.MaterialToolbar

class SearchActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var etSearchKeyword: EditText
    private lateinit var rvSearchResults: RecyclerView
    private lateinit var tvNoConcertsFound: TextView
    private lateinit var concertAdapter: ConcertAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        // Back button in the top bar returns to the Home Page
        findViewById<MaterialToolbar>(R.id.toolbarSearch).setNavigationOnClickListener { finish() }

        dbHelper = DatabaseHelper(this)

        etSearchKeyword = findViewById(R.id.etSearchKeyword)
        rvSearchResults = findViewById(R.id.rvSearchResults)
        tvNoConcertsFound = findViewById(R.id.tvNoConcertsFound)

        // Reuse the Home Section's concert item layout through ConcertAdapter
        concertAdapter = ConcertAdapter(emptyList()) { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }
        rvSearchResults.layoutManager = LinearLayoutManager(this)
        rvSearchResults.adapter = concertAdapter

        etSearchKeyword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchConcerts(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        searchConcerts("")
    }

    override fun onResume() {
        super.onResume()
        // Refresh results (e.g. stock) after returning from Concert Detail
        searchConcerts(etSearchKeyword.text.toString())
    }

    // Filter the locally cached concerts in SQLite, without fetching the API again
    private fun searchConcerts(keyword: String) {
        val results = dbHelper.searchConcerts(keyword)
        concertAdapter.updateData(results)
        val isEmpty = results.isEmpty()
        tvNoConcertsFound.visibility = if (isEmpty) View.VISIBLE else View.GONE
        rvSearchResults.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
}
