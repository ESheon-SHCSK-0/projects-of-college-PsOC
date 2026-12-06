package com.android.practice.food.feature.profile

import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.lifecycleScope
import coil.load
import com.android.practice.food.BuildConfig
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseFragment
import com.android.practice.food.core.util.showConfirm
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.model.UserVo
import com.android.practice.food.data.repo.AuthRepository
import com.android.practice.food.data.repo.UserRepository
import com.android.practice.food.feature.auth.DeleteAccountActivity
import com.android.practice.food.feature.auth.LoginActivity
import kotlinx.coroutines.launch

/** 主页：背景图 + 居中头像 + 右上角菜单，下滑时背景与头像以不同速率跟随移动。 */
class ProfileFragment : BaseFragment() {

    private lateinit var bgImageView: ImageView
    private lateinit var avatarView: ImageView
    private lateinit var avatarBlock: LinearLayout
    private lateinit var tvUsername: TextView
    private lateinit var tvTitle: TextView
    private lateinit var menuButton: ImageView
    private lateinit var changeBgButton: TextView

    private var headerHeight = 0
    private var topBarHeight = 0
    private var profile: UserVo? = null

    private val pickBackground = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        try {
            ProfileBackgroundStore.save(requireContext(), uri)
            applyBackground()
            toast("背景图已更新")
        } catch (e: Exception) {
            toast(e.message ?: "背景图设置失败")
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val ctx = requireContext()
        fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

        val root = FrameLayout(ctx).apply {
            setBackgroundColor(resources.getColor(R.color.page_background, null))
        }
        val scroll = NestedScrollView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        val content = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll)

