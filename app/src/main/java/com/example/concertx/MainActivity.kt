package com.example.concertx

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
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
    private lateinit var layoutProfile: View
    private lateinit var tvGreeting: TextView
    private lateinit var ivSearch: ImageView
    private lateinit var cardFeatured: View
    private lateinit var tvFeaturedTitle: TextView
    private lateinit var tvFeaturedDate: TextView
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
        private const val API_URL = "https://gist.githubusercontent.com/axelkrnwn/31139c9cfee4aca4acee3a36907a8c7e/raw/f4be1d6783d4331363e92b1bc450bf77259ea07c/concertx.json"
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
        layoutProfile = findViewById(R.id.layoutProfile)
        tvGreeting = findViewById(R.id.tvGreeting)
        ivSearch = findViewById(R.id.ivSearch)
        cardFeatured = findViewById(R.id.cardFeatured)
        tvFeaturedTitle = findViewById(R.id.tvFeaturedTitle)
        tvFeaturedDate = findViewById(R.id.tvFeaturedDate)
        rvConcerts = findViewById(R.id.rvConcerts)
        rvTransactions = findViewById(R.id.rvTransactions)
        tvEmptyTransactions = findViewById(R.id.tvEmptyTransactions)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        tvGreeting.text = "Hello, $username! 👋"

        setupRecyclerView()
        setupTransactionsRecyclerView()
        setupSearchIcon()
        setupBottomNavigation()
        setupProfileSection()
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
            showConcerts()
        }
    }

    private fun showConcerts() {
        concertAdapter.updateData(allConcerts)

        // Featured banner shows the first concert from the database
        val featured = allConcerts.firstOrNull()
        cardFeatured.visibility = if (featured == null) View.GONE else View.VISIBLE
        if (featured != null) {
            tvFeaturedTitle.text = featured.title
            tvFeaturedDate.text = "${featured.date} • ${featured.venue}, ${featured.city}"
        }
    }

    private fun loadConcerts() {
        // First try loading cached concerts from SQLite database
        allConcerts = dbHelper.getAllConcerts()
        showConcerts()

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
                        dbHelper.saveConcerts(apiConcerts)
                        allConcerts = dbHelper.getAllConcerts()
                        showConcerts()
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            },
            { error ->
                error.printStackTrace()
                if (allConcerts.isEmpty()) {
                    Toast.makeText(this, "Failed to load concerts. Please check your connection.", Toast.LENGTH_SHORT).show()
                }
            }
        )

        requestQueue.add(jsonArrayRequest)
    }

    private fun setupSearchIcon() {
        ivSearch.setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }
    }

    private fun setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    showSection(scrollView)
                    refreshConcertsFromDatabase()
                    true
                }
                R.id.nav_transactions -> {
                    showSection(layoutTransactions)
                    loadTransactions()
                    true
                }
                R.id.nav_profile -> {
                    showSection(layoutProfile)
                    loadProfile()
                    true
                }
                else -> false
            }
        }
    }

    private fun showSection(section: View) {
        scrollView.visibility = if (section == scrollView) View.VISIBLE else View.GONE
        layoutTransactions.visibility = if (section == layoutTransactions) View.VISIBLE else View.GONE
        layoutProfile.visibility = if (section == layoutProfile) View.VISIBLE else View.GONE
    }

    private fun setupProfileSection() {
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            confirmLogout()
        }
    }

    private fun loadProfile() {
        val user = dbHelper.getUserById(sessionManager.getUserId())
        findViewById<TextView>(R.id.tvProfileUsername).text = user?.username ?: "-"
        findViewById<TextView>(R.id.tvProfileEmail).text = user?.email ?: "-"
        findViewById<TextView>(R.id.tvProfilePhone).text = user?.phoneNumber ?: "-"
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to log out?")
            .setPositiveButton("Logout") { _, _ ->
                sessionManager.logoutUser()
                Toast.makeText(this, "Logged out successfully!", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
