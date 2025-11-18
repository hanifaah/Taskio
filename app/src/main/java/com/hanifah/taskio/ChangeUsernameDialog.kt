package com.hanifah.taskio

import android.os.Bundle
import android.text.InputFilter
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class ChangeUsernameDialog : DialogFragment() {

    var onUsernameUpdated: ((String) -> Unit)? = null

    companion object {
        private const val ARG_CURRENT_USERNAME = "current_username"

        fun newInstance(currentUsername: String): ChangeUsernameDialog {
            val fragment = ChangeUsernameDialog()
            val args = Bundle().apply {
                putString(ARG_CURRENT_USERNAME, currentUsername)
            }
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Style yang diperlukan untuk tampilan dialog kustom
        setStyle(STYLE_NORMAL, R.style.CustomDialogTheme)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_change_username_dialog, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val etNewUsername = view.findViewById<EditText>(R.id.etNewUsername)
        val btnCancel = view.findViewById<Button>(R.id.btnCancel)
        val btnSave = view.findViewById<Button>(R.id.btnSave)
        val tvCharCount = view.findViewById<TextView>(R.id.tvCharCount)

        val currentUsername = arguments?.getString(ARG_CURRENT_USERNAME) ?: ""
        etNewUsername.setText(currentUsername)

        val maxLength = 15
        etNewUsername.filters = arrayOf(InputFilter.LengthFilter(maxLength))
        tvCharCount.text = "${currentUsername.length}/${maxLength}"

        etNewUsername.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                tvCharCount.text = "${s?.length ?: 0}/${maxLength}"
            }
        })

        btnCancel.setOnClickListener { dismiss() }

        btnSave.setOnClickListener {
            val newUsername = etNewUsername.text.toString().trim()
            if (newUsername.isEmpty()) {
                etNewUsername.error = "Username tidak boleh kosong"
                return@setOnClickListener
            }

            if (newUsername == currentUsername) {
                Toast.makeText(context, "Username tidak berubah", Toast.LENGTH_SHORT).show()
                dismiss()
                return@setOnClickListener
            }

            updateUsernameInFirebase(newUsername)
        }
    }

    private fun updateUsernameInFirebase(newUsername: String) {
        val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return

        FirebaseDatabase.getInstance().reference
            .child("users")
            .child(userId)
            .child("username")
            .setValue(newUsername)
            .addOnSuccessListener {
                Toast.makeText(context, "Username berhasil diubah!", Toast.LENGTH_SHORT).show()
                onUsernameUpdated?.invoke(newUsername)
                dismiss()
            }
            .addOnFailureListener { e ->
                Log.e("ChangeUsernameDialog", "Failed to update username", e)
                Toast.makeText(context, "Gagal mengubah username", Toast.LENGTH_LONG).show()
            }
    }
}