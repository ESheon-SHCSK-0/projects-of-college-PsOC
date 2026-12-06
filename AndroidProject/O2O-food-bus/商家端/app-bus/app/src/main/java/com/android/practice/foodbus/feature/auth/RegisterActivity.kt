package com.android.practice.foodbus.feature.auth

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

/**
 * 注册入口：注册方式已统一为手机号验证码注册，
 * 本 Activity 仅作跳转，实际注册在 SmsAuthActivity 中完成。
 */
class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(Intent(this, SmsAuthActivity::class.java).apply {
            putExtra(SmsAuthActivity.EXTRA_MODE, SmsAuthActivity.MODE_REGISTER)
        })
        finish()
    }
}
