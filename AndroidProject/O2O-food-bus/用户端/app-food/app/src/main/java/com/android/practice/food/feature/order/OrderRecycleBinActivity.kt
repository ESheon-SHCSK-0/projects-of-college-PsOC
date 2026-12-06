package com.android.practice.food.feature.order

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.formatTime
import com.android.practice.food.core.util.money
import com.android.practice.food.core.util.orderStatusText
import com.android.practice.food.core.util.showConfirm
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.model.OrderVo
import com.android.practice.food.data.repo.OrderRepository
import kotlinx.coroutines.launch

class OrderRecycleBinActivity : BaseActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var emptyView: TextView
    private lateinit var adapter: RecycleAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildView())
        load()
    }

    private fun buildView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
        }
        root.addView(TextView(this).apply {
            text = "‹ 返回"; textSize = 16f
            setTextColor(resources.getColor(R.color.black_80, null))
            setPadding(24, 20, 0, 8)
            setOnClickListener { finish() }
        })
        root.addView(TextView(this).apply {
            text = "订单回收站（保留 15 天）"; textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(resources.getColor(R.color.black_90, null))
            setPadding(0, 0, 0, 16)
        })
        progress = ProgressBar(this).apply { isIndeterminate = true }
        root.addView(progress, LinearLayout.LayoutParams(-1, -2))

        recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@OrderRecycleBinActivity)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        adapter = RecycleAdapter(
            onRestore = { restore(it) },
            onPermanentDelete = { confirmPermanentDelete(it) }
        )
        recyclerView.adapter = adapter
        root.addView(recyclerView)

        emptyView = TextView(this).apply {
            text = "回收站为空"; textSize = 14f
            setTextColor(resources.getColor(R.color.black_50, null))
            gravity = Gravity.CENTER
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(emptyView)
        return root
    }

    private fun load() {
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val orders = OrderRepository.recycleBin()
                adapter.submit(orders)
                emptyView.visibility = if (orders.isEmpty()) View.VISIBLE else View.GONE
                progress.visibility = View.GONE
            } catch (e: Exception) {
                progress.visibility = View.GONE
                emptyView.visibility = View.VISIBLE
                emptyView.text = e.message ?: "加载回收站失败"
            }
        }
    }

    private fun restore(order: OrderVo) {
        lifecycleScope.launch {
            try {
                OrderRepository.restore(order.id)
                toast("订单已恢复到订单列表")
                load()
            } catch (e: Exception) {
                toast(e.message ?: "恢复订单失败")
            }
        }
    }

    private fun confirmPermanentDelete(order: OrderVo) {
        showConfirm(this, "彻底删除订单", "彻底删除后无法恢复，确定继续吗？") {
            lifecycleScope.launch {
                try {
                    OrderRepository.permanentDelete(order.id)
                    toast("订单已彻底删除")
                    load()
                } catch (e: Exception) {
                    toast(e.message ?: "彻底删除失败")
                }
            }
        }
    }

    class RecycleAdapter(
        private val onRestore: (OrderVo) -> Unit,
        private val onPermanentDelete: (OrderVo) -> Unit
    ) : RecyclerView.Adapter<RecycleAdapter.VH>() {

        private val items = mutableListOf<OrderVo>()
        fun submit(list: List<OrderVo>) { items.clear(); items.addAll(list); notifyDataSetChanged() }

        override fun onCreateViewHolder(parent: ViewGroup, pos: Int): VH {
            val card = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 28, 32, 28)
                layoutParams = RecyclerView.LayoutParams(-1, -2).apply { bottomMargin = 16 }
                background = parent.context.resources.getDrawable(R.drawable.bg_rv_list_item, null)
            }
            return VH(card)
        }

        override fun onBindViewHolder(holder: VH, pos: Int) = holder.bind(items[pos])
        override fun getItemCount() = items.size

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            private val card = v as LinearLayout
            private val info = TextView(v.context).apply {
                textSize = 15f
                setTextColor(v.context.resources.getColor(R.color.black_90, null))
                setPadding(0, 0, 0, 12)
            }
            private val buttonRow = LinearLayout(v.context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
            }
            private val restore = TextView(v.context).apply {
                text = "恢复订单"; textSize = 14f
                setTextColor(v.context.resources.getColor(R.color.primary_red, null))
                setPadding(24, 12, 24, 12)
            }
            private val permanent = TextView(v.context).apply {
                text = "彻底删除"; textSize = 14f
                setTextColor(v.context.resources.getColor(R.color.black_50, null))
                setPadding(24, 12, 0, 12)
            }

            init {
                buttonRow.addView(restore)
                buttonRow.addView(permanent)
                card.addView(info)
                card.addView(buttonRow)
            }

            fun bind(o: OrderVo) {
                info.text = "${o.storeName ?: "门店"} · ${orderStatusText(o.status)}\n" +
                    "订单号：${o.orderNo}\n" +
                    "金额 ￥${money(o.payAmount ?: o.totalAmount)} · 删除于 ${formatTime(o.deletedAt ?: 0)}\n" +
                    "剩余 ${o.recycleRemainingDays} 天后彻底删除"
                restore.setOnClickListener { onRestore(o) }
                permanent.setOnClickListener { onPermanentDelete(o) }
            }
        }
    }
}