        // ===== 顶部背景区 =====
        headerHeight = dp(260)
        val header = FrameLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(-1, headerHeight)
        }
        bgImageView = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.bg_profile_header)
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        header.addView(bgImageView)
        // 顶部压暗，保证白色标题/菜单在浅色背景图上仍可辨识
        header.addView(View(ctx).apply {
            background = resources.getDrawable(R.drawable.bg_profile_header_scrim, null)
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        })

        avatarBlock = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply {
                bottomMargin = dp(68)
            }
        }
        avatarView = ImageView(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(88), dp(88))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(R.drawable.img_default_avatar)
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            clipToOutline = true
            setOnClickListener {
                startActivity(Intent(ctx, PersonalInfoActivity::class.java))
            }
        }
        tvUsername = TextView(ctx).apply {
            text = "用户"
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setShadowLayer(5f, 0f, 1f, Color.parseColor("#66000000"))
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(12) }
        }
        avatarBlock.addView(avatarView)
        avatarBlock.addView(tvUsername)
        header.addView(avatarBlock)

        changeBgButton = TextView(ctx).apply {
            text = getString(R.string.label_change_background)
            textSize = 13f
            setTextColor(resources.getColor(R.color.brand_dark, null))
            background = resources.getDrawable(R.drawable.bg_change_background_pill, null)
            setPadding(dp(14), dp(7), dp(14), dp(7))
            layoutParams = FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply {
                rightMargin = dp(20)
                bottomMargin = dp(20)
            }
            setOnClickListener { pickBackground.launch("image/*") }
        }
        header.addView(changeBgButton)
        content.addView(header)

        // ===== 其余主页功能待开发：留出可滚动区域以呈现视差效果 =====
        content.addView(LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(24), dp(24), dp(24), dp(24))
            background = resources.getDrawable(R.drawable.bg_rv_list_item, null)
            layoutParams = LinearLayout.LayoutParams(-1, dp(680)).apply {
                topMargin = dp(16)
                leftMargin = dp(16)
                rightMargin = dp(16)
                bottomMargin = dp(24)
            }
            addView(TextView(ctx).apply {
                text = getString(R.string.message_home_coming_soon)
                textSize = 15f
                gravity = Gravity.CENTER
                setTextColor(resources.getColor(R.color.ink_500, null))
            })
        })

        // ===== 主页底部：切换账号 / 退出登录 =====
        val accountCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = resources.getDrawable(R.drawable.bg_rv_list_item, null)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                leftMargin = dp(16)
                rightMargin = dp(16)
                bottomMargin = dp(24)
            }
        }
        fun accountAction(label: String, colorRes: Int, action: () -> Unit) {
            accountCard.addView(TextView(ctx).apply {
                text = label
                textSize = 16f
                gravity = Gravity.CENTER
                setTextColor(resources.getColor(colorRes, null))
                setPadding(dp(20), dp(18), dp(20), dp(18))
                setOnClickListener { action() }
            })
        }
        accountAction(getString(R.string.label_switch_account), R.color.ink_900) {
            showConfirm(requireContext(), "切换账号", "确定要切换账号吗？当前账号将退出登录。") {
                goLogin()
            }
        }
        accountCard.addView(View(ctx).apply {
            setBackgroundColor(resources.getColor(R.color.divider, null))
            layoutParams = LinearLayout.LayoutParams(-1, 1)
        })
        accountAction(getString(R.string.label_logout), R.color.error) {
            showConfirm(
                requireContext(),
                getString(R.string.title_logout_confirm),
                getString(R.string.message_logout_confirm)
            ) { goLogin() }
        }
        content.addView(accountCard)

        // ===== 悬浮标题栏 + 右上角透明三杠菜单 =====
        topBarHeight = dp(56)
        val topBar = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(4), dp(12), dp(4))
            layoutParams = FrameLayout.LayoutParams(-1, topBarHeight, Gravity.TOP)
        }
        tvTitle = TextView(ctx).apply {
            text = getString(R.string.title_personal)
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            setShadowLayer(5f, 0f, 1f, Color.parseColor("#66000000"))
        }
        topBar.addView(tvTitle)
        topBar.addView(View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        })
        menuButton = ImageView(ctx).apply {
            setImageResource(R.drawable.ic_menu_bars)
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            contentDescription = getString(R.string.content_description_menu)
            setOnClickListener { showMainMenu(this) }
        }
        topBar.addView(menuButton)
        root.addView(topBar)

        // 背景 0.45 倍速、头像 0.3 倍速跟随滚动，形成层次分明的异步移动；
        // 头部滚出屏幕时头像与更换按钮同步淡出，避免悬浮到内容区遮挡标题。
        scroll.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            val y = scrollY.coerceAtMost(headerHeight).toFloat()
            bgImageView.translationY = y * 0.45f
            avatarBlock.translationY = y * 0.3f
            val fade = (scrollY.toFloat() / (headerHeight * 0.8f)).coerceIn(0f, 1f)
            avatarBlock.alpha = 1f - fade
            changeBgButton.alpha = 1f - fade
            val onHeader = scrollY < headerHeight - topBarHeight
            val color = resources.getColor(if (onHeader) R.color.white else R.color.ink_900, null)
            tvTitle.setTextColor(color)
            menuButton.setColorFilter(color)
        }

        applyBackground()
        refresh()
        return root
    }

    private fun applyBackground() {
        val file = ProfileBackgroundStore.file(requireContext())
        if (file.exists()) {
            bgImageView.load(file) {
                crossfade(true)
                error(R.drawable.bg_profile_header)
            }
        } else {
            bgImageView.setImageResource(R.drawable.bg_profile_header)
        }
    }

    fun refresh() {
        if (!::tvUsername.isInitialized) return
        lifecycleScope.launch {
            try {
                profile = UserRepository.profile()
                tvUsername.text = profile?.nickname?.takeIf { it.isNotBlank() }
                    ?: profile?.username?.takeIf { it.isNotBlank() }
                    ?: "用户"
                val avatar = profile?.avatar?.let { url ->
                    if (url.startsWith("/uploads/")) BuildConfig.API_BASE_URL.trimEnd('/') + url else url
                }
                if (avatar.isNullOrBlank()) {
                    avatarView.setImageResource(R.drawable.img_default_avatar)
                } else {
                    avatarView.load(avatar) {
                        crossfade(true)
                        placeholder(R.drawable.img_default_avatar)
                        error(R.drawable.img_default_avatar)
                    }
                }
            } catch (e: Exception) {
                tvUsername.text = profile?.username ?: "用户"
            }
        }
    }

    private fun showMainMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor, Gravity.END)
        popup.menu.apply {
            add(0, MENU_INFO, 0, getString(R.string.label_personal_info))
            add(0, MENU_ADDRESS, 1, getString(R.string.label_address_manage))
            add(0, MENU_MORE, 2, getString(R.string.label_more))
        }
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                MENU_INFO -> startActivity(Intent(requireContext(), PersonalInfoActivity::class.java))
                MENU_ADDRESS -> startActivity(Intent(requireContext(), AddressActivity::class.java))
                MENU_MORE -> showMoreMenu(anchor)
            }
            true
        }
        popup.show()
    }

    private fun showMoreMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor, Gravity.END)
        popup.menu.apply {
            add(0, MORE_BACKGROUND, 0, getString(R.string.label_change_background))
            add(0, MORE_COUPON, 1, getString(R.string.label_coupon_manage))
            add(0, MORE_ABOUT, 2, getString(R.string.label_about))
            add(0, MORE_DELETE, 3, getString(R.string.label_delete_account))
        }
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                MORE_BACKGROUND -> pickBackground.launch("image/*")
                MORE_COUPON -> startActivity(Intent(requireContext(), CouponActivity::class.java))
                MORE_ABOUT -> toast("点餐 APP Food · 课程演示项目")
                MORE_DELETE -> {
                    val phone = profile?.phone
                    if (phone.isNullOrBlank()) {
                        toast("当前账号未绑定手机号，无法注销")
                    } else {
                        showConfirm(
                            requireContext(),
                            "注销账号",
                            "此操作将永久删除账号及所有数据，不可恢复。下一步需短信验证，确定继续吗？"
                        ) {
                            startActivity(Intent(requireContext(), DeleteAccountActivity::class.java).apply {
                                putExtra(DeleteAccountActivity.EXTRA_PHONE, phone)
                            })
                        }
                    }
                }
            }
            true
        }
        popup.show()
    }

    private fun goLogin() {
        lifecycleScope.launch {
            AuthRepository.logout()
            startActivity(Intent(requireContext(), LoginActivity::class.java))
            activity?.finish()
        }
    }

    companion object {
        private const val MENU_INFO = 1
        private const val MENU_ADDRESS = 2
        private const val MENU_MORE = 3

        private const val MORE_BACKGROUND = 11
        private const val MORE_COUPON = 12
        private const val MORE_ABOUT = 13
        private const val MORE_DELETE = 16
    }
}
