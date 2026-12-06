package com.android.practice.foodbus.feature.profile

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.TokenStore
import com.android.practice.foodbus.core.util.confirm
import com.android.practice.foodbus.core.util.toast
import com.android.practice.foodbus.feature.auth.DeleteAccountActivity
import com.android.practice.foodbus.feature.auth.LoginActivity
import com.android.practice.foodbus.feature.auth.PhoneChangeActivity

/** 主页 Tab：个人信息展示与编辑入口，以及退出登录 / 切换账号 / 注销账号。 */
class ProfileFragment : Fragment() {

    private lateinit var tvName: TextView
    private lateinit var tvUsername: TextView
    private lateinit var tvPhone: TextView

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.page_background))
        }

        val title = TextView(ctx).apply {
            text = "主页"
            textSize = 20f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_900))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(40, 0, 40, 0)
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card))
            layoutParams = LinearLayout.LayoutParams(-1, 120)
        }
        root.addView(title)

        // 个人信息区
        val avatar = ImageView(ctx).apply {
            setImageResource(R.drawable.img_default_avatar)
            layoutParams = LinearLayout.LayoutParams(160, 160).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                topMargin = 40
            }
        }
        root.addView(avatar)

        tvName = TextView(ctx).apply {
            textSize = 19f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_900))
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 0)
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        root.addView(tvName)

        tvUsername = TextView(ctx).apply {
            textSize = 14f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_gray))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 0)
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        root.addView(tvUsername)

        tvPhone = TextView(ctx).apply {
            textSize = 14f
            setTextColor(ContextCompat.getColor(ctx, R.color.text_gray))
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 40)
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        root.addView(tvPhone)

        // 个人信息编辑入口（其他功能待开发）
        menu(root, "编辑昵称（待开发）") {
            toast("个人信息编辑功能待开发")
        }

        // 绑定手机号：查看 + 换绑入口
        menu(root, "绑定手机号") {
            val phone = TokenStore.getPhone(requireContext())
            if (phone.isNullOrBlank()) {
                toast("当前账号未绑定手机号，无法换绑")
            } else {
                startActivity(Intent(requireContext(), PhoneChangeActivity::class.java).apply {
                    putExtra(PhoneChangeActivity.EXTRA_PHONE, phone)
                })
            }
        }

        // 退出登录
        menu(root, "退出登录") {
            requireActivity().confirm("退出登录", "确定退出当前账号吗？") {
                logoutAndBackToLogin()
            }
        }

        // 分隔横线
        val divider = View(ctx).apply {
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.divider))
            layoutParams = LinearLayout.LayoutParams(-1, 2).apply {
                leftMargin = 40; rightMargin = 40; topMargin = 12; bottomMargin = 12
            }
        }
        root.addView(divider)

        // 切换账号
        menu(root, "切换账号") {
            requireActivity().confirm("切换账号", "退出当前账号并切换到其它账号登录？") {
                logoutAndBackToLogin()
            }
        }

        // 注销账号
        menu(root, "注销账号", danger = true) {
            val phone = TokenStore.getPhone(requireContext())
            if (phone.isNullOrBlank()) {
                toast("当前账号未绑定手机号，无法注销")
            } else {
                requireActivity().confirm(
                    "注销账号",
                    "此操作将永久删除该账号及其名下所有店铺、商品和数据，且不可恢复。下一步需短信验证，确定继续吗？"
                ) {
                    startActivity(Intent(requireContext(), DeleteAccountActivity::class.java).apply {
                        putExtra(DeleteAccountActivity.EXTRA_PHONE, phone)
                    })
                }
            }
        }

        return root
    }

    private fun menu(root: LinearLayout, label: String, danger: Boolean = false, action: () -> Unit) {
        val ctx = requireContext()
        val item = TextView(ctx).apply {
            text = label
            textSize = 16f
            setTextColor(
                ContextCompat.getColor(
                    ctx,
                    if (danger) R.color.error else R.color.ink_700
                )
            )
            gravity = Gravity.CENTER_VERTICAL
            setPadding(40, 24, 40, 24)
            setBackgroundResource(R.drawable.bg_rv_list_item)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                leftMargin = 32
                rightMargin = 32
                topMargin = 8
            }
            setOnClickListener { action() }
        }
        root.addView(item)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    fun refresh() {
        val ctx = requireContext()
        tvName.text = TokenStore.getNickname(ctx)?.takeIf { it.isNotBlank() }
            ?: TokenStore.getUsername(ctx)?.let { "商家：$it" } ?: "商家"
        tvUsername.text = "用户名：${TokenStore.getUsername(ctx) ?: "-"}"
        tvPhone.text = TokenStore.getPhone(ctx)?.takeIf { it.isNotBlank() }
            ?.let { "手机号：$it" } ?: ""
    }

    private fun logoutAndBackToLogin() {
        TokenStore.clear(requireContext())
        startActivity(Intent(requireContext(), LoginActivity::class.java))
        requireActivity().finish()
    }

}
