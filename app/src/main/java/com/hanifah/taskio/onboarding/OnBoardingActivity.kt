package com.hanifah.taskio.onboarding

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.hanifah.taskio.LogInActivity
import com.hanifah.taskio.R
import com.hanifah.taskio.WelcomeActivity

class OnBoardingActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Cek apakah user sudah login
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            // Sudah login → langsung ke WelcomeActivity
            startActivity(Intent(this, WelcomeActivity::class.java))
            finish()
            return
        }

        // Jika belum login, tampilkan layout onboarding
        setContentView(R.layout.on_boarding)

        val btnStart = findViewById<Button>(R.id.btnStart)
        btnStart.setOnClickListener {
            val intent = Intent(this, LogInActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
