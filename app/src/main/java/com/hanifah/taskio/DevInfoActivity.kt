package com.hanifah.taskio

import android.os.Bundle
import android.widget.ImageView // 🔥 Perhatikan import ini
import androidx.appcompat.app.AppCompatActivity

class DevInfoActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dev_info)

        // 🔥 Ganti ImageButton menjadi ImageView saat findViewById
        val btnBack = findViewById<ImageView>(R.id.btnBackDev)

        // Mengatur tombol kembali
        btnBack.setOnClickListener {
            onBackPressed()
        }
    }
}