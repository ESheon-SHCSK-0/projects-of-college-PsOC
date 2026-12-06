package com.android.practice.foodbus.feature.main

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.android.practice.foodbus.R
import com.android.practice.foodbus.feature.order.OrderListFragment
import com.android.practice.foodbus.feature.profile.ProfileFragment
import com.android.practice.foodbus.feature.store.StoreListFragment

/**
 * 商家端主容器：底部导航三个 Tab —— 店铺 / 订单 / 主页。
 * 与 app-food 保持一致：单色矢量图标 + 薄荷选中态，不使用彩色 emoji。
 */
class MainActivity : AppCompatActivity() {

    private val storeFragment = StoreListFragment()
    private val orderFragment = OrderListFragment()
    private val profileFragment = ProfileFragment()

    private var currentIndex = -1
    private var containerId: Int = 0
    private lateinit var labels: List<TextView>
    private lateinit var icons: List<ImageView>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildView())
        switchTab(0)
    }

    private fun buildView(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val container = FrameLayout(this).apply {
            id = View.generateViewId()
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        containerId = container.id

        val tabBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(resources.getColor(R.color.white, null))
            elevation = 12f
            layoutParams = LinearLayout.LayoutParams(
                -1, resources.getDimensionPixelSize(R.dimen.tab_bar_height)
            )
        }

        val iconViews = mutableListOf<ImageView>()
        fun addTab(iconRes: Int, label: String): Pair<LinearLayout, TextView> {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
                setPadding(0, 7, 0, 7)
            }
            val iv = ImageView(this).apply {
                setImageResource(iconRes)
                layoutParams = LinearLayout.LayoutParams(
                    resources.getDimensionPixelSize(R.dimen.space_xl),
                    resources.getDimensionPixelSize(R.dimen.space_xl)
                )
            }
            val tv = TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(0, 3, 0, 0)
            }
            item.addView(iv)
            item.addView(tv)
            tabBar.addView(item)
            iconViews.add(iv)
            return item to tv
        }

        val t1 = addTab(R.drawable.ic_tab_store, "店铺")
        val t2 = addTab(R.drawable.ic_tab_order, "订单")
        val t3 = addTab(R.drawable.ic_tab_personal, "主页")
        val tabs = listOf(t1.first, t2.first, t3.first)
        labels = listOf(t1.second, t2.second, t3.second)
        icons = iconViews
        tabs[0].setOnClickListener { switchTab(0) }
        tabs[1].setOnClickListener { switchTab(1) }
        tabs[2].setOnClickListener { switchTab(2) }

        root.addView(container)
        root.addView(tabBar)
        return root
    }

    private fun switchTab(index: Int) {
        if (currentIndex == index) {
            when (index) {
                0 -> storeFragment.refresh()
                1 -> orderFragment.refresh()
                2 -> profileFragment.refresh()
            }
            return
        }
        currentIndex = index
        val target = when (index) {
            0 -> storeFragment
            1 -> orderFragment
            else -> profileFragment
        }
        supportFragmentManager.beginTransaction()
            .replace(containerId, target)
            .commitAllowingStateLoss()
        labels.forEachIndexed { i, tv ->
            val active = i == index
            tv.setTextColor(
                resources.getColor(if (active) R.color.brand_dark else R.color.ink_500, null)
            )
            tv.setTypeface(null, if (active) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            icons[i].isSelected = active
        }
    }

    override fun onResume() {
        super.onResume()
        when (currentIndex) {
            0 -> storeFragment.refresh()
            1 -> orderFragment.refresh()
            2 -> profileFragment.refresh()
        }
    }
}
