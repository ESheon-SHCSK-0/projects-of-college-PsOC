package com.android.practice.food.feature.auth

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
import com.android.practice.food.data.model.UserVo
import com.android.practice.food.data.repo.AuthRepository
import kotlinx.coroutines.launch

/**
 * 换绑手机号：先验证旧手机号（解绑），再验证新手机号（绑定）。
 * 只有点「确认换绑」且两个验证码都通过后才更新；未提交直接退出则绑定信息不变。
 */
class PhoneChangeActivity : BaseActivity() {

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
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
            setPadding(48, 96, 48, 48)
        }
        form.addView(TextView(this).apply {
            text = "‹ 返回"; textSize = 18f
            setTextColor(resources.getColor(R.color.black_80, null))
            setPadding(0, 0, 0, 32)
            setOnClickListener { finish() }
        })
        form.addView(TextView(this).apply {
            text = "换绑手机号"; textSize = 24f; gravity = Gravity.CENTER
            setTextColor(resources.getColor(R.color.black_90, null))
        })
        tvCurrentPhone = TextView(this).apply {
            textSize = 14f; gravity = Gravity.CENTER
            setTextColor(resources.getColor(R.color.black_50, null))
            setPadding(0, 16, 0, 8)
        }
        form.addView(tvCurrentPhone)

        fun edit(hint: String, top: Int, type: Int = InputType.TYPE_CLASS_TEXT) = EditText(this).apply {
            this.hint = hint; inputType = type
            setTextColor(resources.getColor(R.color.black_90, null))
            setHintTextColor(resources.getColor(R.color.black_30, null))
            background = resources.getDrawable(R.drawable.bg_input_edit_text, null)
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
        }

        form.addView(TextView(this).apply {
            text = "① 验证原手机号"; textSize = 15f
            setTextColor(resources.getColor(R.color.primary_red, null))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 }
        })
        etOldPhone = edit("原手机号", 12, InputType.TYPE_CLASS_PHONE)
        etOldCode = edit("原手机号验证码（6 位）", 12, InputType.TYPE_CLASS_NUMBER)
        btnOldSend = Button(this).apply {
            text = "获取原手机号验证码"; textSize = 14f
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setTextColor(resources.getColor(R.color.white, null))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 }
            setOnClickListener { sendCode(etOldPhone, etOldCode, "user_unbind", btnOldSend, true) }
        }
        form.addView(etOldPhone); form.addView(etOldCode); form.addView(btnOldSend)

        form.addView(TextView(this).apply {
            text = "② 验证新手机号"; textSize = 15f
            setTextColor(resources.getColor(R.color.primary_red, null))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 28 }
        })
        etNewPhone = edit("新手机号", 12, InputType.TYPE_CLASS_PHONE)
        etNewCode = edit("新手机号验证码（6 位）", 12, InputType.TYPE_CLASS_NUMBER)
        btnNewSend = Button(this).apply {
            text = "获取新手机号验证码"; textSize = 14f
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setTextColor(resources.getColor(R.color.white, null))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 }
            setOnClickListener { sendCode(etNewPhone, etNewCode, "user_bind", btnNewSend, false) }
        }
        form.addView(etNewPhone); form.addView(etNewCode); form.addView(btnNewSend)

        btnSubmit = Button(this).apply {
            text = "确认换绑"; textSize = 18f
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setTextColor(resources.getColor(R.color.white, null))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 32 }
            setOnClickListener { doChange() }
        }
        form.addView(btnSubmit)
        progress = ProgressBar(this).apply {
            isIndeterminate = true; visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(80, 80).apply { topMargin = 16; gravity = Gravity.CENTER_HORIZONTAL }
        }
        form.addView(progress)
        form.addView(TextView(this).apply {
            text = "新手机号必须未被其他账号绑定；未提交直接返回不会改变绑定信息。"
            textSize = 12f; gravity = Gravity.CENTER
            setTextColor(resources.getColor(R.color.black_50, null))
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 }
        })
        return ScrollView(this).apply { addView(form) }
    }

    private fun validPhone(phone: String): Boolean = phone.matches(Regex("^1[3-9]\\d{9}$"))

    private fun sendCode(etPhone: EditText, etCode: EditText, scene: String, btn: Button, isOld: Boolean) {
        val phone = etPhone.text.toString().trim()
        if (!validPhone(phone)) { toast("请输入 11 位手机号"); return }
        if (isOld && phone != currentPhone) { toast("原手机号与当前绑定手机号不一致"); return }
        if (!isOld && phone == currentPhone) { toast("新手机号不能与当前手机号相同"); return }
        btn.isEnabled = false
        lifecycleScope.launch {
            try {
                val result = AuthRepository.sendSmsCode(phone, scene)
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
                val user: UserVo = AuthRepository.changePhone(oldPhone, oldCode, newPhone, newCode)
                toast("手机号换绑成功")
                intent.putExtra(EXTRA_PHONE, user.phone)
                setResult(RESULT_OK, intent)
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
