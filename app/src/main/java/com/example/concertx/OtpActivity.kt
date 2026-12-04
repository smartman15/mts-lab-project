package com.example.concertx

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.telephony.SmsManager
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class OtpActivity : AppCompatActivity() {

    private lateinit var etOtp: EditText
    private lateinit var btnVerify: Button
    private lateinit var tvResendCode: TextView
    private lateinit var tvOtpSubtitle: TextView

    private var phoneNumber: String = ""
    private var username: String = ""
    private var userId: Int = -1
    private var currentOtp: String = ""
    private var creationTime: Long = 0L
    private var resendCount: Int = 0
    private var isCooldownActive: Boolean = false
    private var countDownTimer: CountDownTimer? = null

    companion object {
        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
        const val EXTRA_OTP_CODE = "extra_otp_code"
        const val EXTRA_CREATION_TIME = "extra_creation_time"
        const val EXTRA_USERNAME = "extra_username"
        const val EXTRA_USER_ID = "extra_user_id"
        private const val OTP_EXPIRATION_MS = 3 * 60 * 1000L // 3 minutes
        private const val RESEND_COOLDOWN_MS = 30 * 1000L // 30 seconds
        private const val MAX_RESEND_ATTEMPTS = 3
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp)

        phoneNumber = intent.getStringExtra(EXTRA_PHONE_NUMBER) ?: ""
        username = intent.getStringExtra(EXTRA_USERNAME) ?: ""
        userId = intent.getIntExtra(EXTRA_USER_ID, -1)
        currentOtp = intent.getStringExtra(EXTRA_OTP_CODE) ?: ""
        creationTime = intent.getLongExtra(EXTRA_CREATION_TIME, System.currentTimeMillis())

        etOtp = findViewById(R.id.etOtp)
        btnVerify = findViewById(R.id.btnVerify)
        tvResendCode = findViewById(R.id.tvResendCode)
        tvOtpSubtitle = findViewById(R.id.tvOtpSubtitle)

        if (phoneNumber.isNotEmpty()) {
            tvOtpSubtitle.text = "Enter the 6-digit code sent to $phoneNumber"
        }

        // Start initial 30s cooldown for resend button
        startResendCooldown()

        btnVerify.setOnClickListener {
            verifyOtp()
        }

        tvResendCode.setOnClickListener {
            resendOtp()
        }
    }

    private fun verifyOtp() {
        val inputOtp = etOtp.text.toString().trim()

        if (inputOtp.isEmpty()) {
            Toast.makeText(this, "Please enter the OTP code!", Toast.LENGTH_SHORT).show()
            return
        }

        val currentTime = System.currentTimeMillis()
        if (currentTime - creationTime > OTP_EXPIRATION_MS) {
            Toast.makeText(this, "OTP has expired! Please request a new code.", Toast.LENGTH_SHORT).show()
            return
        }

        if (inputOtp != currentOtp) {
            Toast.makeText(this, "Incorrect OTP code! Please try again.", Toast.LENGTH_SHORT).show()
            return
        }

        // Create login session in SharedPreferences
        val sessionManager = com.example.concertx.utils.SessionManager(this)
        sessionManager.createLoginSession(userId, username)

        Toast.makeText(this, "OTP Verification Successful!", Toast.LENGTH_SHORT).show()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    private fun resendOtp() {
        if (isCooldownActive) {
            Toast.makeText(this, "Please wait until the cooldown timer finishes!", Toast.LENGTH_SHORT).show()
            return
        }

        if (resendCount >= MAX_RESEND_ATTEMPTS) {
            Toast.makeText(this, "Maximum resend attempts (3) reached!", Toast.LENGTH_SHORT).show()
            tvResendCode.isEnabled = false
            return
        }

        resendCount++
        currentOtp = (100000..999999).random().toString()
        creationTime = System.currentTimeMillis()

        sendSms(phoneNumber, currentOtp)
        Toast.makeText(this, "New OTP sent to $phoneNumber! (Code: $currentOtp)", Toast.LENGTH_LONG).show()

        startResendCooldown()
    }

    private fun startResendCooldown() {
        isCooldownActive = true
        tvResendCode.isEnabled = false

        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(RESEND_COOLDOWN_MS, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = millisUntilFinished / 1000
                tvResendCode.text = "Resend Code (${secondsLeft}s)"
            }

            override fun onFinish() {
                isCooldownActive = false
                if (resendCount < MAX_RESEND_ATTEMPTS) {
                    tvResendCode.isEnabled = true
                    tvResendCode.text = "Resend Code"
                } else {
                    tvResendCode.isEnabled = false
                    tvResendCode.text = "Max resends reached"
                }
            }
        }.start()
    }

    private fun sendSms(phone: String, code: String) {
        if (phone.isEmpty()) return
        try {
            val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            val message = "Your ConcertX OTP verification code is: $code"
            smsManager.sendTextMessage(phone, null, message, null, null)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}
