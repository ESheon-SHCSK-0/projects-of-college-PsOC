package com.android.practice.food.feature.main

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.feature.order.OrderListFragment
import com.android.practice.food.feature.profile.ProfileFragment
import com.android.practice.food.feature.store.StoreListFragment

class MainActivity : BaseActivity() {

    private lateinit var tabs: List<LinearLayout>
    private lateinit var labels: List<TextView>
    private lateinit var icons: List<ImageView>
    private val storeListFragment = StoreListFragment()
    private val orderListFragment = OrderListFragment()
    private val profileFragment = ProfileFragment()
    private var currentIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildView())
        switchTab(0)
    }

    fun switchToOrders() = switchTab(1)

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
            layoutParams = LinearLayout.LayoutParams(-1, resources.getDimensionPixelSize(R.dimen.tab_bar_height))
        }

        val iconViews = mutableListOf<ImageView>()
        fun addTab(iconRes: Int, label: String): Triple<LinearLayout, TextView, ImageView> {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = android.view.Gravity.CENTER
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
                gravity = android.view.Gravity.CENTER
                setPadding(0, 3, 0, 0)
            }
            item.addView(iv)
            item.addView(tv)
            tabBar.addView(item)
            iconViews.add(iv)
            return Triple(item, tv, iv)
        }

        val t1 = addTab(R.drawable.ic_tab_food, getString(R.string.tab_label_food))
        val t2 = addTab(R.drawable.ic_tab_order, getString(R.string.tab_label_order))
        val t3 = addTab(R.drawable.ic_tab_personal, getString(R.string.tab_label_personal))
        tabs = listOf(t1.first, t2.first, t3.first)
        labels = listOf(t1.second, t2.second, t3.second)
        icons = iconViews
        tabs[0].setOnClickListener { switchTab(0) }
        tabs[1].setOnClickListener { switchTab(1) }
        tabs[2].setOnClickListener { switchTab(2) }

        root.addView(container)
        root.addView(tabBar)
        return root
    }

    private var containerId: Int = 0

    private fun switchTab(index: Int) {
        if (currentIndex == index) {
            if (index == 1) orderListFragment.refresh()
            return
        }
        currentIndex = index
        val target = when (index) {
            0 -> storeListFragment
            1 -> orderListFragment
            else -> profileFragment
        }
        supportFragmentManager.beginTransaction().replace(containerId, target).commitAllowingStateLoss()
        labels.forEachIndexed { i, tv ->
            val active = i == index
            tv.setTextColor(resources.getColor(if (active) R.color.brand_dark else R.color.ink_500, null))
            tv.setTypeface(null, if (active) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            icons[i].isSelected = active
        }
    }

    override fun onResume() {
        super.onResume()
        if (currentIndex == 1) orderListFragment.refresh()
        if (currentIndex == 2) profileFragment.refresh()
    }
}
