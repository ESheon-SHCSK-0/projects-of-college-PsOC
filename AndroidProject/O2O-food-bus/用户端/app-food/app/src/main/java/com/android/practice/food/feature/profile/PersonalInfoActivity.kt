package com.android.practice.food.feature.profile

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.model.ProfileUpdateReq
import com.android.practice.food.data.model.UserVo
import com.android.practice.food.data.repo.UserRepository
import com.android.practice.food.feature.auth.PhoneChangeActivity
import kotlinx.coroutines.launch

/** 个人信息：展示用户名与绑定手机号，两项各自带修改入口。 */
class PersonalInfoActivity : BaseActivity() {

    private lateinit var tvUsername: TextView
    private lateinit var tvPhone: TextView
    private var profile: UserVo? = null

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildView())
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun buildView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
            setPadding(0, 0, 0, dp(32))
        }

        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(12))
            addView(TextView(this@PersonalInfoActivity).apply {
                text = "‹ 返回"
                textSize = 17f
                setTextColor(resources.getColor(R.color.brand_dark, null))
                setOnClickListener { finish() }
            })
            addView(TextView(this@PersonalInfoActivity).apply {
                text = getString(R.string.label_personal_info)
                textSize = 19f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setTextColor(resources.getColor(R.color.ink_900, null))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            })
            addView(View(this@PersonalInfoActivity).apply {
                layoutParams = LinearLayout.LayoutParams(dp(48), dp(24))
            })
        })

        root.addView(TextView(this).apply {
            text = "账号信息"
            textSize = 13f
            setTextColor(resources.getColor(R.color.ink_500, null))
            setPadding(dp(24), dp(16), dp(24), dp(4))
        })

        tvUsername = TextView(this)
        root.addView(infoRow(getString(R.string.label_username), tvUsername) { showEditUsername() })

        tvPhone = TextView(this)
        root.addView(infoRow(getString(R.string.label_bound_phone), tvPhone) { editPhone() })

        root.addView(TextView(this).apply {
            text = "手机号用于登录及账号安全验证，换绑需原手机号与新手机号短信验证。"
            textSize = 12f
            setTextColor(resources.getColor(R.color.ink_500, null))
            setPadding(dp(24), dp(16), dp(24), dp(8))
        })

        return ScrollView(this).apply { addView(root) }
    }

    private fun infoRow(label: String, valueView: TextView, onEdit: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(20), dp(16), dp(20))
            background = resources.getDrawable(R.drawable.bg_rv_list_item, null)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                leftMargin = dp(16)
                rightMargin = dp(16)
                topMargin = dp(8)
            }
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 15f
            setTextColor(resources.getColor(R.color.ink_500, null))
            layoutParams = LinearLayout.LayoutParams(dp(96), -2)
        })
        valueView.apply {
            text = "-"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(resources.getColor(R.color.ink_900, null))
            maxLines = 1
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        row.addView(valueView)
        row.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_edit)
            setColorFilter(resources.getColor(R.color.brand_dark, null))
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
            contentDescription = "修改$label"
            setOnClickListener { onEdit() }
        })
        row.setOnClickListener { onEdit() }
        return row
    }

    private fun load() {
        lifecycleScope.launch {
            try {
                profile = UserRepository.profile()
                tvUsername.text = profile?.nickname?.takeIf { it.isNotBlank() }
                    ?: profile?.username?.takeIf { it.isNotBlank() }
                    ?: "-"
                tvPhone.text = profile?.phone?.takeIf { it.isNotBlank() } ?: "未绑定"
            } catch (e: Exception) {
                toast(e.message ?: "加载失败")
            }
        }
    }

    private fun showEditUsername() {
        val input = EditText(this).apply {
            hint = getString(R.string.hint_input_username)
            setText(profile?.nickname ?: profile?.username ?: "")
            setSelection(text?.length ?: 0)
            setPadding(dp(20), dp(16), dp(20), dp(16))
            background = resources.getDrawable(R.drawable.bg_input_edit_text, null)
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.title_edit_username))
            .setView(input)
            .setNegativeButton(getString(R.string.label_cancel), null)
            .setPositiveButton(getString(R.string.label_confirm)) { _, _ ->
                val name = input.text.toString().trim()
                if (name.isBlank()) {
                    toast("用户名不能为空")
                    return@setPositiveButton
                }
                lifecycleScope.launch {
                    try {
                        profile = UserRepository.update(ProfileUpdateReq(nickname = name))
                        tvUsername.text = name
                        toast("修改成功")
                    } catch (e: Exception) {
                        toast(e.message ?: "修改失败")
                    }
                }
            }
            .show()
    }

    private fun editPhone() {
        val phone = profile?.phone
        if (phone.isNullOrBlank()) {
            toast("当前账号未绑定手机号，无法换绑")
            return
        }
        // 沿用原有换绑流程：旧号解绑码 + 新号绑定码，后端校验通过后原子更新
        startActivity(Intent(this, PhoneChangeActivity::class.java).apply {
            putExtra(PhoneChangeActivity.EXTRA_PHONE, phone)
        })
    }
}
