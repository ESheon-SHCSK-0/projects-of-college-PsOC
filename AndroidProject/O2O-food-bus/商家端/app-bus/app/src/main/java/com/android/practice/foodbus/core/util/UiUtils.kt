package com.android.practice.foodbus.core.util

import android.app.Activity
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

fun Activity.toast(message: String) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}

fun Fragment.toast(message: String) {
    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
}

fun Activity.confirm(title: String, message: String, onYes: () -> Unit) {
    MaterialAlertDialogBuilder(this)
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton("取消", null)
        .setPositiveButton("确定") { _, _ -> onYes() }
        .show()
}

/** 三按钮确认弹窗：取消 / 次操作 / 主操作。 */
fun Activity.confirm(
    title: String,
    message: String,
    onPrimary: () -> Unit,
    primaryLabel: String,
    onSecondary: () -> Unit,
    secondaryLabel: String
) {
    MaterialAlertDialogBuilder(this)
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton("取消", null)
        .setNeutralButton(secondaryLabel) { _, _ -> onSecondary() }
        .setPositiveButton(primaryLabel) { _, _ -> onPrimary() }
        .show()
}
