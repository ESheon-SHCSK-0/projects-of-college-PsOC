package com.android.practice.food.core.util

import android.app.Activity
import android.content.Context
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.fragment.app.Fragment
import coil.load
import com.android.practice.food.R
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Context.toast(msg: String, duration: Int = Toast.LENGTH_SHORT) {
    Toast.makeText(this, msg, duration).show()
}

fun Fragment.toast(msg: String, duration: Int = Toast.LENGTH_SHORT) =
    requireContext().toast(msg, duration)

fun ImageView.loadImage(url: String?) {
    if (url.isNullOrBlank()) {
        setImageResource(R.drawable.img_default_store_image)
    } else {
        // 商家端上传的图片保存为 /uploads/xxx，按当前后端地址解析
        val full = if (url.startsWith("/uploads/"))
            com.android.practice.food.BuildConfig.API_BASE_URL.trimEnd('/') + url else url
        load(full) {
            crossfade(true)
            error(R.drawable.ic_failed_image)
            placeholder(R.drawable.img_default_store_image)
        }
    }
}

fun money(v: Double): String = String.format(Locale.CHINA, "%.2f", v)

fun formatTime(ms: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(ms))

fun formatCountdown(seconds: Long): String {
    if (seconds <= 0) return "00:00"
    val m = seconds / 60
    val s = seconds % 60
    return String.format(Locale.CHINA, "%02d:%02d", m, s)
}

fun orderStatusText(status: String): String = when (status) {
    "pending_payment" -> "待支付"
    "paid" -> "已完成"
    "unfinished", "cancelled" -> "未完成"
    else -> status
}

/** 已完成/未完成订单允许删除与勾选；待支付订单不允许。 */
fun orderDeletable(status: String): Boolean = status != "pending_payment"

fun payChannelName(method: String): String = when (method) {
    "wechat" -> "微信支付"
    "alipay" -> "支付宝"
    "unionpay" -> "银联支付"
    else -> method
}

fun showConfirm(
    context: Context,
    title: String,
    message: String,
    onPositive: () -> Unit
) {
    MaterialAlertDialogBuilder(context)
        .setTitle(title)
        .setMessage(message)
        .setNegativeButton("取消", null)
        .setPositiveButton("确定") { _, _ -> onPositive() }
        .show()
}

fun View.goneIf(condition: Boolean) {
    visibility = if (condition) View.GONE else View.VISIBLE
}
