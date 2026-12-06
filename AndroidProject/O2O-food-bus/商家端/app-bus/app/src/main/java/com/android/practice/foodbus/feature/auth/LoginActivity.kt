package com.android.practice.foodbus.feature.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.LoginReq
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.TokenStore
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.toast
import com.android.practice.foodbus.feature.main.MainActivity
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        if (TokenStore.get(this) != null) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }

        findViewById<android.widget.Button>(R.id.btnLogin).setOnClickListener { doLogin() }
        findViewById<android.widget.TextView>(R.id.tvSmsLogin).setOnClickListener {
            startActivity(Intent(this, SmsAuthActivity::class.java).apply {
                putExtra(SmsAuthActivity.EXTRA_MODE, SmsAuthActivity.MODE_LOGIN)
            })
        }
        findViewById<android.widget.TextView>(R.id.tvToRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun doLogin() {
        val username = findViewById<android.widget.EditText>(R.id.etUsername).text.toString().trim()
        val password = findViewById<android.widget.EditText>(R.id.etPassword).text.toString().trim()
        if (username.isEmpty() || password.isEmpty()) { toast("请输入用户名和密码"); return }
        lifecycleScope.launch {
            try {
                val result = unwrap { NetworkClient.api.login(LoginReq(username, password)) }
                TokenStore.save(this@LoginActivity, result.accessToken)
                TokenStore.saveMerchant(
                    this@LoginActivity,
                    result.merchant.username,
                    result.merchant.nickname,
                    result.merchant.phone
                )
                toast("登录成功，欢迎 ${result.merchant.nickname ?: result.merchant.username}")
                startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                finish()
            } catch (e: Exception) {
                toast(e.message ?: "登录失败")
            }
        }
    }
}
