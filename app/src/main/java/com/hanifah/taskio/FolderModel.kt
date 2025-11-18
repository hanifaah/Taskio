package com.hanifah.taskio

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class FolderModel(
    var id: String = "",
    var name: String = "",
    var color: String = "#87CEEB",
    var fileCount: Int = 0,
    var createdAt: Long = System.currentTimeMillis(),
    var updatedAt: Long = System.currentTimeMillis()
) : Parcelable {

    // Secondary constructor for easy creation
    constructor(name: String, color: String, fileCount: Int) : this(
        id = "",
        name = name,
        color = color,
        fileCount = fileCount,
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis()
    )

    // Method to update folder name
    fun updateName(newName: String) {
        name = newName
        updatedAt = System.currentTimeMillis()
    }

    // Method to update folder color
    fun updateColor(newColor: String) {
        color = newColor
        updatedAt = System.currentTimeMillis()
    }

    // Method to update file count
    fun updateFileCount(newCount: Int) {
        fileCount = newCount
        updatedAt = System.currentTimeMillis()
    }

    // Method to increment file count
    fun incrementFileCount() {
        fileCount++
        updatedAt = System.currentTimeMillis()
    }

    // Method to decrement file count
    fun decrementFileCount() {
        if (fileCount > 0) {
            fileCount--
            updatedAt = System.currentTimeMillis()
        }
    }
}