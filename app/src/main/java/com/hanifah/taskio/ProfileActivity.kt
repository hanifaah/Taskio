package com.hanifah.taskio

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.util.Calendar
import java.util.ArrayList

class ProfileActivity : AppCompatActivity() {

    private lateinit var tvUsername: TextView
    private lateinit var btnEditUsername: Button
    private lateinit var btnLogout: Button
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var ivProfileImage: View
    private lateinit var btnDevInfo: Button
    private lateinit var barChart: BarChart // 🔥 Untuk Chart

    private val auth = FirebaseAuth.getInstance()
    private val database = FirebaseDatabase.getInstance().reference

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        if (auth.currentUser == null) {
            startActivity(Intent(this, LogInActivity::class.java))
            finish()
            return
        }

        initViews()
        loadUserProfile() // Memuat username, warna, dan tugas untuk chart
        setupClickListeners()
        setupBottomNavigation()
    }

    private fun initViews() {
        tvUsername = findViewById(R.id.tvProfileUsername)
        btnEditUsername = findViewById(R.id.btnEditUsername)
        btnLogout = findViewById(R.id.btnLogout)
        bottomNav = findViewById(R.id.bottomNavigationView)
        ivProfileImage = findViewById<Button>(R.id.ivProfileImage)
        btnDevInfo = findViewById(R.id.btnDevInfo)
        barChart = findViewById(R.id.barChart) // 🔥 Inisialisasi
    }

    private fun loadUserProfile() {
        val userId = auth.currentUser?.uid

        // 1. Set Warna Profil Unik
        val profileColor = ColorUtils.getColorForUser(userId)
        ivProfileImage.background.setTint(profileColor)

        if (userId == null) {
            setupChart(emptyList())
            return
        }

        // 2. Ambil Username
        database.child("users").child(userId).child("username").get().addOnSuccessListener { snapshot ->
            val username = snapshot.getValue(String::class.java) ?: "User"
            tvUsername.text = username
        }.addOnFailureListener {
            tvUsername.text = "User"
        }

        // 3. Ambil Tugas untuk Chart
        database.child("tasks")
            .child(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val tasks = mutableListOf<Task>()
                    for (taskSnapshot in snapshot.children) {
                        try {
                            // Menggunakan model Task yang sudah disinkronkan
                            val task = taskSnapshot.getValue(Task::class.java)
                            task?.let { tasks.add(it) }
                        } catch (e: Exception) {
                            Log.e("Profile", "Error parsing task for chart", e)
                        }
                    }

                    val monthlyTasks = calculateMonthlyTasks(tasks)
                    setupChart(monthlyTasks)
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("Profile", "Error loading tasks for chart", error.toException())
                    setupChart(emptyList())
                }
            })
    }

    private fun setupClickListeners() {
        btnEditUsername.setOnClickListener {
            showChangeUsernameDialog()
        }

        btnLogout.setOnClickListener {
            performLogout()
        }

        btnDevInfo.setOnClickListener {
            val intent = Intent(this, DevInfoActivity::class.java)
            startActivity(intent)
        }

    }

    private fun showChangeUsernameDialog() {
        val currentUsername = tvUsername.text.toString()
        val dialog = ChangeUsernameDialog.newInstance(currentUsername)

        dialog.onUsernameUpdated = { newUsername ->
            tvUsername.text = newUsername
        }

        dialog.show(supportFragmentManager, "ChangeUsernameDialog")
    }

    private fun performLogout() {
        auth.signOut()
        startActivity(Intent(this, LogInActivity::class.java))
        finish()
    }

    private fun setupBottomNavigation() {
        bottomNav.selectedItemId = R.id.nav_profile

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_calendar -> {
                    startActivity(Intent(this, CalendarActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_task -> {
                    startActivity(Intent(this, TaskActivity::class.java))
                    finish()
                    true
                }
                R.id.nav_profile -> true
                else -> false
            }
        }
    }

    // 🔥 FUNGSI CHART
    private fun calculateMonthlyTasks(tasks: List<Task>): List<Int> {
        val calendar = Calendar.getInstance()
        val unfinishedTasks = tasks.filter { !it.isDone }

        return unfinishedTasks.groupBy {
            calendar.timeInMillis = it.createdAt
            calendar.get(Calendar.MONTH)
        }.mapValues { it.value.size }
            .let { monthCounts ->
                List(12) { month -> monthCounts[month] ?: 0 }
            }
    }

    private fun setupChart(tasksPerMonth: List<Int>) {
        if (!::barChart.isInitialized) return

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
                ContextCompat.getColor(this@ProfileActivity, android.R.color.holo_blue_light),
                ContextCompat.getColor(this@ProfileActivity, android.R.color.holo_blue_dark)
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
}
// 🔥 MODEL DATA TUGAS (DIPASTIKAN SAMA DENGAN MAINACTIVITY, TANPA userId)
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