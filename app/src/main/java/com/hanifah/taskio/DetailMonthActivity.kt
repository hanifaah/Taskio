package com.hanifah.taskio

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class DetailMonthActivity : AppCompatActivity() {

    // --- MODEL DATA SINKRON DENGAN Firebase ---
    data class TaskItem(
        val id: String = "",
        val title: String = "",
        val notes: Any? = null,
        val color: Any = 0,
        val label: String = "",
        val isChecklist: Boolean = false,
        val isDone: Boolean = false,
        val createdAt: Long = 0 // Tanggal tugas dalam milidetik Epoch
    ) {
        constructor() : this("", "", null, 0, "", false, false, 0)
    }

    data class ChecklistItem(
        val text: String = "",
        val isDone: Boolean = false
    )
    // ------------------------------------------

    @RequiresApi(Build.VERSION_CODES.O)
    private lateinit var currentYearMonth: YearMonth

    // Map untuk menyimpan data tugas, key: LocalDate (tanggal tugas)
    private var actualTaskData: Map<LocalDate, List<TaskItem>> = emptyMap()

    private lateinit var tvMonthTitle: TextView
    private lateinit var gridDays: GridLayout
    private lateinit var containerTasks: LinearLayout

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_detail_month)

        tvMonthTitle = findViewById(R.id.tvMonthTitle)
        gridDays = findViewById(R.id.gridDays)
        containerTasks = findViewById(R.id.containerTasks)
        val ivPrevMonth = findViewById<ImageView>(R.id.ivPrevMonth)
        val ivNextMonth = findViewById<ImageView>(R.id.ivNextMonth)

        // Mengambil bulan/tahun yang dipilih dari Intent (data asli)
        val initialMonth = intent.getIntExtra("MONTH", LocalDate.now().monthValue)
        val initialYear = intent.getIntExtra("YEAR", LocalDate.now().year)

        currentYearMonth = YearMonth.of(initialYear, initialMonth)

        // Set Listener untuk navigasi bulan di header kalender
        ivPrevMonth.setOnClickListener { navigateMonth(-1) }
        ivNextMonth.setOnClickListener { navigateMonth(1) }

        loadTasksFromFirebase()
        setupBottomNavigation()
    }

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigationView)
        // Set item Calendar terpilih
        bottomNav.selectedItemId = R.id.nav_calendar

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    // Ganti dengan Activity/Fragment yang benar untuk Home
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_calendar -> {
                    // Kembali ke CalendarActivity
                    startActivity(Intent(this, CalendarActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_task -> {
                    startActivity(Intent(this, TaskActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    // --- Muat Data dari Firebase Realtime DB ---
    @RequiresApi(Build.VERSION_CODES.O)
    private fun loadTasksFromFirebase() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            Log.e("Firebase", "User not logged in.")
            return
        }

        val dbRef = FirebaseDatabase.getInstance().reference.child("tasks")

        dbRef.addListenerForSingleValueEvent(object : ValueEventListener {
            @RequiresApi(Build.VERSION_CODES.O)
            override fun onDataChange(snapshot: DataSnapshot) {
                val allTasksList = mutableListOf<TaskItem>()

                for (taskSnapshot in snapshot.children) {
                    try {
                        val taskId = taskSnapshot.key ?: continue
                        val task = taskSnapshot.getValue(TaskItem::class.java)

                        // ✅ FIX: Cek userId dan pastikan task tidak null
                        if (task != null && taskSnapshot.child("userId").value == userId) {
                            // ✅ FIX: Set ID task dengan benar
                            val taskWithId = task.copy(id = taskId)
                            allTasksList.add(taskWithId)
                            Log.d("DetailMonth", "Loaded task: ${taskWithId.title} with date: ${taskWithId.createdAt}")
                        }
                    } catch (e: Exception) {
                        Log.e("DetailMonth", "Parsing error for task ${taskSnapshot.key}: ${e.message}")
                    }
                }

                // ✅ FIX: Map data tugas berdasarkan tanggal
                actualTaskData = allTasksList
                    .filter { it.createdAt > 0 } // Pastikan createdAt valid
                    .groupBy { task ->
                        try {
                            val instant = java.time.Instant.ofEpochMilli(task.createdAt)
                            instant.atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        } catch (e: Exception) {
                            Log.e("DetailMonth", "Error parsing date for task ${task.id}: ${e.message}")
                            LocalDate.now() // Fallback ke tanggal sekarang
                        }
                    }

                Log.d("DetailMonth", "Total tasks loaded: ${allTasksList.size}")
                Log.d("DetailMonth", "Tasks by date: ${actualTaskData.keys}")

                updateMonthView()
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("Firebase", "Database error: ${error.message}")
                updateMonthView()
            }
        })
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun navigateMonth(delta: Long) {
        currentYearMonth = currentYearMonth.plusMonths(delta)
        loadTasksFromFirebase() // Muat ulang data/tampilan untuk bulan yang baru
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updateMonthView() {
        val today = LocalDate.now()

        // Tampilkan Bulan/Tahun yang sedang dilihat
        val monthName = currentYearMonth.month.getDisplayName(TextStyle.FULL, Locale("id", "ID"))
        tvMonthTitle.text = monthName.replaceFirstChar { it.titlecase(Locale("id", "ID")) } + " ${currentYearMonth.year}"

        generateDetailCalendar(currentYearMonth, today, gridDays)
        displayTasksForMonth(currentYearMonth, containerTasks)
    }

    // --- Logika Kalender dan Penandaan Tugas ---
    @RequiresApi(Build.VERSION_CODES.O)
    private fun generateDetailCalendar(
        yearMonth: YearMonth,
        today: LocalDate,
        gridDays: GridLayout
    ) {
        gridDays.removeAllViews()
        gridDays.columnCount = 7
        val firstDay = yearMonth.atDay(1)

        // Logika hari awal minggu (Minggu = 0, Senin = 1, dst.)
        val firstDayOfWeekIndex = if (firstDay.dayOfWeek == DayOfWeek.SUNDAY) 0 else firstDay.dayOfWeek.value

        val dayHeaders = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
        for (header in dayHeaders) {
            gridDays.addView(createTextView(header, isHeader = true))
        }

        // Padding untuk hari-hari sebelum tanggal 1
        repeat(firstDayOfWeekIndex % 7) {
            gridDays.addView(createTextView(""))
        }

        // Generate hari-hari dalam bulan
        for (day in 1..yearMonth.lengthOfMonth()) {
            val date = LocalDate.of(yearMonth.year, yearMonth.month, day)
            val tvDay = createTextView(day.toString())

            val isTaskDay = actualTaskData.containsKey(date)
            val isToday = date == today
            val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY

            // --- Logika Penentuan Warna Prioritas ---

            // 1. Prioritas TERTINGGI: Hari dengan Tugas (Penanda Biru)
            if (isTaskDay) {
                tvDay.setBackgroundResource(R.drawable.bg_date_task_marker) // Latar biru
                tvDay.setTextColor(Color.WHITE) // Teks putih
            }
            // 2. Prioritas KEDUA: Hari Ini (Penanda Abu-abu)
            else if (isToday) {
                tvDay.setBackgroundResource(R.drawable.bg_date_today)
                tvDay.setTextColor(Color.BLACK) // Teks hitam
            }
            // 3. Prioritas KETIGA: Hari Minggu (Libur)
            else if (isSunday) {
                tvDay.setTextColor(Color.RED) // Teks merah
                tvDay.setBackgroundColor(Color.TRANSPARENT)
            }
            // 4. Default
            else {
                tvDay.setTextColor(Color.BLACK)
                tvDay.setBackgroundColor(Color.TRANSPARENT)
            }

            // Tambahkan click listener untuk setiap tanggal
            tvDay.setOnClickListener {
                val tasksOnDate = actualTaskData[date]
                if (tasksOnDate != null) {
                    Log.d("DetailMonth", "Clicked on date $date with ${tasksOnDate.size} tasks")
                    // TODO: Bisa ditambahkan aksi ketika tanggal diklik
                }
            }

            gridDays.addView(tvDay)
        }
    }

    // Fungsi bantuan untuk membuat TextView di Kalender (Memastikan Jarak Rapi)
    private fun createTextView(text: String, isHeader: Boolean = false): TextView {
        // Konversi DP ke Pixel untuk padding dan ukuran
        val dpToPx = { dp: Float ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                resources.displayMetrics
            ).toInt()
        }

        val size32dp = dpToPx(32f)

        return TextView(this).apply {
            this.text = text
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(if (isHeader) Color.DKGRAY else Color.BLACK)

            // Atur padding dan ukuran min/max untuk jarak yang jelas
            if (!isHeader && text.isNotEmpty()) {
                // Untuk hari-hari (angka 1, 2, 3...)
                width = size32dp
                height = size32dp
            }

            val params = GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED, 1f),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
            ).apply {
                // Memastikan setiap kolom memiliki bobot yang sama
                width = 0
                height = LinearLayout.LayoutParams.WRAP_CONTENT
                setMargins(4, 4, 4, 4) // Margin antar kotak tanggal
            }
            layoutParams = params
        }
    }

    // --- Logika Tampilan Daftar Tugas dan Empty State ---
    @RequiresApi(Build.VERSION_CODES.O)
    private fun displayTasksForMonth(yearMonth: YearMonth, container: LinearLayout) {
        container.removeAllViews()

        // Filter data tugas hanya untuk bulan yang sedang ditampilkan
        val tasksInMonth = actualTaskData.filter {
            it.key.year == yearMonth.year && it.key.monthValue == yearMonth.monthValue
        }
            .flatMap { it.value }
            .sortedBy { it.createdAt }

        Log.d("DetailMonth", "Tasks in month: ${tasksInMonth.size}")

        if (tasksInMonth.isEmpty()) {
            // --- EMPTY STATE: DIBUAT DINAMIS DI KOTLIN ---
            val dpToPx = { dp: Float ->
                TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    dp,
                    resources.displayMetrics
                ).toInt()
            }

            val margin16dp = dpToPx(16f)
            val padding32dp = dpToPx(32f)
            val imageSize = dpToPx(250f)

            // 1. Container Tengah
            val emptyContainer = LinearLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, margin16dp, 0, margin16dp)
                }
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, padding32dp, 0, padding32dp)
            }

            // 2. ImageView
            val imageView = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(imageSize, imageSize)
                setImageResource(R.drawable.img_no_tasks)
                contentDescription = "No tasks illustration"
            }

            // 3. TextView
            val textView = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = margin16dp
                }
                text = "Kamu ngga ada tugas di bulan ini!"
                textSize = 18f
                setTextColor(Color.BLACK)
                gravity = Gravity.CENTER
            }

            emptyContainer.addView(imageView)
            emptyContainer.addView(textView)
            container.addView(emptyContainer)

        } else {
            // --- TAMPILKAN DAFTAR TUGAS MENGGUNAKAN item_task_summary.xml ---
            tasksInMonth.forEach { taskItem ->
                val date = java.time.Instant.ofEpochMilli(taskItem.createdAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()

                val inflater = LayoutInflater.from(this)
                val taskView = inflater.inflate(R.layout.item_task_summary, container, false)

                val tvDate = taskView.findViewById<TextView>(R.id.tvTaskDate)
                val tvTaskName = taskView.findViewById<TextView>(R.id.tvTaskName)

                // Format tanggal: "17\nNOV"
                val monthAbbreviation = date.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH)
                tvDate.text = "${date.dayOfMonth}\n$monthAbbreviation"

                val taskTitle = if (taskItem.isChecklist) {
                    "${taskItem.title} (Checklist)"
                } else {
                    taskItem.title
                }
                tvTaskName.text = taskTitle

                // Tambahkan click listener untuk membuka detail task
                taskView.setOnClickListener {
                    val intent = Intent(this, DetailTaskScreen::class.java)
                    intent.putExtra("taskId", taskItem.id)
                    startActivity(intent)
                }

                container.addView(taskView)
            }
        }
    }
}