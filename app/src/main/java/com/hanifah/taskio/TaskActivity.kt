package com.hanifah.taskio

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class TaskActivity : AppCompatActivity() {

    // 🔥 MODEL DATA SINKRON DENGAN FIREBASE
    data class TaskItem(
        val id: String = "",
        val title: String = "",
        val notes: Any? = null,
        val color: Any = 0,
        val label: String = "",
        val isChecklist: Boolean = false,
        val isDone: Boolean = false,
        val createdAt: Long = 0
    ) {
        constructor() : this("", "", null, 0, "", false, false, 0)
    }

    private lateinit var rvTasks: RecyclerView
    private lateinit var tvEmptyState: TextView
    private lateinit var taskAdapter: TaskAdapter
    private val taskList = mutableListOf<TaskItem>()

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task)

        rvTasks = findViewById(R.id.rvTasks)
        tvEmptyState = findViewById(R.id.tvEmptyState)

        // ✅ FIX: Gunakan key "taskId" yang sama dengan DetailTaskScreen
        taskAdapter = TaskAdapter(taskList) { task ->
            val intent = Intent(this, DetailTaskScreen::class.java)
            intent.putExtra("taskId", task.id)   // ⬅ KEY DIPERBAIKI MENJADI "taskId"
            Log.d("TaskActivity", "Membuka task dengan ID: ${task.id}, Title: ${task.title}")
            startActivity(intent)
            true
        }

        rvTasks.layoutManager = LinearLayoutManager(this)
        rvTasks.adapter = taskAdapter

        loadAllTasksFromFirebase()
        setupBottomNavigation()
    }

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigationView)
        bottomNav.selectedItemId = R.id.nav_task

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
                R.id.nav_task -> true
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    finish()
                    true
                }
                else -> false
            }
        }
    }

    private fun loadAllTasksFromFirebase() {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            Log.e("Firebase", "User not logged in.")
            updateUI(emptyList())
            return
        }

        val dbRef = FirebaseDatabase.getInstance().reference.child("tasks")

        dbRef.addListenerForSingleValueEvent(object : ValueEventListener {
            @RequiresApi(Build.VERSION_CODES.O)
            override fun onDataChange(snapshot: DataSnapshot) {
                taskList.clear()

                for (taskSnapshot in snapshot.children) {
                    try {
                        val taskId = taskSnapshot.key ?: continue // ⬅ DAPATKAN ID DARI KEY
                        val task = taskSnapshot.getValue(TaskItem::class.java)

                        if (task != null && taskSnapshot.child("userId").value == userId) {
                            // ✅ FIX: Set ID task dengan benar
                            val taskWithId = task.copy(id = taskId)
                            taskList.add(taskWithId)
                            Log.d("TaskActivity", "Loaded task: ${taskWithId.title} with ID: ${taskWithId.id}")
                        }
                    } catch (e: Exception) {
                        Log.e("TaskActivity", "Parsing error for task ${taskSnapshot.key}: ${e.message}")
                    }
                }

                val sortedTasks = taskList.sortedByDescending { it.createdAt }
                updateUI(sortedTasks)

                Log.d("TaskActivity", "Total tasks loaded: ${taskList.size}")
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("Firebase", "Database error: ${error.message}")
                updateUI(emptyList())
            }
        })
    }

    private fun updateUI(tasks: List<TaskItem>) {
        if (tasks.isEmpty()) {
            rvTasks.visibility = View.GONE
            tvEmptyState.visibility = View.VISIBLE
        } else {
            rvTasks.visibility = View.VISIBLE
            tvEmptyState.visibility = View.GONE

            taskList.clear()
            taskList.addAll(tasks)
            taskAdapter.notifyDataSetChanged()
        }
    }

    // ------------------- ADAPTER RECYCLERVIEW -------------------
    class TaskAdapter(
        private val tasks: List<TaskItem>,
        private val onItemClick: (TaskItem) -> Boolean
    ) : RecyclerView.Adapter<TaskAdapter.TaskViewHolder>() {

        class TaskViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvTaskTitle: TextView = view.findViewById(R.id.tvTaskTitle)
            val tvTaskDate: TextView = view.findViewById(R.id.tvTaskDate)
            val tvTaskLabel: TextView = view.findViewById(R.id.tvTaskLabel)
            val colorIndicator: View = view.findViewById(R.id.colorIndicator)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TaskViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_task_list, parent, false)
            return TaskViewHolder(view)
        }

        @RequiresApi(Build.VERSION_CODES.O)
        override fun onBindViewHolder(holder: TaskViewHolder, position: Int) {
            val task = tasks[position]

            holder.tvTaskTitle.text = task.title
            holder.tvTaskLabel.text = task.label

            if (task.createdAt > 0) {
                val date = Instant.ofEpochMilli(task.createdAt)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()

                val formatter = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale("id", "ID"))
                holder.tvTaskDate.text = "Due: ${date.format(formatter)}"
            } else {
                holder.tvTaskDate.text = "Tanggal tidak ditentukan"
            }

            // Warna indikator
            holder.colorIndicator.setBackgroundColor(parseColor(task.color))

            holder.itemView.setOnClickListener {
                Log.d("TaskAdapter", "Task clicked: ${task.title}, ID: ${task.id}")
                onItemClick(task)
            }
        }

        private fun parseColor(color: Any?): Int {
            if (color == null || color == 0) return Color.RED

            return try {
                when (color) {
                    is String -> Color.parseColor(color)
                    is Long -> color.toInt()
                    is Int -> color
                    else -> Color.RED
                }
            } catch (e: Exception) {
                Color.RED
            }
        }

        override fun getItemCount(): Int = tasks.size
    }
}