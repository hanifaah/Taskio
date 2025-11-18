package com.hanifah.taskio.search

import android.annotation.SuppressLint
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import android.graphics.Color
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.hanifah.taskio.R

data class TaskModel(
    val id: String = "",
    val title: String = "",
    val notes: String = "",
    val label: String = "",
    val userId: String = ""
)

class SearchActivity : AppCompatActivity() {

    private lateinit var etSearch: EditText
    private lateinit var textLabel: TextView
    private lateinit var rvFolders: RecyclerView
    private lateinit var searchAdapter: SearchAdapter
    private lateinit var database: DatabaseReference
    private val auth = FirebaseAuth.getInstance()

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_search)

        etSearch = findViewById(R.id.etSearchLabel)
        rvFolders = findViewById(R.id.rvFolders)
        textLabel = findViewById(R.id.tvFolderName)

        searchAdapter = SearchAdapter(emptyList<SearchModel>())
        rvFolders.layoutManager = GridLayoutManager(this, 2)
        rvFolders.adapter = searchAdapter

        database = FirebaseDatabase.getInstance().getReference("tasks")

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}

            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s.toString().trim()
                if (query.isNotEmpty()) {
                    searchTasksByLabel(query)
                } else {
                    searchAdapter.updateData(emptyList())
                }
            }
        })
    }

    private fun searchTasksByLabel(labelQuery: String) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = currentUser.uid

        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tasks = mutableListOf<SearchModel>()
                for (taskSnapshot in snapshot.children) {

                    val taskId = taskSnapshot.key ?: ""
                    val label = taskSnapshot.child("label").getValue(String::class.java) ?: ""
                    val title = taskSnapshot.child("title").getValue(String::class.java) ?: ""
                    val uid = taskSnapshot.child("userId").getValue(String::class.java) ?: ""
                    val color = taskSnapshot.child("color").getValue(Int::class.java) ?: Color.parseColor("#177FE6")

                    if (uid == userId && label.equals(labelQuery, ignoreCase = true)) {
                        tasks.add(SearchModel(taskId, title, color))
                    }
                }

                searchAdapter.updateData(tasks)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }
}
