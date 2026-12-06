package com.android.practice.food.feature.auth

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
import androidx.lifecycle.lifecycleScope
import com.android.practice.food.R
import com.android.practice.food.core.network.NetworkClient
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.repo.AuthRepository
import com.android.practice.food.feature.main.MainActivity
import kotlinx.coroutines.launch

/** 手机号验证码入口：登录与注册共用页面，通过 mode 区分场景。 */
class SmsAuthActivity : BaseActivity() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_LOGIN = "login"
        const val MODE_REGISTER = "register"
    }

    private lateinit var mode: String
    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var etPhone: EditText
    private lateinit var etCode: EditText
    private lateinit var btnSend: Button
    private lateinit var btnSubmit: Button
    private lateinit var progress: ProgressBar
    private var countDown: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_LOGIN
        setContentView(buildView())
    }

    override fun onDestroy() {
        countDown?.cancel()
        super.onDestroy()
    }

    private fun buildView(): View {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
            setPadding(48, 96, 48, 48)
        }

        val back = TextView(this).apply {
            text = "‹ 返回"
            textSize = 18f
            setTextColor(resources.getColor(R.color.black_80, null))
            setPadding(0, 0, 0, 32)
            setOnClickListener { finish() }
        }

        val title = TextView(this).apply {
            text = if (mode == MODE_REGISTER) "手机号验证码注册" else "手机号验证码登录"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(resources.getColor(R.color.black_90, null))
        }

        fun edit(hint: String, top: Int, inputType: Int = InputType.TYPE_CLASS_TEXT): EditText =
            EditText(this).apply {
                this.hint = hint
                this.inputType = inputType
                setTextColor(resources.getColor(R.color.black_90, null))
                setHintTextColor(resources.getColor(R.color.black_30, null))
                background = resources.getDrawable(R.drawable.bg_input_edit_text, null)
                setPadding(24, 24, 24, 24)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
            }

        if (mode == MODE_REGISTER) {
            etUsername = edit("用户名（至少 3 位）", 40)
            etPassword = edit(
                "密码（至少 6 位）", 20,
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            )
        } else {
            etUsername = EditText(this)
            etPassword = EditText(this)
        }

        etPhone = edit("手机号", 28, InputType.TYPE_CLASS_PHONE)
        etCode = edit("6 位验证码", 20, InputType.TYPE_CLASS_NUMBER)

        btnSend = Button(this).apply {
            text = "获取验证码"
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setTextColor(resources.getColor(R.color.white, null))
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
            setOnClickListener { doSendCode() }
        }

        btnSubmit = Button(this).apply {
            text = if (mode == MODE_REGISTER) "注册并登录" else "登录"
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setTextColor(resources.getColor(R.color.white, null))
            textSize = 18f
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 28 }
            setOnClickListener { doSubmit() }
        }

        progress = ProgressBar(this).apply {
            isIndeterminate = true
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(80, 80).apply {
                topMargin = 20
                gravity = Gravity.CENTER_HORIZONTAL
            }
        }

        val hint = TextView(this).apply {
            text = "验证码 5 分钟内有效；未配置短信密钥时会自动填入开发验证码。"
            textSize = 13f
            setTextColor(resources.getColor(R.color.black_50, null))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
        }

        form.addView(back)
        form.addView(title)
        if (mode == MODE_REGISTER) {
            form.addView(etUsername)
            form.addView(etPassword)
        }
        form.addView(etPhone)
        form.addView(etCode)
        form.addView(btnSend)
        form.addView(btnSubmit)
        form.addView(progress)
        form.addView(hint)

        return ScrollView(this).apply { addView(form) }
    }

    private fun readPhone(): String? {
        val phone = etPhone.text.toString().trim()
        if (!phone.matches(Regex("^1[3-9]\\d{9}$"))) {
            toast("请输入 11 位手机号")
            return null
        }
        return phone
    }

    private fun scene(): String =
        if (mode == MODE_REGISTER) "user_register" else "user_login"

    private fun doSendCode() {
        val phone = readPhone() ?: return
        btnSend.isEnabled = false
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val result = AuthRepository.sendSmsCode(phone, scene())
                toast("验证码已发送至 ${result.phone}，${result.expiresIn} 秒内有效")
                result.devCode?.let { devCode ->
                    etCode.setText(devCode)
                    toast("开发模式验证码：$devCode 已自动填入")
                }
                startCountdown()
            } catch (e: Exception) {
                toast(e.message ?: "验证码发送失败")
                btnSend.isEnabled = true
            } finally {
                progress.visibility = View.GONE
            }
        }
    }

    private fun startCountdown() {
        countDown?.cancel()
        countDown = object : CountDownTimer(60_000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                btnSend.text = "${millisUntilFinished / 1000} 秒后重发"
            }

            override fun onFinish() {
                btnSend.text = "重新获取验证码"
                btnSend.isEnabled = true
            }
        }.start()
    }

    private fun doSubmit() {
        val phone = readPhone() ?: return
        val code = etCode.text.toString().trim()
        if (!code.matches(Regex("^\\d{6}$"))) { toast("请输入 6 位验证码"); return }
        if (mode == MODE_REGISTER) {
            if (etUsername.text.toString().trim().length < 3) { toast("用户名至少 3 位"); return }
            if (etPassword.text.toString().length < 6) { toast("密码至少 6 位"); return }
        }

        btnSubmit.isEnabled = false
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val pair = if (mode == MODE_REGISTER) {
                    AuthRepository.registerBySms(
                        phone,
                        code,
                        etUsername.text.toString().trim(),
                        etPassword.text.toString()
                    )
                } else {
                    AuthRepository.loginBySms(phone, code)
                }
                NetworkClient.tokens().save(pair.accessToken, pair.refreshToken)
                toast(if (mode == MODE_REGISTER) "注册并登录成功" else "登录成功")
                startActivity(Intent(this@SmsAuthActivity, MainActivity::class.java))
                finish()
            } catch (e: Exception) {
                toast(e.message ?: "操作失败")
                btnSubmit.isEnabled = true
                progress.visibility = View.GONE
            }
        }
    }
}
