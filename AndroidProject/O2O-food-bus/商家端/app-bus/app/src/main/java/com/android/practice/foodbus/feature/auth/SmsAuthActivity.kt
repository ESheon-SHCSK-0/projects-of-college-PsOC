package com.android.practice.foodbus.feature.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.LoginBySmsReq
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.RegisterBySmsReq
import com.android.practice.foodbus.core.network.SendSmsCodeReq
import com.android.practice.foodbus.core.network.TokenStore
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.toast
import com.android.practice.foodbus.feature.main.MainActivity
import kotlinx.coroutines.launch

/** 商家端手机号验证码入口：登录与注册共用页面，通过 mode 区分场景。 */
class SmsAuthActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODE = "mode"
        const val MODE_LOGIN = "login"
        const val MODE_REGISTER = "register"
    }

    private lateinit var mode: String
    private lateinit var etUsername: EditText
    private lateinit var etPassword: EditText
    private lateinit var etNickname: EditText
    private lateinit var etPhone: EditText
    private lateinit var etCode: EditText
    private lateinit var btnSend: Button
    private lateinit var btnSubmit: Button
    private lateinit var progress: ProgressBar
    private var countDown: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_LOGIN
        setContentView(R.layout.activity_sms_auth)
        title = if (mode == MODE_REGISTER) "手机号验证码注册" else "手机号验证码登录"

        etUsername = findViewById(R.id.etUsername)
        etPassword = findViewById(R.id.etPassword)
        etNickname = findViewById(R.id.etNickname)
        etPhone = findViewById(R.id.etPhone)
        etCode = findViewById(R.id.etCode)
        btnSend = findViewById(R.id.btnSendCode)
        btnSubmit = findViewById(R.id.btnSubmit)
        progress = findViewById(R.id.progress)

        findViewById<TextView>(R.id.tvTitle).text =
            if (mode == MODE_REGISTER) "手机号验证码注册" else "手机号验证码登录"
        findViewById<TextView>(R.id.tvBack).setOnClickListener { finish() }

        if (mode == MODE_LOGIN) {
            etUsername.visibility = View.GONE
            etPassword.visibility = View.GONE
            etNickname.visibility = View.GONE
        } else {
            btnSubmit.text = "注册并登录"
        }

        btnSend.setOnClickListener { doSendCode() }
        btnSubmit.setOnClickListener { doSubmit() }
    }

    override fun onDestroy() {
        countDown?.cancel()
        super.onDestroy()
    }

    private fun scene(): String =
        if (mode == MODE_REGISTER) "merchant_register" else "merchant_login"

    private fun readPhone(): String? {
        val phone = etPhone.text.toString().trim()
        if (!phone.matches(Regex("^1[3-9]\\d{9}$"))) {
            toast("请输入 11 位手机号")
            return null
        }
        return phone
    }

    private fun doSendCode() {
        val phone = readPhone() ?: return
        btnSend.isEnabled = false
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val result = unwrap { NetworkClient.api.sendSmsCode(SendSmsCodeReq(phone, scene())) }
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
                val result = if (mode == MODE_REGISTER) {
                    unwrap {
                        NetworkClient.api.registerBySms(
                            RegisterBySmsReq(
                                phone = phone,
                                code = code,
                                username = etUsername.text.toString().trim(),
                                password = etPassword.text.toString(),
                                nickname = etNickname.text.toString().trim().ifEmpty { null }
                            )
                        )
                    }
                } else {
                    unwrap { NetworkClient.api.loginBySms(LoginBySmsReq(phone, code)) }
                }
                TokenStore.save(this@SmsAuthActivity, result.accessToken)
                TokenStore.saveMerchant(
                    this@SmsAuthActivity,
                    result.merchant.username,
                    result.merchant.nickname,
                    result.merchant.phone
                )
                toast(if (mode == MODE_REGISTER) "注册成功" else "登录成功")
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
