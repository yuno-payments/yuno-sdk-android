package com.yuno.payments.example.extensions

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast

private const val EXTRA_IS_SENSITIVE_BEFORE_API_33 = "android.content.extra.IS_SENSITIVE"

/**
 * Copies a value that must not be shown in clipboard previews, such as a one-time token. Android 13
 * and later show their own confirmation, so the toast is only for earlier versions.
 */
fun Context.copySensitiveToClipboard(label: String, text: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        clip.description.extras = PersistableBundle().apply { putBoolean(sensitiveExtraKey(), true) }
    }
    clipboard.setPrimaryClip(clip)
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(this, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}

private fun sensitiveExtraKey(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ClipDescription.EXTRA_IS_SENSITIVE
    } else {
        EXTRA_IS_SENSITIVE_BEFORE_API_33
    }
