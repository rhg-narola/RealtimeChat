package com.chatbot.util

import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams

fun View.setEdgeInset(divider: View? = null) {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
        divider?.updateLayoutParams<ViewGroup.LayoutParams> {
            height = systemBars.top
        }
        insets
    }
}