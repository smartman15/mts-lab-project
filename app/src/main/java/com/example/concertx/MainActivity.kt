package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.NestedScrollView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.volley.Request
import com.android.volley.toolbox.JsonArrayRequest
import com.android.volley.toolbox.Volley
import com.example.concertx.adapter.ConcertAdapter
import com.example.concertx.adapter.TransactionAdapter
import com.example.concertx.database.DatabaseHelper
import com.example.concertx.model.Concert
import com.example.concertx.model.Transaction
import com.example.concertx.utils.SessionManager
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var scrollView: NestedScrollView
    private lateinit var layoutTransactions: View
    private lateinit var tvGreeting: TextView
    private lateinit var etSearch: EditText
    private lateinit var rvConcerts: RecyclerView
    private lateinit var rvTransactions: RecyclerView
    private lateinit var tvEmptyTransactions: TextView
    private lateinit var bottomNavigation: BottomNavigationView

    private lateinit var sessionManager: SessionManager
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var concertAdapter: ConcertAdapter
    private lateinit var transactionAdapter: TransactionAdapter
    private var allConcerts: List<Concert> = emptyList()

    companion object {
        const val EXTRA_USERNAME = "extra_username"
        private const val API_URL = "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager(this)

        // Session check: If user is not logged in, redirect to LoginActivity
        if (!sessionManager.isLoggedIn()) {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        val username = sessionManager.getUsername() ?: intent.getStringExtra(EXTRA_USERNAME) ?: "User"

        scrollView = findViewById(R.id.scrollView)
        layoutTransactions = findViewById(R.id.layoutTransactions)
        tvGreeting = findViewById(R.id.tvGreeting)
        etSearch = findViewById(R.id.etSearch)
        rvConcerts = findViewById(R.id.rvConcerts)
        rvTransactions = findViewById(R.id.rvTransactions)
        tvEmptyTransactions = findViewById(R.id.tvEmptyTransactions)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        tvGreeting.text = "Hello, $username! 👋"

        setupRecyclerView()
        setupTransactionsRecyclerView()
        setupSearchFilter()
        setupBottomNavigation()
        loadConcerts()
    }

    override fun onResume() {
        super.onResume()
        refreshConcertsFromDatabase()
        if (layoutTransactions.visibility == View.VISIBLE) {
            loadTransactions()
        }
    }

    private fun setupRecyclerView() {
        concertAdapter = ConcertAdapter(allConcerts) { concert ->
            val intent = Intent(this, ConcertDetailActivity::class.java).apply {
                putExtra(ConcertDetailActivity.EXTRA_CONCERT_ID, concert.concertId)
            }
            startActivity(intent)
        }
        rvConcerts.layoutManager = LinearLayoutManager(this)
        rvConcerts.adapter = concertAdapter
    }

    private fun setupTransactionsRecyclerView() {
        transactionAdapter = TransactionAdapter(
            transactions = emptyList(),
            onUpdateQuantity = { transaction, newQuantity ->
                if (dbHelper.updateTransactionQuantity(transaction.transactionId, newQuantity)) {
                    Toast.makeText(this, "Transaction quantity updated!", Toast.LENGTH_SHORT).show()
                    loadTransactions()
                } else {
                    Toast.makeText(this, "Failed to update transaction.", Toast.LENGTH_SHORT).show()
                }
            },
            onDeleteClick = { transaction ->
                confirmDeleteTransaction(transaction)
            }
        )
        rvTransactions.layoutManager = LinearLayoutManager(this)
        rvTransactions.adapter = transactionAdapter
    }

    private fun confirmDeleteTransaction(transaction: Transaction) {
        AlertDialog.Builder(this)
            .setTitle("Delete Transaction")
            .setMessage("Are you sure you want to delete the transaction for \"${transaction.concertTitle}\"?")
            .setPositiveButton("Delete") { _, _ ->
                if (dbHelper.deleteTransaction(transaction.transactionId)) {
                    Toast.makeText(this, "Transaction deleted.", Toast.LENGTH_SHORT).show()
                    loadTransactions()
                } else {
                    Toast.makeText(this, "Failed to delete transaction.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadTransactions() {
        val userId = sessionManager.getUserId()
        val transactions = if (userId > 0) dbHelper.getTransactionsByUserId(userId) else emptyList()
        transactionAdapter.updateData(transactions)
        val isEmpty = transactions.isEmpty()
        tvEmptyTransactions.visibility = if (isEmpty) View.VISIBLE else View.GONE
        rvTransactions.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun refreshConcertsFromDatabase() {
        val localConcerts = dbHelper.getAllConcerts()
        if (localConcerts.isNotEmpty()) {
            allConcerts = localConcerts
            filterConcerts(etSearch.text.toString())
        }
    }

    private fun loadConcerts() {
        // First try loading cached concerts from SQLite database
        val localConcerts = dbHelper.getAllConcerts()
        if (localConcerts.isNotEmpty()) {
            allConcerts = localConcerts
            concertAdapter.updateData(allConcerts)
        } else {
            allConcerts = getDummyConcerts()
            dbHelper.saveConcerts(allConcerts)
            concertAdapter.updateData(allConcerts)
        }

        // Fetch latest concert data from Volley JSON API
        fetchConcertsFromApi()
    }

    private fun fetchConcertsFromApi() {
        val requestQueue = Volley.newRequestQueue(this)
        val jsonArrayRequest = JsonArrayRequest(
            Request.Method.GET,
            API_URL,
            null,
            { response ->
                try {
                    val apiConcerts = mutableListOf<Concert>()
                    for (i in 0 until response.length()) {
                        val obj = response.getJSONObject(i)
                        val concert = Concert(
                            concertId = obj.optInt("concertId"),
                            title = obj.optString("title"),
                            artist = obj.optString("artist"),
                            venue = obj.optString("venue"),
                            city = obj.optString("city"),
                            latitude = obj.optDouble("latitude", 0.0),
                            longitude = obj.optDouble("longitude", 0.0),
                            date = obj.optString("date"),
                            price = obj.optInt("price"),
                            image = obj.optString("image"),
                            description = obj.optString("description"),
                            stock = obj.optInt("stock")
                        )
                        apiConcerts.add(concert)
                    }

                    if (apiConcerts.isNotEmpty()) {
                        allConcerts = apiConcerts
                        dbHelper.saveConcerts(apiConcerts)
                        concertAdapter.updateData(allConcerts)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            { error ->
                error.printStackTrace()
                if (allConcerts.isEmpty()) {
                    allConcerts = getDummyConcerts()
                    dbHelper.saveConcerts(allConcerts)
                    concertAdapter.updateData(allConcerts)
                }
            }
        )

        requestQueue.add(jsonArrayRequest)
    }

    private fun setupSearchFilter() {
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterConcerts(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterConcerts(query: String) {
        val filteredList = if (query.isEmpty()) {
            allConcerts
        } else {
            allConcerts.filter { concert ->
                concert.title.contains(query, ignoreCase = true) ||
                        concert.artist.contains(query, ignoreCase = true) ||
                        concert.city.contains(query, ignoreCase = true)
            }
        }
        concertAdapter.updateData(filteredList)
    }

    private fun setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    scrollView.visibility = View.VISIBLE
                    layoutTransactions.visibility = View.GONE
                    refreshConcertsFromDatabase()
                    true
                }
                R.id.nav_transactions -> {
                    scrollView.visibility = View.GONE
                    layoutTransactions.visibility = View.VISIBLE
                    loadTransactions()
                    true
                }
                R.id.nav_profile -> {
                    sessionManager.logoutUser()
                    Toast.makeText(this, "Logged out successfully!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun getDummyConcerts(): List<Concert> {
        return listOf(
            Concert(
                concertId = 1,
                title = "Music of the Spheres Tour",
                artist = "Coldplay",
                venue = "GBK Stadium",
                city = "Jakarta",
                date = "15 Nov 2025",
                price = 1500000,
                description = "Experience Coldplay's incredible live performance.",
                stock = 50
            ),
            Concert(
                concertId = 2,
                title = "+-=÷x Tour",
                artist = "Ed Sheeran",
                venue = "JIS Stadium",
                city = "Jakarta",
                date = "02 Mar 2025",
                price = 1200000,
                description = "Ed Sheeran performing live in Jakarta.",
                stock = 30
            ),
            Concert(
                concertId = 3,
                title = "The Eras Tour",
                artist = "Taylor Swift",
                venue = "National Stadium",
                city = "Singapore",
                date = "10 Mar 2025",
                price = 2500000,
                description = "Taylor Swift live in Singapore.",
                stock = 15
            ),
            Concert(
                concertId = 4,
                title = "Born Pink World Tour",
                artist = "BLACKPINK",
                venue = "GBK Stadium",
                city = "Jakarta",
                date = "20 Apr 2025",
                price = 1800000,
                description = "BLACKPINK world tour performance.",
                stock = 40
            )
        )
    }
}
