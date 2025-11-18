package com.hanifah.taskio.label

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.hanifah.taskio.R

data class LabelModel(
    var id: String = "",
    var label: String = "",
    var userId: String = ""
)

class LabelActivity : AppCompatActivity() {

    private lateinit var adapter: LabelAdapter
    private val labels = mutableListOf<LabelModel>()
    private lateinit var database: DatabaseReference
    private val auth = FirebaseAuth.getInstance()
    private var selectedLabelName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_label)

        database = FirebaseDatabase.getInstance().getReference("labels")

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val etSearch = findViewById<EditText>(R.id.etSearchLabel)
        val rvLabels = findViewById<RecyclerView>(R.id.rvLabels)

        adapter = LabelAdapter(
            labels,
            onLabelClick = { label ->
                selectedLabelName = label.label

                val intent = Intent()
                intent.putExtra("LABEL", selectedLabelName)
                setResult(RESULT_OK, intent)
                finish()

                Toast.makeText(this, "Use label: ${label.label}", Toast.LENGTH_SHORT).show()
            },
            onCreateNew = { name ->
                val currentUser = auth.currentUser
                if (currentUser == null) {
                    Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
                    return@LabelAdapter
                }

                val id = database.push().key!!
                val newLabel = LabelModel(id, name, currentUser.uid)
                database.child(id).setValue(newLabel)
                Toast.makeText(this, "Label \"$name\" created", Toast.LENGTH_SHORT).show()
            },
            onEditLabel = { label ->
                showEditDialog(label)
            },
            onDeleteLabel = { label ->
                database.child(label.id).removeValue()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Label deleted", Toast.LENGTH_SHORT).show()
                    }
            }
        )

        rvLabels.layoutManager = LinearLayoutManager(this)
        rvLabels.adapter = adapter

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterLabels(s.toString())
            }
        })

        loadLabels()
    }

    private fun loadLabels() {
        val currentUser = auth.currentUser ?: return
        val userId = currentUser.uid

        database.addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                labels.clear()
                for (child in snapshot.children) {
                    val label = child.getValue(LabelModel::class.java)
                    if (label != null && label.userId == userId) {
                        labels.add(label)
                    }
                }
                adapter.updateData(labels)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }

    private fun filterLabels(query: String) {
        val filtered = labels.filter { it.label.contains(query, true) }
        adapter.updateData(filtered, query)
    }

    private fun showEditDialog(label: LabelModel) {
        val editText = EditText(this)
        editText.setText(label.label)

        AlertDialog.Builder(this)
            .setTitle("Edit Label")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val newName = editText.text.toString()
                if (newName.isNotBlank()) {
                    val updated = label.copy(label = newName)
                    database.child(label.id).setValue(updated)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
