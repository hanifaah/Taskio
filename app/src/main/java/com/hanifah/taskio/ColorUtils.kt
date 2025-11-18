package com.hanifah.taskio

import android.graphics.Color

object ColorUtils {

    private val PROFILE_COLORS = listOf(
        Color.parseColor("#4285F4"),
        Color.parseColor("#DB4437"),
        Color.parseColor("#0F9D58"),
        Color.parseColor("#F4B400"),
        Color.parseColor("#E91E63"),
        Color.parseColor("#9C27B0"),
        Color.parseColor("#00BCD4"),
        Color.parseColor("#FF9800")
    )

    fun getColorForUser(userId: String?): Int {
        if (userId == null) {
            return PROFILE_COLORS[0]
        }

        val hash = kotlin.math.abs(userId.hashCode())

        // Menggunakan modulus untuk mendapatkan indeks warna konsisten
        val index = hash % PROFILE_COLORS.size

        return PROFILE_COLORS[index]
    }
}