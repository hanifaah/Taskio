package com.hanifah.taskio

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.widget.GridLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import android.graphics.Color
import android.text.style.BackgroundColorSpan
import com.google.android.material.bottomnavigation.BottomNavigationView
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class CalendarActivity : AppCompatActivity() {

    private val COLOR_TODAY = Color.parseColor("#CDE8FF") // Biru Muda untuk Hari Ini (Background)
    private val COLOR_HOLIDAY = Color.parseColor("#FF4081") // Pink untuk Hari Libur
    private val COLOR_SUNDAY = Color.RED // Merah untuk Hari Minggu

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_calendar)

        val gridCalendar = findViewById<GridLayout>(R.id.gridCalendar)
        val inflater = LayoutInflater.from(this)
        val currentYear = LocalDate.now().year
        val today = LocalDate.now()

        // --- SIMULASI DATA HARI LIBUR (Tergantung Kebutuhan Anda) ---
        val holidays: Set<LocalDate> = setOf(
            LocalDate.of(currentYear, 1, 1), LocalDate.of(currentYear, 3, 28),
            LocalDate.of(currentYear, 5, 1), LocalDate.of(currentYear, 8, 17),
            LocalDate.of(currentYear, 12, 25)
        )
        // -----------------------------------------------------------------------------------

        for (month in 1..12) {
            val view = inflater.inflate(R.layout.item_month, gridCalendar, false)
            val tvMonthName = view.findViewById<TextView>(R.id.tvMonthName)
            val tvDays = view.findViewById<TextView>(R.id.tvDays)

            val yearMonth = YearMonth.of(currentYear, month)
            val monthName = yearMonth.month.getDisplayName(TextStyle.FULL, Locale("id", "ID"))
            tvMonthName.text = monthName

            tvDays.text = generateCalendar(yearMonth, today, holidays)

            // Fungsionalitas KLIK BULAN -> DETAIL
            view.setOnClickListener {
                val intent = Intent(this, DetailMonthActivity::class.java).apply {
                    putExtra("MONTH", month)
                    putExtra("YEAR", currentYear)
                }
                startActivity(intent)
            }

            gridCalendar.addView(view)
        }


        setupBottomNavigation()
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun generateCalendar(
        yearMonth: YearMonth,
        today: LocalDate,
        holidays: Set<LocalDate>
    ): CharSequence {
        val firstDay = yearMonth.atDay(1)
        val totalDays = yearMonth.lengthOfMonth()
        val firstDayOfWeek = firstDay.dayOfWeek

        // Hitung padding: Jika Minggu(7), padding=0. Jika Senin(1), padding=1. dst.
        val padding = if (firstDayOfWeek == DayOfWeek.SUNDAY) 0 else firstDayOfWeek.value

        val builder = SpannableStringBuilder()
        // Header Hari: S M T W T F S (Sun Mon Tue Wed Thu Fri Sat)
        builder.append("S  M  T  W  T  F  S\n")

        // Tambahkan spasi kosong
        repeat(padding) { builder.append("   ") }

        for (day in 1..totalDays) {
            val date = LocalDate.of(yearMonth.year, yearMonth.month, day)
            val start = builder.length
            builder.append(String.format("%2d ", day))
            val end = builder.length

            // Menentukan warna
            val color = when {
                date == today -> {
                    builder.setSpan(BackgroundColorSpan(COLOR_TODAY), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    Color.BLACK
                }
                holidays.contains(date) -> COLOR_HOLIDAY
                date.dayOfWeek == DayOfWeek.SUNDAY -> COLOR_SUNDAY
                else -> Color.BLACK
            }

            if (date != today) {
                builder.setSpan(
                    ForegroundColorSpan(color),
                    start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }

            // Pindah baris setelah hari Sabtu
            val currentDayIndex = (day - 1 + padding) % 7
            if (currentDayIndex == 6) {
                builder.append("\n")
            }
        }

        return builder
    }

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigationView)
        bottomNav.selectedItemId = R.id.nav_calendar // Set Kalender sebagai terpilih

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, MainActivity::class.java)) // Ganti ke Home
                    finish()
                    true
                }
                R.id.nav_calendar -> true
                // TODO: Tambahkan navigasi untuk ikon lain
                R.id.nav_task -> {
                    startActivity(Intent(this,TaskActivity::class.java ))
                    finish()
                    true
                }
                else -> false
            }

        }
    }
}