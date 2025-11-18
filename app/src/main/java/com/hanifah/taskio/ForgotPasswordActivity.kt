package com.hanifah.taskio

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth

class ForgotPasswordActivity : AppCompatActivity() {
    private lateinit var auth : FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this) // inisialisasi setelah super.onCreate

        setContentView(R.layout.activity_forgot_password) // pastikan ini sesuai nama layout kamu

        val etEmailReset = findViewById<EditText>(R.id.et_emailreset)
        val btnSendReset = findViewById<Button>(R.id.btnSendReset)

        auth = FirebaseAuth.getInstance()

        btnSendReset.setOnClickListener {
            val email = etEmailReset.text.toString().trim()

            if (email.isEmpty()) {
                Toast.makeText(this, "Email tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.sendPasswordResetEmail(email)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(this, "Link reset dikirim ke $email", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Gagal kirim reset: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                    }
                }
        }
    }
}
