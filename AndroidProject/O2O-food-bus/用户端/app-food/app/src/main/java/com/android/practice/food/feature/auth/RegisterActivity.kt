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
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.repo.AuthRepository
import kotlinx.coroutines.launch

class RegisterActivity : BaseActivity() {

    private lateinit var etUser: EditText
    private lateinit var etPwd: EditText
    private lateinit var etConfirm: EditText
    private lateinit var progress: ProgressBar
    private lateinit var btnRegister: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 注册方式已统一为手机号验证码注册，直接进入短信注册页。
        startActivity(Intent(this, SmsAuthActivity::class.java).apply {
            putExtra(SmsAuthActivity.EXTRA_MODE, SmsAuthActivity.MODE_REGISTER)
        })
        finish()
    }

    private fun buildView(): View {
        val root = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
            setPadding(48, 160, 48, 48)
        }
        val back = TextView(this).apply {
            text = "‹ 返回"
            textSize = 18f
            setTextColor(resources.getColor(R.color.black_80, null))
            setPadding(0, 0, 0, 40)
            setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = getString(R.string.label_register_welcome)
            textSize = 26f
            setTextColor(resources.getColor(R.color.black_90, null))
        }
        fun edit(hint: String, password: Boolean, top: Int): EditText = EditText(this).apply {
            this.hint = hint
            inputType = if (password)
                android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            else android.text.InputType.TYPE_CLASS_TEXT
            setTextColor(resources.getColor(R.color.black_90, null))
            setHintTextColor(resources.getColor(R.color.black_30, null))
            background = resources.getDrawable(R.drawable.bg_input_edit_text, null)
            setPadding(24, 24, 24, 24)
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
        }
        etUser = edit(getString(R.string.hint_username), false, 48)
        etPwd = edit(getString(R.string.hint_password) + "（至少6位）", true, 24)
        etConfirm = edit(getString(R.string.label_password_confirm), true, 24)
        btnRegister = Button(this).apply {
            text = getString(R.string.label_register_btn)
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setTextColor(resources.getColor(R.color.white, null))
            textSize = 18f
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 40 }
            setOnClickListener { doRegister() }
        }
        progress = ProgressBar(this).apply {
            isIndeterminate = true
            visibility = View.GONE
            layoutParams = android.widget.LinearLayout.LayoutParams(80, 80).apply { topMargin = 24 }
        }
        val tvSmsRegister = TextView(this).apply {
            text = "手机号验证码注册"
            setTextColor(resources.getColor(R.color.link_text, null))
            textSize = 16f
            gravity = android.view.Gravity.CENTER
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 16 }
            setOnClickListener {
                startActivity(Intent(this@RegisterActivity, SmsAuthActivity::class.java).apply {
                    putExtra(SmsAuthActivity.EXTRA_MODE, SmsAuthActivity.MODE_REGISTER)
                })
            }
        }
        val tvLogin = TextView(this).apply {
            text = getString(R.string.label_go_login)
            setTextColor(resources.getColor(R.color.link_text, null))
            textSize = 16f
            layoutParams = android.widget.LinearLayout.LayoutParams(-1, -2).apply { topMargin = 28 }
            setOnClickListener { finish() }
        }
        root.addView(back)
        root.addView(title)
        root.addView(etUser)
        root.addView(etPwd)
        root.addView(etConfirm)
        root.addView(btnRegister)
        root.addView(progress)
        root.addView(tvSmsRegister)
        root.addView(tvLogin)
        return root
    }

    private fun doRegister() {
        val u = etUser.text.toString().trim()
        val p = etPwd.text.toString()
        val confirm = etConfirm.text.toString()
        if (u.length < 3) { toast("用户名至少3位"); return }
        if (p.length < 6) { toast(getString(R.string.password_rule)); return }
        if (p != confirm) { toast(getString(R.string.toast_password_different)); return }
        progress.visibility = View.VISIBLE
        btnRegister.isEnabled = false
        lifecycleScope.launch {
            try {
                AuthRepository.register(u, p)
                toast("注册成功，请登录")
                setResult(RESULT_OK, intent.apply { putExtra("username", u) })
                finish()
            } catch (e: Exception) {
                toast(e.message ?: getString(R.string.toast_error_register))
                progress.visibility = View.GONE
                btnRegister.isEnabled = true
            }
        }
    }
}
