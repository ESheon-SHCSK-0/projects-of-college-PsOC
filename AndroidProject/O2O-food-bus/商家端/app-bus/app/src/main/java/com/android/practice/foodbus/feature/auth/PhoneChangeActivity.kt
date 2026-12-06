package com.android.practice.foodbus.feature.auth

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
import com.android.practice.foodbus.core.network.ChangePhoneReq
import com.android.practice.foodbus.core.network.MerchantVo
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.SendSmsCodeReq
import com.android.practice.foodbus.core.network.TokenStore
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.toast
import kotlinx.coroutines.launch

/**
 * 换绑手机号：先验证旧手机号（解绑），再验证新手机号（绑定）。
 * 只有点「确认换绑」且两个验证码都通过后才更新；未提交直接退出则绑定信息不变。
 */
class PhoneChangeActivity : AppCompatActivity() {

    private lateinit var tvCurrentPhone: TextView
    private lateinit var etOldPhone: EditText
    private lateinit var etOldCode: EditText
    private lateinit var btnOldSend: Button
    private lateinit var etNewPhone: EditText
    private lateinit var etNewCode: EditText
    private lateinit var btnNewSend: Button
    private lateinit var btnSubmit: Button
    private lateinit var progress: ProgressBar
    private var currentPhone: String = ""
    private var oldTimer: CountDownTimer? = null
    private var newTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentPhone = intent.getStringExtra(EXTRA_PHONE) ?: ""
        setContentView(buildView())
        tvCurrentPhone.text = if (currentPhone.isNotBlank()) "当前绑定：${mask(currentPhone)}" else "当前未绑定手机号"
    }

    override fun onDestroy() {
        oldTimer?.cancel(); newTimer?.cancel()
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
            text = "换绑手机号"; textSize = 24f; gravity = Gravity.CENTER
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
        fun section(label: String) = TextView(ctx).apply {
            text = label; textSize = 15f
            setTextColor(ContextCompat.getColor(ctx, R.color.brand_dark))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 }
        }
        fun actionButton(label: String, top: Int, click: () -> Unit) = Button(ctx).apply {
            text = label; textSize = 15f
            background = ContextCompat.getDrawable(ctx, R.drawable.bg_button)
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
            setOnClickListener { click() }
        }

        form.addView(section("① 验证原手机号"))
        etOldPhone = edit("原手机号", 12, InputType.TYPE_CLASS_PHONE)
        etOldCode = edit("原手机号验证码（6 位）", 12, InputType.TYPE_CLASS_NUMBER)
        btnOldSend = actionButton("获取原手机号验证码", 12) { sendCode(etOldPhone, etOldCode, "merchant_unbind", btnOldSend, true) }
        form.addView(etOldPhone); form.addView(etOldCode); form.addView(btnOldSend)

        form.addView(section("② 验证新手机号"))
        etNewPhone = edit("新手机号", 28, InputType.TYPE_CLASS_PHONE)
        etNewCode = edit("新手机号验证码（6 位）", 12, InputType.TYPE_CLASS_NUMBER)
        btnNewSend = actionButton("获取新手机号验证码", 12) { sendCode(etNewPhone, etNewCode, "merchant_bind", btnNewSend, false) }
        form.addView(etNewPhone); form.addView(etNewCode); form.addView(btnNewSend)

        btnSubmit = actionButton("确认换绑", 32) { doChange() }
        form.addView(btnSubmit)
        progress = ProgressBar(ctx).apply {
            isIndeterminate = true; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(80, 80).apply { topMargin = 16; gravity = Gravity.CENTER_HORIZONTAL }
        }
        form.addView(progress)
        form.addView(TextView(ctx).apply {
            text = "新手机号必须未被其他账号绑定；未提交直接返回不会改变绑定信息。"
            textSize = 12f; gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.text_gray))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
        })
        return ScrollView(ctx).apply { addView(form) }
    }

    private fun validPhone(phone: String) = phone.matches(Regex("^1[3-9]\\d{9}$"))

    private fun sendCode(etPhone: EditText, etCode: EditText, scene: String, btn: Button, isOld: Boolean) {
        val phone = etPhone.text.toString().trim()
        if (!validPhone(phone)) { toast("请输入 11 位手机号"); return }
        if (isOld && phone != currentPhone) { toast("原手机号与当前绑定手机号不一致"); return }
        if (!isOld && phone == currentPhone) { toast("新手机号不能与当前手机号相同"); return }
        btn.isEnabled = false
        lifecycleScope.launch {
            try {
                val result = unwrap { NetworkClient.api.sendSmsCode(SendSmsCodeReq(phone, scene)) }
                toast("验证码已发送至 ${result.phone}，${result.expiresIn} 秒内有效")
                result.devCode?.let { etCode.setText(it) }
                startCount(btn, isOld)
            } catch (e: Exception) {
                toast(e.message ?: "验证码发送失败"); btn.isEnabled = true
            }
        }
    }

    private fun startCount(btn: Button, isOld: Boolean) {
        val timer = object : CountDownTimer(60_000, 1000) {
            override fun onTick(m: Long) { btn.text = "${m / 1000} 秒后重发" }
            override fun onFinish() { btn.text = "重新获取验证码"; btn.isEnabled = true }
        }
        if (isOld) { oldTimer?.cancel(); oldTimer = timer } else { newTimer?.cancel(); newTimer = timer }
        timer.start()
    }

    private fun doChange() {
        val oldPhone = etOldPhone.text.toString().trim()
        val oldCode = etOldCode.text.toString().trim()
        val newPhone = etNewPhone.text.toString().trim()
        val newCode = etNewCode.text.toString().trim()
        if (!validPhone(oldPhone) || oldPhone != currentPhone) { toast("请输入正确的原手机号"); return }
        if (!oldCode.matches(Regex("^\\d{6}$"))) { toast("请输入原手机号验证码"); return }
        if (!validPhone(newPhone)) { toast("请输入 11 位新手机号"); return }
        if (!newCode.matches(Regex("^\\d{6}$"))) { toast("请输入新手机号验证码"); return }
        btnSubmit.isEnabled = false; progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val merchant: MerchantVo = unwrap {
                    NetworkClient.api.changePhone(ChangePhoneReq(oldPhone, oldCode, newPhone, newCode))
                }
                TokenStore.saveMerchant(this@PhoneChangeActivity, merchant.username, merchant.nickname, merchant.phone)
                toast("手机号换绑成功")
                finish()
            } catch (e: Exception) {
                toast(e.message ?: "换绑失败"); btnSubmit.isEnabled = true; progress.visibility = View.GONE
            }
        }
    }

    private fun mask(phone: String) =
        if (phone.length == 11) "${phone.substring(0, 3)}****${phone.substring(7)}" else phone

    companion object {
        const val EXTRA_PHONE = "phone"
    }
}
