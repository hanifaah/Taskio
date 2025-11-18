package com.hanifah.taskio

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.view.WindowInsetsController
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.hanifah.taskio.label.LabelActivity

class DetailTaskScreen : AppCompatActivity() {

    private lateinit var tvCategory: TextView
    private lateinit var folderLayout: ImageButton
    private lateinit var folderLabel: TextView
    private lateinit var btnSave: Button
    private lateinit var btnDeleteTask: View
    private lateinit var subtaskContainer: LinearLayout
    private lateinit var tvDateTime: TextView

    private lateinit var titleInput: TextView
    private lateinit var notesInput: EditText

    private lateinit var btnPlus: ImageButton

    private lateinit var btnLabel: ImageButton

    private var selectedCategory: String? = null
    private var selectedColor: String = "#A7D8FF"
    private var selectedLabel: String = ""
    private val subtaskList = mutableListOf<SubTask>()

    private lateinit var taskId: String

    private val db = FirebaseDatabase.getInstance().getReference("tasks")
    private val labelsDb = FirebaseDatabase.getInstance().getReference("labels")

    private val colorMap = mapOf(
        R.id.colorBlue to "#A7D8FF",
        R.id.colorGreen to "#C5E7B4",
        R.id.colorYellow to "#FFF7A5",
        R.id.colorGray to "#E0E0E0",
        R.id.colorPink to "#FFB7C5",
        R.id.colorOrange to "#FFB77D"
    )

    private var isEdited = false
    private var isChecklistMode = false
    private var lastEnterTime = 0L
    private val ENTER_INTERVAL = 500 // milliseconds
    private val PICK_LABEL = 200

