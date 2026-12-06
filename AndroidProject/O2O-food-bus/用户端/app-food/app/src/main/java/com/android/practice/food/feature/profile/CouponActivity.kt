package com.android.practice.food.feature.profile

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.food.R
import com.android.practice.food.core.network.ApiException
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.formatTime
import com.android.practice.food.core.util.money
import com.android.practice.food.core.util.showConfirm
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.model.CouponStatusVo
import com.android.practice.food.data.model.CouponVo
import com.android.practice.food.data.repo.CouponRepository
import kotlinx.coroutines.launch

class CouponActivity : BaseActivity() {

    private lateinit var tvRemaining: TextView
    private lateinit var btnDraw: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var progress: ProgressBar
    private lateinit var adapter: CouponAdapter
    private var status: CouponStatusVo = CouponStatusVo()
    private var coupons: List<CouponVo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildView())
        loadAll()
    }

    override fun onResume() {
        super.onResume()
        if (::btnDraw.isInitialized) {
            lifecycleScope.launch { loadStatus() }
        }
    }

    private fun buildView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
        }
        // 标题栏
        root.addView(TextView(this).apply {
            text = "优惠券"; textSize = 20f; setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            setPadding(0, 28, 0, 28)
            setTextColor(resources.getColor(R.color.black_90, null))
        })
        root.addView(TextView(this).apply {
            text = "‹ 返回"; textSize = 16f
            setTextColor(resources.getColor(R.color.black_80, null))
            setPadding(24, 0, 0, 12)
            setOnClickListener { finish() }
        })
        progress = ProgressBar(this).apply { isIndeterminate = true }
        root.addView(progress, LinearLayout.LayoutParams(-1, -2))

        // 选项一：随机抽取
        val drawCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 28, 32, 28)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 }
            background = resources.getDrawable(R.drawable.bg_rv_list_item, null)
        }
        drawCard.addView(TextView(this).apply {
            text = "随机抽取优惠券"; textSize = 18f; setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(resources.getColor(R.color.black_90, null))
        })
        tvRemaining = TextView(this).apply {
            text = "今日剩余：-- 次（每天限 5 次）"; textSize = 14f
            setTextColor(resources.getColor(R.color.black_50, null))
            setPadding(0, 8, 0, 20)
        }
        drawCard.addView(tvRemaining)
        btnDraw = TextView(this).apply {
            text = "立即抽取"; textSize = 16f
            setTextColor(resources.getColor(android.R.color.white, null))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 24, 0, 24)
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            setOnClickListener { onDrawClick() }
        }
        drawCard.addView(btnDraw)
        root.addView(drawCard)

        // 选项二：我的优惠券
        root.addView(TextView(this).apply {
            text = "我的优惠券"; textSize = 18f; setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(resources.getColor(R.color.black_90, null))
            setPadding(24, 28, 24, 12)
        })
        recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@CouponActivity)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        adapter = CouponAdapter()
        recyclerView.adapter = adapter
        root.addView(recyclerView)
        emptyView = TextView(this).apply {
            text = "暂无优惠券，点击上方抽取吧"; textSize = 14f
            setTextColor(resources.getColor(R.color.black_50, null))
            gravity = android.view.Gravity.CENTER
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(emptyView)
        return root
    }

    private fun loadAll() {
        lifecycleScope.launch {
            loadStatus()
            loadCoupons()
            progress.visibility = View.GONE
        }
    }

    private suspend fun loadStatus() {
        try {
            status = CouponRepository.status()
            tvRemaining.text = "今日剩余：${status.remainingToday} 次（每天限 ${status.dailyLimit} 次）"
            // 次数用完后仍允许点击，用于弹出“今日次数已用完”提示
            btnDraw.isEnabled = true
            btnDraw.alpha = if (status.remainingToday > 0) 1f else 0.6f
        } catch (e: Exception) {
            toast(e.message ?: "加载抽取状态失败")
        }
    }

    private suspend fun loadCoupons() {
        try {
            coupons = CouponRepository.list()
            adapter.submit(coupons)
            emptyView.visibility = if (coupons.isEmpty()) View.VISIBLE else View.GONE
            recyclerView.visibility = if (coupons.isEmpty()) View.GONE else View.VISIBLE
        } catch (e: Exception) {
            toast(e.message ?: "加载优惠券失败")
        }
    }

    private fun onDrawClick() {
        if (status.remainingToday <= 0) {
            showDailyLimitDialog()
            return
        }
        lifecycleScope.launch {
            try {
                val result = CouponRepository.draw()
                loadStatus()
                loadCoupons()
                showConfirm(
                    this@CouponActivity,
                    "恭喜抽中优惠券",
                    "${result.coupon.title}\n有效期至 ${formatTime(result.coupon.expireAt)}\n今日还可抽取 ${result.remainingToday} 次"
                ) {}
            } catch (e: ApiException) {
                // 兜底：本地状态未刷新但服务端已判定次数用完时，同样弹出提示
                if (e.code == 40000 && e.message?.contains("今日抽取次数已用完") == true) {
                    status = status.copy(remainingToday = 0)
                    btnDraw.alpha = 0.6f
                    showDailyLimitDialog()
                } else {
                    toast(e.message ?: "抽取失败")
                }
            } catch (e: Exception) {
                toast(e.message ?: "抽取失败")
            }
        }
    }

    /** 今日抽取次数用完时的黑色半透明弹窗。 */
    private fun showDailyLimitDialog() {
        val density = resources.displayMetrics.density
        val pad = (20 * density).toInt()
        var dialog: AlertDialog? = null

        val messageView = TextView(this).apply {
            text = "今日次数已用完，明天再来吧~"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, (8 * density).toInt())
        }
        val confirmView = TextView(this).apply {
            text = "我知道了"
            textSize = 16f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, (8 * density).toInt(), 0, pad)
            setOnClickListener { dialog?.dismiss() }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            minimumWidth = (280 * density).toInt()
            background = GradientDrawable().apply {
                setColor(Color.argb(210, 0, 0, 0))
                cornerRadius = 16 * density
            }
            addView(messageView)
            addView(confirmView)
        }

        dialog = AlertDialog.Builder(this)
            .setView(content)
            .create()
            .apply {
                setCanceledOnTouchOutside(true)
                window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            }
        dialog?.show()
    }

    inner class CouponAdapter : RecyclerView.Adapter<CouponAdapter.VH>() {
        private val items = mutableListOf<CouponVo>()
        fun submit(list: List<CouponVo>) { items.clear(); items.addAll(list); notifyDataSetChanged() }
        override fun onCreateViewHolder(parent: ViewGroup, pos: Int): VH {
            val v = TextView(parent.context).apply {
                setPadding(24, 32, 24, 32)
                layoutParams = RecyclerView.LayoutParams(-1, -2)
                background = resources.getDrawable(R.drawable.bg_rv_list_item, null)
            }
            return VH(v)
        }
        override fun onBindViewHolder(holder: VH, pos: Int) = holder.bind(items[pos])
        override fun getItemCount() = items.size

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            private val tv = v as TextView
            fun bind(c: CouponVo) {
                val flag = if (c.used) "（已使用）" else if (c.expireAt < System.currentTimeMillis()) "（已过期）" else ""
                tv.text = "${c.title}$flag\n优惠 ￥${money(c.amount)} · 有效期至 ${formatTime(c.expireAt)}"
                tv.alpha = if (c.used || c.expireAt < System.currentTimeMillis()) 0.5f else 1f
            }
        }
    }
}
