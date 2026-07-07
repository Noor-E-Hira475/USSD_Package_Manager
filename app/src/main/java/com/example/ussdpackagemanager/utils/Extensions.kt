package com.example.ussdpackagemanager.utils

import android.content.Context
import android.view.View
import android.widget.Toast

/**
 * Shows a short length toast message.
 */
fun Context.showToast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

/**
 * Shows a short length toast message using a string resource ID.
 */
fun Context.showToast(resId: Int) {
    Toast.makeText(this, resId, Toast.LENGTH_SHORT).show()
}

/**
 * Sets visibility of the view to VISIBLE.
 */
fun View.visible() {
    this.visibility = View.VISIBLE
}

/**
 * Sets visibility of the view to GONE.
 */
fun View.gone() {
    this.visibility = View.GONE
}
