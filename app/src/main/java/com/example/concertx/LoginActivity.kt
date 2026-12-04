package com.example.concertx

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.concertx.database.DatabaseHelper

class LoginActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private var pendingPhoneNumber: String? = null
    private var pendingUsername: String? = null

    companion object {
        private const val SMS_PERMISSION_REQUEST_CODE = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sessionManager = com.example.concertx.utils.SessionManager(this)
        if (sessionManager.isLoggedIn()) {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.activity_login)

        dbHelper = DatabaseHelper(this)

        val etUsername = findViewById<EditText>(R.id.etUsername)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvRegister = findViewById<TextView>(R.id.tvRegister)

        btnLogin.setOnClickListener {
            val username = etUsername.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (username.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isValid = dbHelper.validateUser(username, password)
            if (!isValid) {
                Toast.makeText(this, "Invalid username or password!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val phoneNumber = dbHelper.getUserPhoneNumber(username)
            if (phoneNumber.isNullOrEmpty()) {
                Toast.makeText(this, "Phone number not found for this user!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val userId = dbHelper.getUserId(username)

            pendingPhoneNumber = phoneNumber
            pendingUsername = username

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.SEND_SMS),
                    SMS_PERMISSION_REQUEST_CODE
                )
            } else {
                proceedToOtpVerification(phoneNumber, username, userId)
            }
        }

        tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SMS_PERMISSION_REQUEST_CODE) {
            val phone = pendingPhoneNumber
            val user = pendingUsername ?: ""
            val userId = dbHelper.getUserId(user)
            if (!phone.isNullOrEmpty()) {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    proceedToOtpVerification(phone, user, userId)
                } else {
                    Toast.makeText(this, "SMS permission denied. Proceeding with on-screen OTP.", Toast.LENGTH_SHORT).show()
                    proceedToOtpVerification(phone, user, userId)
                }
            }
        }
    }

    private fun proceedToOtpVerification(phoneNumber: String, username: String, userId: Int) {
        val otpCode = (100000..999999).random().toString()
        val creationTime = System.currentTimeMillis()

        sendSms(phoneNumber, otpCode)

        Toast.makeText(this, "OTP sent to $phoneNumber! (Code: $otpCode)", Toast.LENGTH_LONG).show()

        val intent = Intent(this, OtpActivity::class.java).apply {
            putExtra(OtpActivity.EXTRA_PHONE_NUMBER, phoneNumber)
            putExtra(OtpActivity.EXTRA_OTP_CODE, otpCode)
            putExtra(OtpActivity.EXTRA_CREATION_TIME, creationTime)
            putExtra(OtpActivity.EXTRA_USERNAME, username)
            putExtra(OtpActivity.EXTRA_USER_ID, userId)
        }
        startActivity(intent)
    }

    private fun sendSms(phone: String, code: String) {
        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val message = "Your ConcertX OTP code is: $code"
            smsManager.sendTextMessage(phone, null, message, null, null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