    // Simpan reference ke TextWatcher
    private var notesTextWatcher: TextWatcher? = null

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_detail_task)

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

        taskId = intent.getStringExtra("taskId") ?: ""

        if (taskId.isEmpty()) {
            Toast.makeText(this, "Error: Task ID tidak ditemukan", Toast.LENGTH_SHORT).show()
            Log.e("DetailTaskScreen", "Task ID is empty!")
            finish()
            return
        }

        initViews()
        loadTask(taskId)
        setupColorPicker()
        setupCategoryAction()
        setupSaveButton()
        setupDeleteButton()
        setupBackPressedHandler()
        setupNotesBehavior()
    }

    private fun initViews() {
        tvCategory = findViewById(R.id.tvCategory)
        folderLayout = findViewById(R.id.folderLayout)
        folderLabel = findViewById(R.id.folderLabel)
        btnSave = findViewById(R.id.btnSave)
        btnDeleteTask = findViewById(R.id.btnDeleteTask)
        tvDateTime = findViewById(R.id.dateTime)
        titleInput = findViewById(R.id.folderLabel)
        notesInput = findViewById(R.id.inputNotes)
        btnPlus = findViewById(R.id.btnAdd)
        btnLabel = findViewById(R.id.btnLabel)

        btnPlus.setOnClickListener { showAddOptions() }
        btnLabel.setOnClickListener {
            val intent = Intent(this, LabelActivity::class.java)
            startActivityForResult(intent, PICK_LABEL)
        }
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

    // ===============================================================
    // LOAD TASK FROM FIREBASE (FIXED)
    // ===============================================================
    private fun loadTask(id: String) {
        Log.d("DetailTaskScreen", "Loading task with ID: $id")

        db.child(id).get().addOnSuccessListener { snapshot ->

            if (!snapshot.exists()) {
                Toast.makeText(this, "Task tidak ditemukan di database", Toast.LENGTH_SHORT).show()
                Log.e("DetailTaskScreen", "Task with ID $id does not exist in Firebase")
                finish()
                return@addOnSuccessListener
            }

            // ✅ DEBUG: Print semua data yang ada
            Log.d("DetailTaskScreen", "All data from Firebase for task $id:")
            for (child in snapshot.children) {
                Log.d("DetailTaskScreen", "${child.key} = ${child.value}")
            }

            // ✅ FIX: Baca data dengan key yang tepat dan konsisten
            val title = snapshot.child("title").value?.toString() ?: ""
            val label = snapshot.child("label").value?.toString() ?: ""
            val notes = snapshot.child("notes").value?.toString() ?: ""
            val color = snapshot.child("color").value
            val createdAt = snapshot.child("createdAt").value?.toString() ?: ""
            val isChecklist = snapshot.child("isChecklist").value as? Boolean ?: false

            // ✅ Set data ke UI
            titleInput.text = title
            folderLabel.text = title

            val displayNotes = formatNotesFromFirebase(notes)
            notesInput.setText(displayNotes)

            isChecklistMode = isChecklist

            // ✅ Set category - jika kosong gunakan "No Category"
            selectedCategory = label.ifEmpty { "No Category" }
            tvCategory.text = selectedCategory

            // ✅ FIX: Handle color conversion properly
            try {
                val colorInt = when (color) {
                    is Long -> color.toInt()
                    is Int -> color
                    is String -> color.toIntOrNull() ?: Color.parseColor("#A7D8FF")
                    else -> Color.parseColor("#A7D8FF")
                }
                folderLayout.setColorFilter(colorInt)
                updateSelectedColorFromValue(colorInt)
            } catch (e: Exception) {
                Log.e("DetailTaskScreen", "Error parsing color: ${e.message}")
                folderLayout.setColorFilter(Color.parseColor("#A7D8FF"))
                selectedColor = "#A7D8FF"
            }

            tvDateTime.text = formatDateTime(createdAt)

            // ✅ Debug log untuk memastikan data terbaca dengan benar
            Log.d("DetailTaskScreen", "Successfully loaded task - Title: '$title', Label: '$label', Notes: '$notes', Color: $color, Checklist: $isChecklist")

        }.addOnFailureListener {
            Toast.makeText(this, "Gagal memuat data dari Firebase", Toast.LENGTH_SHORT).show()
            Log.e("DetailTaskScreen", "Failed to load task: ${it.message}")
        }
    }

    private fun loadSubtasks() {
        // Clear existing subtasks
        subtaskContainer.removeAllViews()
        subtaskList.clear()

        // Anda bisa menambahkan logic untuk load subtasks dari Firebase jika ada
        // Untuk sekarang, kita akan menampilkan placeholder
        Log.d("DetailTaskScreen", "Loading subtasks for task: $taskId")
    }

    private fun formatNotesFromFirebase(notes: String): String {
        return notes.replace("[ ]", "☐ ").replace("[x]", "☑ ")
    }

    private fun formatDateTime(timestamp: String): String {
        return try {
            val time = timestamp.toLong()
            val date = java.util.Date(time)
            val format = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
            format.format(date)
        } catch (e: Exception) {
            "Unknown date"
        }
    }

    private fun updateSelectedColorFromValue(colorValue: Int) {
        val hexColor = String.format("#%06X", 0xFFFFFF and colorValue)

        selectedColor = when {
            colorValue == Color.parseColor("#A7D8FF") || hexColor == "#A7D8FF" -> "#A7D8FF"
            colorValue == Color.parseColor("#C5E7B4") || hexColor == "#C5E7B4" -> "#C5E7B4"
            colorValue == Color.parseColor("#FFF7A5") || hexColor == "#FFF7A5" -> "#FFF7A5"
            colorValue == Color.parseColor("#E0E0E0") || hexColor == "#E0E0E0" -> "#E0E0E0"
            colorValue == Color.parseColor("#FFB7C5") || hexColor == "#FFB7C5" -> "#FFB7C5"
            colorValue == Color.parseColor("#FFB77D") || hexColor == "#FFB77D" -> "#FFB77D"
            else -> "#A7D8FF"
        }

        Log.d("DetailTaskScreen", "Color value: $colorValue, Hex: $hexColor, Selected: $selectedColor")
    }

    // ===============================================================
    // NOTES BEHAVIOR (CHECKLIST SUPPORT)
    // ===============================================================
    private fun setupNotesBehavior() {
        notesTextWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (!isChecklistMode) return

                val text = s.toString()
                if (text.endsWith("\n")) {
                    val currentTime = System.currentTimeMillis()

                    if (currentTime - lastEnterTime < ENTER_INTERVAL) {
                        isChecklistMode = false
                        Toast.makeText(this@DetailTaskScreen, "Checklist mode off", Toast.LENGTH_SHORT).show()
                        lastEnterTime = 0L
                        return
                    }

                    lastEnterTime = currentTime
                    notesInput.append("☐ ")
                    notesInput.setSelection(notesInput.text.length)
                }
            }
        }

        notesTextWatcher?.let { watcher ->
            notesInput.addTextChangedListener(watcher)
        }

        notesInput.setOnClickListener {
            handleCheckboxToggle()
        }

        notesInput.setOnLongClickListener {
            showNotesModeOptions()
            true
        }
    }

    private fun handleCheckboxToggle() {
        val text = notesInput.text.toString()
        val cursorPos = notesInput.selectionStart
        val lines = text.split("\n")

        var currentLineStart = 0
        for (line in lines) {
            val lineEnd = currentLineStart + line.length
            if (cursorPos in currentLineStart..lineEnd) {
                if (line.startsWith("☐ ") || line.startsWith("☑ ")) {
                    if (cursorPos - currentLineStart <= 2) {
                        val newLine = if (line.startsWith("☐ ")) {
                            "☑ " + line.substring(2)
                        } else {
                            "☐ " + line.substring(2)
                        }

                        val newText = StringBuilder(text)
                        newText.replace(currentLineStart, lineEnd, newLine)

                        notesTextWatcher?.let { watcher ->
                            notesInput.removeTextChangedListener(watcher)
                        }

                        notesInput.setText(newText)
                        notesInput.setSelection(cursorPos)

                        notesTextWatcher?.let { watcher ->
                            notesInput.addTextChangedListener(watcher)
                        }

                        isEdited = true
                        break
                    }
                }
                break
            }
            currentLineStart = lineEnd + 1
        }
    }

    private fun showNotesModeOptions() {
        val options = arrayOf("Add Checklist Item", "Add Text", "Toggle Checklist Mode")

        AlertDialog.Builder(this)
            .setTitle("Notes Options")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> addChecklistItem()
                    1 -> addTextItem()
                    2 -> toggleChecklistMode()
                }
            }
            .show()
    }

    private fun addChecklistItem() {
        val currentText = notesInput.text.toString()
        if (currentText.isEmpty()) {
            notesInput.setText("☐ ")
        } else {
            notesInput.append("\n☐ ")
        }
        notesInput.setSelection(notesInput.text.length)
        isChecklistMode = true
        isEdited = true
        Toast.makeText(this, "Checklist item added", Toast.LENGTH_SHORT).show()
    }

    private fun addTextItem() {
        val currentText = notesInput.text.toString()
        if (currentText.isEmpty()) {
            notesInput.setText("")
        } else {
            notesInput.append("\n")
        }
        notesInput.setSelection(notesInput.text.length)
        isChecklistMode = false
        isEdited = true
        Toast.makeText(this, "Text item added", Toast.LENGTH_SHORT).show()
    }

    private fun toggleChecklistMode() {
        isChecklistMode = !isChecklistMode
        Toast.makeText(this,
            if (isChecklistMode) "Checklist mode ON" else "Checklist mode OFF",
            Toast.LENGTH_SHORT).show()
        isEdited = true
    }

    // ===============================================================
    // CATEGORY LOGIC
    // ===============================================================
    private fun loadCategories(callback: (List<Pair<String, String>>) -> Unit) {
        labelsDb.get().addOnSuccessListener { snapshot ->

            val list = mutableListOf<Pair<String, String>>()

            for (labelSnap in snapshot.children) {
                val id = labelSnap.child("id").value?.toString() ?: continue
                val name = labelSnap.child("name").value?.toString() ?: continue
                list.add(id to name)
            }

            callback(list)

        }.addOnFailureListener {
            callback(emptyList())
        }
    }

    private fun setupCategoryAction() {
        tvCategory.setOnClickListener {

            loadCategories { categories ->

                val names = categories.map { it.second }
                val options = names + "Tambah kategori baru"

                AlertDialog.Builder(this)
                    .setTitle("Pilih kategori")
                    .setItems(options.toTypedArray()) { _, which ->

                        if (which == options.size - 1) {
                            showAddCategoryDialog()
                        } else {
                            selectedCategory = options[which]
                            tvCategory.text = selectedCategory
                            isEdited = true
                        }
                    }.show()
            }
        }
    }

    private fun showAddCategoryDialog() {
        val input = EditText(this)
        input.hint = "Nama kategori baru"

        AlertDialog.Builder(this)
            .setTitle("Tambah kategori")
            .setView(input)
            .setPositiveButton("Simpan") { _, _ ->

                val newLabelName = input.text.toString().trim()
                if (newLabelName.isEmpty()) return@setPositiveButton

                val newId = labelsDb.push().key!!

                val data = mapOf(
                    "id" to newId,
                    "name" to newLabelName,
                    "userId" to FirebaseAuth.getInstance().currentUser?.uid
                )

                labelsDb.child(newId).setValue(data)

                selectedCategory = newLabelName
                tvCategory.text = newLabelName
                isEdited = true
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    // ===============================================================
    // COLOR PICKER
    // ===============================================================
    private fun setupColorPicker() {
        colorMap.forEach { (id, hex) ->
            val view = findViewById<View>(id)

            view.setOnClickListener {
                selectedColor = hex
                folderLayout.setColorFilter(hex.toColorInt())
                isEdited = true
                Log.d("DetailTaskScreen", "Color selected: $hex")
            }
        }
    }

    // ===============================================================
    // SAVE + DELETE (FIXED)
    // ===============================================================
    private fun setupSaveButton() {
        btnSave.setOnClickListener {
            val title = titleInput.text?.toString()?.trim() ?: ""
            if (title.isEmpty()) {
                Toast.makeText(this, "Judul task tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val notesText = notesInput.text.toString().trim()
            val isChecklist = notesText.contains("☐") || notesText.contains("☑")
            val formattedNotes = formatNotesForFirebase(notesText)

            val updatedTask = hashMapOf<String, Any>(
                "title" to title,
                "notes" to formattedNotes,
                "label" to (selectedLabel ?: selectedCategory ?: "No Category"),
                "color" to selectedColor.toColorInt(),
                "isChecklist" to isChecklist
            )

            Log.d("DetailTaskScreen", "Updating task $taskId with: $updatedTask")

            db.child(taskId).updateChildren(updatedTask)
                .addOnSuccessListener {
                    Toast.makeText(this, "Task berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    Log.d("DetailTaskScreen", "Task updated successfully")
                    finish()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Gagal memperbarui: ${e.message}", Toast.LENGTH_SHORT).show()
                    Log.e("DetailTaskScreen", "Update failed: ${e.message}")
                }
        }
    }

    private fun formatNotesForFirebase(notes: String): String {
        return notes.replace("☐ ", "[ ]").replace("☑ ", "[x]")
    }

    private fun setupDeleteButton() {
        btnDeleteTask.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus Task?")
                .setMessage("Task ini akan hilang dari semua kategori.")
                .setPositiveButton("Hapus") { _, _ ->
                    db.child(taskId).removeValue()
                    Toast.makeText(this, "Task berhasil dihapus", Toast.LENGTH_SHORT).show()
                    Log.d("DetailTaskScreen", "Task deleted: $taskId")
                    finish()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == PICK_LABEL && resultCode == RESULT_OK) {
            selectedLabel = data?.getStringExtra("LABEL") ?: ""
            Toast.makeText(this, "Label selected: $selectedLabel", Toast.LENGTH_SHORT).show()
        }
    }

    // ===============================================================
    // BACK CONFIRMATION
    // ===============================================================
    private fun setupBackPressedHandler() {
        findViewById<View>(R.id.btnBack).setOnClickListener {
            if (!isEdited) {
                finish()
            } else {
                AlertDialog.Builder(this)
                    .setTitle("Keluar?")
                    .setMessage("Perubahan belum disimpan. Yakin keluar?")
                    .setPositiveButton("Keluar") { _, _ -> finish() }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        notesTextWatcher?.let { watcher ->
            notesInput.removeTextChangedListener(watcher)
        }
    }

    data class SubTask(
        val title: String,
        val done: Boolean
    )
}