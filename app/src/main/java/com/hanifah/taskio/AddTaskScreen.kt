package com.hanifah.taskio

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.hanifah.taskio.label.LabelActivity

class AddTaskScreen : AppCompatActivity() {

    private lateinit var folderView: ImageView
    private lateinit var edtTitle: TextInputEditText
    private lateinit var edtNotes: EditText
    private lateinit var btnPlus: ImageButton
    private lateinit var btnLabel: ImageButton
    private lateinit var btnSend: ImageButton
    private lateinit var notesContainer: LinearLayout

    private var selectedColor: Int = "#177FE6".toColorInt()
    private var selectedLabel: String = ""

    private var isChecklistMode = false
    private var lastEnterTime = 0L
    private val ENTER_INTERVAL = 500 // milliseconds

    private val PICK_LABEL = 200

    // Simpan reference ke TextWatcher
    private var notesTextWatcher: TextWatcher? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_add_task)

        folderView = findViewById(R.id.folderPreview)
        edtTitle = findViewById(R.id.inputtile)
        edtNotes = findViewById(R.id.inputNotes)
        btnPlus = findViewById(R.id.btnAdd)
        btnLabel = findViewById(R.id.btnLabel)
        btnSend = findViewById(R.id.btnSend)
        notesContainer = findViewById(R.id.notesContainer)

        edtTitle.filters = arrayOf(InputFilter.LengthFilter(10))

        // Warna folder - menggunakan toColorInt()
        findViewById<View>(R.id.colorBlue).setOnClickListener { changeFolderColor("#A7D8FF") }
        findViewById<View>(R.id.colorGreen).setOnClickListener { changeFolderColor("#C5E7B4") }
        findViewById<View>(R.id.colorYellow).setOnClickListener { changeFolderColor("#FFF7A5") }
        findViewById<View>(R.id.colorPink).setOnClickListener { changeFolderColor("#FFB7C5") }
        findViewById<View>(R.id.colorOrange).setOnClickListener { changeFolderColor("#FFB77D") }
        findViewById<View>(R.id.colorGray).setOnClickListener { changeFolderColor("#E0E0E0") }

        btnPlus.setOnClickListener { showAddOptions() }
        btnLabel.setOnClickListener {
            val intent = Intent(this, LabelActivity::class.java)
            startActivityForResult(intent, PICK_LABEL)
        }

        findViewById<ImageView>(R.id.btnbackadd).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        btnSend.setOnClickListener { submitTask() }

        setupNotesBehavior()
    }

    private fun changeFolderColor(color: String) {
        selectedColor = color.toColorInt()
        folderView.imageTintList = ColorStateList.valueOf(selectedColor)
    }

    private fun showAddOptions() {
        val popup = PopupMenu(this, btnPlus)
        popup.menuInflater.inflate(R.menu.menu_add_options, popup.menu)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.addChecklist -> {
                    addChecklistItem()
                    true
                }
                R.id.addText -> {
                    addTextItem()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun addChecklistItem() {
        val currentText = edtNotes.text.toString()
        if (currentText.isEmpty()) {
            edtNotes.setText("☐ ")
        } else {
            edtNotes.append("\n☐ ")
        }
        edtNotes.setSelection(edtNotes.text.length)
        isChecklistMode = true
        Toast.makeText(this, "Checklist item added", Toast.LENGTH_SHORT).show()
    }

    private fun addTextItem() {
        val currentText = edtNotes.text.toString()
        if (currentText.isEmpty()) {
            edtNotes.setText("")
        } else {
            edtNotes.append("\n")
        }
        edtNotes.setSelection(edtNotes.text.length)
        isChecklistMode = false
        Toast.makeText(this, "Text item added", Toast.LENGTH_SHORT).show()
    }

    private fun setupNotesBehavior() {
        // Buat TextWatcher baru
        notesTextWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (!isChecklistMode) return

                val text = s.toString()
                if (text.endsWith("\n")) {
                    val currentTime = System.currentTimeMillis()

                    // Double enter detection untuk keluar dari checklist mode
                    if (currentTime - lastEnterTime < ENTER_INTERVAL) {
                        isChecklistMode = false
                        Toast.makeText(this@AddTaskScreen, "Checklist mode off", Toast.LENGTH_SHORT).show()
                        lastEnterTime = 0L
                        return
                    }

                    lastEnterTime = currentTime

                    // Auto-add checklist item
                    edtNotes.append("☐ ")
                    edtNotes.setSelection(edtNotes.text.length)
                }
            }
        }

        // Tambahkan TextWatcher ke EditText
        notesTextWatcher?.let { watcher ->
            edtNotes.addTextChangedListener(watcher)
        }

        // Setup click listener untuk handle checkbox toggle
        edtNotes.setOnClickListener {
            handleCheckboxToggle()
        }
    }

    private fun handleCheckboxToggle() {
        val text = edtNotes.text.toString()
        val cursorPos = edtNotes.selectionStart
        val lines = text.split("\n")

        var currentLineStart = 0
        for (line in lines) {
            val lineEnd = currentLineStart + line.length
            if (cursorPos in currentLineStart..lineEnd) {
                if (line.startsWith("☐ ") || line.startsWith("☑ ")) {
                    // Jika klik pada area checkbox (2 karakter pertama)
                    if (cursorPos - currentLineStart <= 2) {
                        val newLine = if (line.startsWith("☐ ")) {
                            "☑ " + line.substring(2)
                        } else {
                            "☐ " + line.substring(2)
                        }

                        val newText = StringBuilder(text)
                        newText.replace(currentLineStart, lineEnd, newLine)

                        // Hapus listener sementara untuk avoid infinite loop
                        notesTextWatcher?.let { watcher ->
                            edtNotes.removeTextChangedListener(watcher)
                        }

                        edtNotes.setText(newText)
                        edtNotes.setSelection(cursorPos)

                        // Tambah kembali listener
                        notesTextWatcher?.let { watcher ->
                            edtNotes.addTextChangedListener(watcher)
                        }
                        break
                    }
                }
                break
            }
            currentLineStart = lineEnd + 1 // +1 untuk newline character
        }
    }

    private fun submitTask() {
        val title = edtTitle.text.toString().trim()
        val notes = edtNotes.text.toString().trim()

        if (title.isEmpty()) {
            Toast.makeText(this, "Please add a title", Toast.LENGTH_SHORT).show()
            return
        }
        if (notes.isEmpty()) {
            Toast.makeText(this, "Please add notes", Toast.LENGTH_SHORT).show()
            return
        }

        // Deteksi apakah ini checklist berdasarkan format
        val isChecklist = notes.contains("☐") || notes.contains("☑")

        // Format notes untuk Firebase (tetap menggunakan format asli)
        val formattedNotes = formatNotesForFirebase(notes)

        uploadTaskToFirebase(title, formattedNotes, selectedColor, selectedLabel, isChecklist)
    }

    private fun formatNotesForFirebase(notes: String): String {
        // Konversi checkbox symbols ke format yang diinginkan
        return notes.replace("☐", "[ ]").replace("☑", "[x]")
    }

    private fun uploadTaskToFirebase(
        title: String,
        notes: String,
        color: Int,
        label: String,
        isChecklist: Boolean
    ) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: run {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val database = FirebaseDatabase.getInstance().reference.child("tasks")
        val taskId = database.push().key ?: return

        val taskData = hashMapOf(
            "id" to taskId,
            "userId" to userId,
            "title" to title,
            "notes" to notes,
            "color" to color,
            "label" to label,
            "isChecklist" to isChecklist,
            "isDone" to false,
            "createdAt" to System.currentTimeMillis()
        )

        database.child(taskId).setValue(taskData)
            .addOnSuccessListener { showSuccessDialog() }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Database error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showSuccessDialog() {
        AlertDialog.Builder(this)
            .setTitle("Task Added")
            .setMessage("Yes, your task has been added!")
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            }
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_LABEL && resultCode == RESULT_OK) {
            selectedLabel = data?.getStringExtra("LABEL") ?: ""
            Toast.makeText(this, "Label selected: $selectedLabel", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Cleanup TextWatcher untuk menghindari memory leak
        notesTextWatcher?.let { watcher ->
            edtNotes.removeTextChangedListener(watcher)
        }
    }
}