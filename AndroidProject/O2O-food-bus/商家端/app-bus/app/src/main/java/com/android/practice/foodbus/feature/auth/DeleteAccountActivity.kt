package com.android.practice.foodbus.feature.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.DeleteAccountReq
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.SendSmsCodeReq
import com.android.practice.foodbus.core.network.TokenStore
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.toast
import kotlinx.coroutines.launch

/** 注销账号：必须短信验证当前绑定手机号后才真正删除账号数据。 */
class DeleteAccountActivity : AppCompatActivity() {

    private lateinit var tvCurrentPhone: TextView
    private lateinit var etPhone: EditText
    private lateinit var etCode: EditText
    private lateinit var btnSend: Button
    private lateinit var btnDelete: Button
    private lateinit var progress: ProgressBar
    private var currentPhone: String = ""
    private var timer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentPhone = intent.getStringExtra(EXTRA_PHONE) ?: ""
        setContentView(buildView())
        tvCurrentPhone.text = if (currentPhone.isNotBlank()) "当前绑定：${mask(currentPhone)}" else "当前未绑定手机号"
        if (currentPhone.isNotBlank()) etPhone.setText(currentPhone)
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    private fun buildView(): View {
        val ctx = this
        val form = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.white))
            setPadding(48, 96, 48, 48)
        }
        form.addView(TextView(ctx).apply {
            text = "‹ 返回"; textSize = 18f
            setTextColor(ContextCompat.getColor(ctx, R.color.black_50))
            setPadding(0, 0, 0, 32)
            setOnClickListener { finish() }
        })
        form.addView(TextView(ctx).apply {
            text = "注销账号"; textSize = 24f; gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.black_50))
        })
        tvCurrentPhone = TextView(ctx).apply {
            textSize = 14f; gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.text_gray))
            setPadding(0, 16, 0, 8)
        }
        form.addView(tvCurrentPhone)

        fun edit(hint: String, top: Int, type: Int) = EditText(ctx).apply {
            this.hint = hint; inputType = type
            setTextColor(ContextCompat.getColor(ctx, R.color.black_50))
            setHintTextColor(ContextCompat.getColor(ctx, R.color.text_gray))
            background = ContextCompat.getDrawable(ctx, R.drawable.bg_input)
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
        }
        fun actionButton(label: String, top: Int, click: () -> Unit) = Button(ctx).apply {
            text = label; textSize = 15f
            background = ContextCompat.getDrawable(ctx, R.drawable.bg_button)
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
            setOnClickListener { click() }
        }

        etPhone = edit("绑定手机号", 32, InputType.TYPE_CLASS_PHONE)
        etCode = edit("验证码（6 位）", 16, InputType.TYPE_CLASS_NUMBER)
        btnSend = actionButton("获取验证码", 16) { sendCode() }
        btnDelete = actionButton("确认注销", 32) { doDelete() }
        progress = ProgressBar(ctx).apply {
            isIndeterminate = true; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(80, 80).apply { topMargin = 16; gravity = Gravity.CENTER_HORIZONTAL }
        }
        form.addView(etPhone); form.addView(etCode); form.addView(btnSend); form.addView(btnDelete); form.addView(progress)
        form.addView(TextView(ctx).apply {
            text = "注销后账号及名下所有店铺、商品数据将被永久删除，不可恢复。"
            textSize = 12f; gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.danger_red))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
        })
        return ScrollView(ctx).apply { addView(form) }
    }

    private fun sendCode() {
        val phone = etPhone.text.toString().trim()
        if (!phone.matches(Regex("^1[3-9]\\d{9}$"))) { toast("请输入 11 位手机号"); return }
        if (phone != currentPhone) { toast("手机号与当前绑定手机号不一致"); return }
        btnSend.isEnabled = false
        lifecycleScope.launch {
            try {
                val result = unwrap { NetworkClient.api.sendSmsCode(SendSmsCodeReq(phone, "merchant_delete")) }
                toast("验证码已发送至 ${result.phone}，${result.expiresIn} 秒内有效")
                result.devCode?.let { etCode.setText(it) }
                timer = object : CountDownTimer(60_000, 1000) {
                    override fun onTick(m: Long) { btnSend.text = "${m / 1000} 秒后重发" }
                    override fun onFinish() { btnSend.text = "重新获取验证码"; btnSend.isEnabled = true }
                }.also { it.start() }
            } catch (e: Exception) {
                toast(e.message ?: "验证码发送失败"); btnSend.isEnabled = true
            }
        }
    }

    private fun doDelete() {
        val phone = etPhone.text.toString().trim()
        val code = etCode.text.toString().trim()
        if (phone != currentPhone) { toast("手机号与当前绑定手机号不一致"); return }
        if (!code.matches(Regex("^\\d{6}$"))) { toast("请输入 6 位验证码"); return }
        btnDelete.isEnabled = false; progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                unwrap { NetworkClient.api.deleteAccount(DeleteAccountReq(phone, code)) }
                toast("账号已注销")
                TokenStore.clear(this@DeleteAccountActivity)
                startActivity(Intent(this@DeleteAccountActivity, LoginActivity::class.java))
                finish()
            } catch (e: Exception) {
                toast(e.message ?: "注销失败"); btnDelete.isEnabled = true; progress.visibility = View.GONE
            }
        }
    }

    private fun mask(phone: String) =
        if (phone.length == 11) "${phone.substring(0, 3)}****${phone.substring(7)}" else phone

    companion object {
        const val EXTRA_PHONE = "phone"
    }
}
