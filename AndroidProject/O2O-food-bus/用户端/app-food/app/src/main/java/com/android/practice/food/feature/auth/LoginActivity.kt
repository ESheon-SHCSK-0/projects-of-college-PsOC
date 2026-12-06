package com.android.practice.food.feature.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.android.practice.food.R
import com.android.practice.food.core.network.NetworkClient
import com.android.practice.food.core.util.toast
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.data.repo.AuthRepository
import com.android.practice.food.feature.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : BaseActivity() {

    private lateinit var etUser: EditText
    private lateinit var etPwd: EditText
    private lateinit var progress: ProgressBar
    private lateinit var btnLogin: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildView())
        if (AuthRepository.isLoggedIn()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }

    private fun buildView(): View {
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            setPadding(48, 180, 48, 48)
        }
        val title = TextView(this).apply {
            text = getString(R.string.label_login_welcome)
            textSize = 24f
            setTextColor(resources.getColor(R.color.black_90, null))
            gravity = android.view.Gravity.CENTER
        }
        val logo = TextView(this).apply {
            text = "🍜"
            textSize = 64f
            gravity = android.view.Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }
        etUser = EditText(this).apply {
            hint = getString(R.string.hint_username)
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            setTextColor(resources.getColor(R.color.black_90, null))
            setHintTextColor(resources.getColor(R.color.black_30, null))
            background = resources.getDrawable(R.drawable.bg_input_edit_text, null)
            setPadding(24, 24, 24, 24)
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 48 }
        }
        etPwd = EditText(this).apply {
            hint = getString(R.string.hint_password)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(resources.getColor(R.color.black_90, null))
            setHintTextColor(resources.getColor(R.color.black_30, null))
            background = resources.getDrawable(R.drawable.bg_input_edit_text, null)
            setPadding(24, 24, 24, 24)
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 }
        }
        btnLogin = Button(this).apply {
            text = getString(R.string.label_login_btn)
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setTextColor(resources.getColor(R.color.white, null))
            textSize = 18f
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 40 }
            setOnClickListener { doLogin() }
        }
        progress = ProgressBar(this).apply {
            isIndeterminate = true
            visibility = View.GONE
            layoutParams = android.widget.LinearLayout.LayoutParams(80, 80).apply { topMargin = 24 }
        }
        val tvRegister = TextView(this).apply {
            text = getString(R.string.label_go_register)
            setTextColor(resources.getColor(R.color.link_text, null))
            textSize = 16f
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 28 }
            setOnClickListener { startActivity(Intent(this@LoginActivity, RegisterActivity::class.java)) }
        }
        val tvSmsLogin = TextView(this).apply {
            text = "手机号验证码登录"
            setTextColor(resources.getColor(R.color.link_text, null))
            textSize = 16f
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16 }
            setOnClickListener {
                startActivity(Intent(this@LoginActivity, SmsAuthActivity::class.java).apply {
                    putExtra(SmsAuthActivity.EXTRA_MODE, SmsAuthActivity.MODE_LOGIN)
                })
            }
        }
        val tvHint = TextView(this).apply {
            text = "演示账号：可在注册页创建新账号"
            setTextColor(resources.getColor(R.color.black_50, null))
            textSize = 13f
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16 }
        }
        root.addView(logo)
        root.addView(title)
        root.addView(etUser)
        root.addView(etPwd)
        root.addView(btnLogin)
        root.addView(progress)
        root.addView(tvRegister)
        root.addView(tvSmsLogin)
        root.addView(tvHint)
        return root
    }

    private fun doLogin() {
        val u = etUser.text.toString().trim()
        val p = etPwd.text.toString()
        if (u.isEmpty()) { toast(getString(R.string.toast_lack_of_username)); return }
        if (p.isEmpty()) { toast(getString(R.string.toast_lack_of_password)); return }
        progress.visibility = View.VISIBLE
        btnLogin.isEnabled = false
        lifecycleScope.launch {
            try {
                val pair = AuthRepository.login(u, p)
                NetworkClient.tokens().save(pair.accessToken, pair.refreshToken)
                toast("登录成功")
                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                finish()
            } catch (e: Exception) {
                toast(e.message ?: getString(R.string.toast_error_register))
                progress.visibility = View.GONE
                btnLogin.isEnabled = true
            }
        }
    }
}
