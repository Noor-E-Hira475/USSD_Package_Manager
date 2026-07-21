package com.example.ussdpackagemanager.utils

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.view.View
import android.widget.Toast
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.example.ussdpackagemanager.R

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

/**
 * Helper to retrieve a color resource cleanly.
 */
fun Context.color(@ColorRes id: Int): Int {
    return ContextCompat.getColor(this, id)
}

/**
 * Helper to retrieve a color state list cleanly.
 */
fun Context.colorStateList(@ColorRes id: Int): ColorStateList? {
    return ContextCompat.getColorStateList(this, id)
}

/**
 * Helper to dial a USSD or phone number cleanly, displaying system dialer.
 */
fun Context.dialNumber(ussdCode: String) {
    try {
        val encodedUssd = Uri.encode(ussdCode)
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encodedUssd"))
        startActivity(intent)
    } catch (e: Exception) {
        showToast(R.string.error_failed_open_dialer)
    }
}
