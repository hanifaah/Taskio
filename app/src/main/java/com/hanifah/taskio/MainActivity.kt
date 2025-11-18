package com.hanifah.taskio

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.icu.text.SimpleDateFormat
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.WindowInsetsController
import android.widget.ImageButton
import androidx.annotation.RequiresApi
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.hanifah.taskio.search.SearchActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvGreetings: TextView
    private lateinit var tvUser: TextView
    private lateinit var tvDay: TextView
    private lateinit var tvDMY: TextView
    private lateinit var tvTime: TextView
    private lateinit var tvLoc: TextView
    private lateinit var tvTaskLeft: TextView
    private lateinit var layoutWithTask: LinearLayout
    private lateinit var layoutNoTask: LinearLayout
    private lateinit var barChart: BarChart
    private lateinit var tvFolder: TextView
    private lateinit var tvFolder2: TextView
    private lateinit var folder1: ImageButton
    private lateinit var folder2: ImageButton
    private lateinit var bottomnav: BottomNavigationView

    private var folder1TaskId: String? = null
    private var folder2TaskId: String? = null

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance().reference

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                v.paddingLeft + systemBars.left,
                v.paddingTop + systemBars.top,
                v.paddingRight + systemBars.right,
                v.paddingBottom + systemBars.bottom
            )
            insets
        }

        window.insetsController?.setSystemBarsAppearance(
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS,
            WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        )

        initViews()
        initLocationClient()
        setupObservers()
        setupClickListeners()
        checkUserAndLoadTasks()
        setupBottomNav()
    }

    private fun setupBottomNav() {
        bottomnav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    // Sekarang sudah di MainActivity, jadi gak perlu pindah
                    true
                }
                R.id.nav_calendar -> {
                    startActivity(Intent(this, CalendarActivity::class.java))
                    overridePendingTransition(0, 0) // biar transisi smooth tanpa animasi loncat
                    true
                }
                R.id.tvTaskLeft -> {
                    startActivity(Intent(this, TaskActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    overridePendingTransition(0, 0)
                    true
                }
                R.id.nav_task -> {
                    startActivity(Intent(this, TaskActivity::class.java))
                    finish()
                    true
                }

                else -> false
            }
        }
    }

    private fun initViews() {
        tvGreetings = findViewById(R.id.tvGreetings)
        tvUser = findViewById(R.id.tvUser)
        tvDay = findViewById(R.id.tvDay)
        tvDMY = findViewById(R.id.tvDMY)
        tvTime = findViewById(R.id.tvTime)
        tvLoc = findViewById(R.id.tvLoc)
        tvTaskLeft = findViewById(R.id.tvTaskLeft)
        layoutWithTask = findViewById(R.id.layoutWithTask)
        layoutNoTask = findViewById(R.id.layoutNoTask)
        barChart = findViewById(R.id.barChart)
        tvFolder = findViewById(R.id.tvFolder)
        tvFolder2 = findViewById(R.id.tvFolder2)
        folder1 = findViewById(R.id.folder1)
        folder2 = findViewById(R.id.folder2)
        bottomnav = findViewById(R.id.bottomNavigationView)

        ViewCompat.setOnApplyWindowInsetsListener(bottomnav) { view, insets ->
            view.setPadding(6, 6, 6, 6)
            insets
        }
    }

    private fun initLocationClient() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            greetingFlow().collect { greeting ->
                tvGreetings.text = greeting
                updateUserGreeting()
            }
        }

        lifecycleScope.launch {
            dateTimeFlow().collect { (day, dmy, time) ->
                tvDay.text = "$day,"
                tvDMY.text = dmy
                tvTime.text = time
            }
        }
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnSearch).setOnClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
        }

        findViewById<FloatingActionButton>(R.id.fab).setOnClickListener {
            startActivity(Intent(this, AddTaskScreen::class.java))
        }

        findViewById<TextView>(R.id.tvMore).setOnClickListener {
            startActivity(Intent(this, DetailTaskScreen::class.java))
        }
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigationView)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_calendar -> {
                    startActivity(Intent(this, CalendarActivity::class.java))
                    true
                }
                else -> false
            }
        }


    }




    private fun checkUserAndLoadTasks() {
        if (auth.currentUser == null) {
            Toast.makeText(this, "Please login first", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LogInActivity::class.java))
            finish()
            return
        }
        loadTasks()
    }

    private fun updateUserGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val emot = when (hour) {
            in 0..11 -> "☀️"
            in 12..15 -> "🌤️"
            in 16..18 -> "🌇"
            else -> "🌙"
        }

        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            val database = FirebaseDatabase.getInstance().getReference("users").child(userId)
            database.child("username").get().addOnSuccessListener { snapshot ->
                val username = snapshot.getValue(String::class.java) ?: "User"
                tvUser.text = "$username $emot"
            }.addOnFailureListener {
                tvUser.text = "User $emot"
            }
        } else {
            tvUser.text = "User $emot"
        }
    }


    private fun greetingFlow() = flow {
        while (true) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val greeting = when (hour) {
                in 0..11 -> "Good Morning, "
                in 12..15 -> "Good Afternoon, "
                in 16..18 -> "Good Evening, "
                else -> "Good Night, "
            }
            emit(greeting)
            delay(60_000)
        }
    }

    private fun dateTimeFlow() = flow {
        while (true) {
            val calendar = Calendar.getInstance()
            val dateFormat = java.text.SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault())
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

            val dateParts = dateFormat.format(calendar.time).split(", ")
            emit(Triple(dateParts[0], dateParts[1], timeFormat.format(calendar.time)))
            delay(60_000)
        }
    }

    @SuppressLint("MissingPermission")
    private fun locationFlow() = callbackFlow {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                val geocoder = Geocoder(this@MainActivity, Locale.getDefault())
                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                trySend(addresses?.get(0)?.countryName ?: "Unknown")
            } else {
                trySend("Unknown")
            }
        }
        awaitClose { }
    }

    private fun loadTasks() {
        val uid = auth.currentUser?.uid ?: return

        database.child("tasks")
            .orderByChild("userId")
            .equalTo(uid)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (!snapshot.exists()) {
                        showNoTasks()
                        return
                    }

                    val tasks = mutableListOf<Task>()
                    for (taskSnapshot in snapshot.children) {
                        try {
                            val task = taskSnapshot.getValue(Task::class.java)?.apply {
                                id = taskSnapshot.key ?: ""
                            }
                            task?.let { tasks.add(it) }
                        } catch (e: Exception) {
                            Log.e("Firebase", "Error parsing task", e)
                        }
                    }

                    if (tasks.isEmpty()) {
                        showNoTasks()
                    } else {
                        // 🔥 Urutkan DESC by createdAt
                        val sortedTasks = tasks.sortedByDescending { it.createdAt }
                        showTasks(sortedTasks)
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("Firebase", "Error loading tasks", error.toException())
                    showNoTasks()
                    Toast.makeText(this@MainActivity, "Failed to load tasks", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun showNoTasks() {
        layoutWithTask.visibility = View.GONE
        layoutNoTask.visibility = View.VISIBLE
        setColoredTaskText(tvTaskLeft, "You have", "no task", " left")
        barChart.clear()
        barChart.setNoDataText("No task data available")
    }

    private fun showTasks(tasks: List<Task>) {
        layoutWithTask.visibility = View.VISIBLE
        findViewById<LinearLayout>(R.id.folder).visibility = View.VISIBLE // tambahkan ini

        val remainingTasks = tasks.count { !it.isDone }
        val taskWord = if (remainingTasks > 1) "tasks" else "task"
        setColoredTaskText(tvTaskLeft, "You have", "$remainingTasks $taskWord", " left")

        // Folder pertama
        if (tasks.isNotEmpty()) {
            tvFolder.text = tasks[0].title
            folder1.setColorFilter(parseColor(tasks[0].color))
            folder1TaskId = tasks[0].id
        }

        // Folder kedua
        if (tasks.size > 1) {
            tvFolder2.text = tasks[1].title
            folder2.setColorFilter(parseColor(tasks[1].color))
            folder2TaskId = tasks[1].id
        }

        folder1.setOnClickListener {
            val id = folder1TaskId
            if (id != null) {
                val intent = Intent(this, DetailTaskScreen::class.java)
                intent.putExtra("taskId", id)
                startActivity(intent)
            }
        }

        folder2.setOnClickListener {
            val id = folder2TaskId
            if (id != null) {
                val intent = Intent(this, DetailTaskScreen::class.java)
                intent.putExtra("taskId", id)
                startActivity(intent)
            }
        }

        setupChart(calculateMonthlyTasks(tasks))
    }


    private fun parseColor(color: Any): Int {
        return try {
            when (color) {
                is String -> Color.parseColor(color)
                is Long -> color.toInt()
                is Int -> color
                else -> Color.parseColor("#177FE6") // default color
            }
        } catch (e: Exception) {
            Color.parseColor("#177FE6") // default color on error
        }
    }

    private fun calculateMonthlyTasks(tasks: List<Task>): List<Int> {
        // This is a simplified version - you should implement your actual logic here
        val calendar = Calendar.getInstance()
        return tasks.groupBy {
            calendar.timeInMillis = it.createdAt
            calendar.get(Calendar.MONTH)
        }.mapValues { it.value.size }
            .let { monthCounts ->
                List(12) { month -> monthCounts[month] ?: 0 }
            }
    }

    private fun setColoredTaskText(textView: TextView, prefix: String, highlight: String, suffix: String) {
        val fullText = "$prefix $highlight$suffix"
        val spannable = SpannableString(fullText)
        val start = fullText.indexOf(highlight)
        val end = start + highlight.length
        spannable.setSpan(
            ForegroundColorSpan(Color.parseColor("#177FE6")),
            start,
            end,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        textView.text = spannable
    }

    private fun setupChart(tasksPerMonth: List<Int>) {
        if (tasksPerMonth.isEmpty() || tasksPerMonth.all { it == 0 }) {
            barChart.clear()
            barChart.setNoDataText("No task data available")
            return
        }

        val entries = ArrayList<BarEntry>()
        tasksPerMonth.forEachIndexed { index, count ->
            entries.add(BarEntry(index.toFloat(), count.toFloat()))
        }

        val dataSet = BarDataSet(entries, "Tasks per Month").apply {
            setGradientColor(
                ContextCompat.getColor(this@MainActivity, android.R.color.holo_blue_light),
                ContextCompat.getColor(this@MainActivity, android.R.color.holo_blue_dark)
            )
        }

        val barData = BarData(dataSet)
        barData.barWidth = 0.9f

        barChart.data = barData
        barChart.xAxis.apply {
            valueFormatter = IndexAxisValueFormatter(
                listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
            )
            granularity = 1f
            setDrawGridLines(false)
            labelRotationAngle = -45f
        }
        barChart.axisLeft.axisMinimum = 0f
        barChart.axisRight.isEnabled = false
        barChart.description.isEnabled = false

        barChart.animateY(1000)
        barChart.invalidate()
    }

    data class Task(
        var id: String = "",
        val userId: String = "",
        val title: String = "",
        val notes: String = "",
        val color: Any = "#177FE6", // Can be String or Int
        val label: String = "",
        val isDone: Boolean = false,
        val createdAt: Long = System.currentTimeMillis(),
        val images: List<String> = emptyList()
    ) {
        constructor() : this("", "", "", "", "#177FE6", "", false, 0, emptyList())
    }
}