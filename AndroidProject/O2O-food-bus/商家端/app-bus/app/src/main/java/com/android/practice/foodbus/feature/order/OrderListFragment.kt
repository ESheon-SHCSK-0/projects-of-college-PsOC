package com.android.practice.foodbus.feature.order

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.MerchantOrderVo
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.toast
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 订单 Tab：查看当前商家账号管理的所有店铺下的订单及进程。 */
class OrderListFragment : Fragment() {

    private val orders = mutableListOf<MerchantOrderVo>()
    private lateinit var adapter: OrderAdapter
    private lateinit var emptyView: TextView
    private val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.page_background))
        }

        val title = TextView(ctx).apply {
            text = "店铺订单"
            textSize = 20f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_900))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(40, 0, 40, 0)
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card))
            layoutParams = LinearLayout.LayoutParams(-1, 120)
        }
        root.addView(title)

        emptyView = TextView(ctx).apply {
            text = "暂无订单"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(ContextCompat.getColor(ctx, R.color.text_gray))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, -1)
        }

        adapter = OrderAdapter(orders, fmt)
        val rv = RecyclerView(ctx).apply {
            layoutManager = LinearLayoutManager(ctx)
            this.adapter = this@OrderListFragment.adapter
            clipToPadding = false
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(rv)
        root.addView(emptyView)

        return root
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    fun refresh() {
        if (!isAdded) return
        lifecycleScope.launch {
            try {
                val list = unwrap { NetworkClient.api.merchantOrders() }
                orders.clear()
                orders.addAll(list)
                adapter.notifyDataSetChanged()
                emptyView.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                toast(e.message ?: "加载订单失败")
            }
        }
    }

    class OrderAdapter(
        private val items: List<MerchantOrderVo>,
        private val fmt: SimpleDateFormat
    ) : RecyclerView.Adapter<OrderAdapter.VH>() {

        class VH(
            v: View,
            val head: TextView,
            val meta: TextView,
            val goods: TextView
        ) : RecyclerView.ViewHolder(v)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val card = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(ContextCompat.getColor(ctx, R.color.white))
                setPadding(28, 24, 28, 24)
                setBackgroundResource(R.drawable.bg_card)
                layoutParams = RecyclerView.LayoutParams(-1, -2).apply { setMargins(0, 0, 0, 20) }
            }
            val head = TextView(ctx).apply { textSize = 16f; setTextColor(ContextCompat.getColor(ctx, R.color.black_50)); isSingleLine = true }
            val meta = TextView(ctx).apply { textSize = 14f; setTextColor(ContextCompat.getColor(ctx, R.color.text_gray)); setPadding(0, 10, 0, 0) }
            val goods = TextView(ctx).apply { textSize = 13f; setTextColor(ContextCompat.getColor(ctx, R.color.text_gray)); setPadding(0, 8, 0, 0) }
            card.addView(head); card.addView(meta); card.addView(goods)
            return VH(card, head, meta, goods)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val o = items[position]
            holder.head.text = "${o.storeName}  ·  ${o.statusText}  ·  ¥${String.format("%.2f", o.totalAmount)}"
            holder.meta.text = buildString {
                append("订单号：${o.orderNo}\n")
                append("数量：${o.totalQuantity} 件")
                if (o.discountAmount > 0) append("  优惠：-¥${String.format("%.2f", o.discountAmount)}")
                append("\n时间：${fmt.format(Date(o.createdAt))}")
                o.paidAt?.let { append("  支付：${fmt.format(Date(it))}") }
            }
            holder.goods.text = if (o.items.isEmpty()) {
                "（无商品明细）"
            } else {
                o.items.joinToString("\n") { "· ${it.name} ×${it.quantity}  ¥${String.format("%.2f", it.subtotal)}" }
            }
        }

        override fun getItemCount() = items.size
    }
}
