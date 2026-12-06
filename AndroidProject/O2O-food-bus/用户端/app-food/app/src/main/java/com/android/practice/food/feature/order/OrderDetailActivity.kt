package com.android.practice.food.feature.order

import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.*
import com.android.practice.food.data.model.OrderItemVo
import com.android.practice.food.data.model.OrderVo
import com.android.practice.food.data.repo.OrderRepository
import kotlinx.coroutines.launch

class OrderDetailActivity : BaseActivity() {

    private lateinit var tvOrderNo: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvStoreName: TextView
    private lateinit var tvCreated: TextView
    private lateinit var tvTotalQty: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var tvCoupon: TextView
    private lateinit var tvCouponDetail: TextView
    private lateinit var btnPay: TextView
    private lateinit var btnCancel: TextView
    private lateinit var btnDelete: TextView
    private lateinit var recyclerView: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var adapter: ItemAdapter

    private var orderId: Long = 0
    private var order: OrderVo? = null
    private var countdown: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        orderId = intent.getLongExtra("orderId", 0)
        setContentView(buildView())
        load()
    }

    override fun onDestroy() {
        countdown?.cancel()
        super.onDestroy()
    }

    private fun buildView(): View {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
            setPadding(24, 16, 24, 32)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 16)
        }
        val back = TextView(this).apply {
            text = "‹ 返回"; textSize = 18f
            setTextColor(resources.getColor(R.color.black_80, null))
            setPadding(0, 0, 12, 0)
            setOnClickListener { finish() }
        }
        val title = TextView(this).apply {
            text = getString(R.string.title_order_detail); textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            setTextColor(resources.getColor(R.color.black_90, null))
        }
        btnCancel = TextView(this).apply {
            text = "取消订单"; textSize = 13f
            setTextColor(resources.getColor(R.color.primary_red, null))
            setPadding(12, 8, 12, 8)
            visibility = View.GONE
            setOnClickListener { doCancel() }
        }
        btnDelete = TextView(this).apply {
            text = "删除订单"; textSize = 13f
            setTextColor(resources.getColor(R.color.primary_red, null))
            setPadding(8, 8, 0, 8)
            setOnClickListener { onDeleteClick() }
        }
        header.addView(back)
        header.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(btnCancel)
        header.addView(btnDelete)

        tvStatus = TextView(this).apply {
            textSize = 18f; setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, 12)
        }
        tvOrderNo = TextView(this).apply {
            textSize = 13f; setTextColor(resources.getColor(R.color.black_60, null))
        }
        tvCreated = TextView(this).apply {
            textSize = 12f; setTextColor(resources.getColor(R.color.black_40, null))
            setPadding(0, 4, 0, 16)
        }
        tvCountdown = TextView(this).apply {
            textSize = 13f; setTextColor(resources.getColor(R.color.primary_red, null))
            visibility = View.GONE
            setPadding(0, 0, 0, 8)
        }

        val divider1 = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 1).apply { topMargin = 8; bottomMargin = 8 }
            setBackgroundColor(resources.getColor(R.color.black_10, null))
        }
        tvStoreName = TextView(this).apply {
            textSize = 16f; setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(resources.getColor(R.color.black_90, null))
            setPadding(0, 8, 0, 12)
        }
        recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@OrderDetailActivity)
            layoutParams = LinearLayout.LayoutParams(-1, -2)
        }
        adapter = ItemAdapter()
        recyclerView.adapter = adapter

        val divider2 = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 1).apply { topMargin = 12; bottomMargin = 12 }
            setBackgroundColor(resources.getColor(R.color.black_10, null))
        }
        tvTotalQty = TextView(this).apply {
            textSize = 14f; setTextColor(resources.getColor(R.color.black_60, null))
        }
        val totalRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 8)
        }
        val totalLabel = TextView(this).apply {
            text = "实付款"; textSize = 16f; setTextColor(resources.getColor(R.color.black_90, null))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        tvTotalAmount = TextView(this).apply {
            textSize = 22f; setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(resources.getColor(R.color.red_price, null))
        }
        totalRow.addView(totalLabel); totalRow.addView(tvTotalAmount)

        tvCoupon = TextView(this).apply {
            textSize = 14f
            setTextColor(resources.getColor(R.color.black_90, null))
            setPadding(0, 16, 0, 4)
        }
        tvCouponDetail = TextView(this).apply {
            textSize = 12f
            setTextColor(resources.getColor(R.color.black_50, null))
            setPadding(0, 0, 0, 8)
        }

        btnPay = TextView(this).apply {
            text = getString(R.string.label_pay_order)
            textSize = 18f; setTextColor(resources.getColor(R.color.white, null))
            gravity = android.view.Gravity.CENTER
            setPadding(0, 28, 0, 28)
            background = resources.getDrawable(R.drawable.bg_primary_button, null)
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = 24 }
            setOnClickListener { showPaymentDialog() }
        }
        progress = ProgressBar(this).apply {
            isIndeterminate = true
            layoutParams = LinearLayout.LayoutParams(-1, 8)
        }

        root.addView(header); root.addView(progress)
        root.addView(tvStatus); root.addView(tvOrderNo); root.addView(tvCreated)
        root.addView(tvCountdown); root.addView(divider1); root.addView(tvStoreName)
        root.addView(recyclerView); root.addView(divider2); root.addView(tvTotalQty)
        root.addView(totalRow); root.addView(tvCoupon); root.addView(tvCouponDetail)
        root.addView(btnPay)
        scroll.addView(root)
        return scroll
    }

    private fun load() {
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                order = OrderRepository.detail(orderId)
                render()
                progress.visibility = View.GONE
            } catch (e: Exception) {
                progress.visibility = View.GONE
                toast(e.message ?: "加载订单失败")
            }
        }
    }

    private fun render() {
        val o = order ?: return
        tvOrderNo.text = getString(R.string.order_sn_format, o.orderNo)
        tvCreated.text = "下单时间：${formatTime(o.createdAt)}"
        tvStatus.text = orderStatusText(o.status)
        tvStatus.setTextColor(resources.getColor(when (o.status) {
            "paid" -> R.color.primary_red
            "unfinished", "cancelled" -> R.color.black_50
            else -> R.color.product_label
        }, null))
        tvStoreName.text = o.storeName ?: "门店"
        adapter.submit(o.items)
        tvTotalQty.text = "共 ${o.totalQuantity} 件商品"
        tvTotalAmount.text = "￥${money(o.payAmount ?: o.totalAmount)}"

        if (o.couponTitle != null) {
            tvCoupon.text = "优惠券：${o.couponTitle}（优惠 ￥${money(o.discountAmount)}）"
            tvCouponDetail.text = "订单金额 ￥${money(o.totalAmount)} − 优惠券 ￥${money(o.discountAmount)} = 实付款 ￥${money(o.payAmount ?: o.totalAmount)}"
        } else {
            tvCoupon.text = "优惠券：未使用"
            tvCouponDetail.text = "本单未使用优惠券"
        }

        btnPay.visibility = if (o.status == "pending_payment") View.VISIBLE else View.GONE
        btnCancel.visibility = if (o.status == "pending_payment") View.VISIBLE else View.GONE
        btnDelete.alpha = if (orderDeletable(o.status)) 1f else 0.5f

        countdown?.cancel()
        if (o.status == "pending_payment" && o.expireAt != null) {
            val remain = maxOf(0, (o.expireAt!! - System.currentTimeMillis()) / 1000)
            tvCountdown.visibility = View.VISIBLE
            countdown = object : CountDownTimer(remain * 1000, 1000) {
                override fun onTick(ms: Long) {
                    tvCountdown.text = getString(R.string.pay_remain_time_format, formatCountdown(ms / 1000))
                }
                override fun onFinish() {
                    tvCountdown.text = "订单已超时"
                    load()
                }
            }.start()
        } else {
            tvCountdown.visibility = View.GONE
        }
    }

    private fun doCancel() {
        lifecycleScope.launch {
            try {
                OrderRepository.cancel(orderId)
                toast("该订单取消成功")
                load()
            } catch (e: Exception) {
                toast(e.message ?: "取消订单失败")
            }
        }
    }

    private fun onDeleteClick() {
        val o = order ?: return
        if (!orderDeletable(o.status)) {
            toast("待支付订单需先取消后才能删除")
            return
        }
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("删除订单")
            .setMessage("订单将保留在回收站 15 天，超时后彻底删除。你可以在回收站恢复或彻底删除该订单。")
            .setNegativeButton("取消", null)
            .setPositiveButton("确定") { _, _ -> doSoftDelete() }
            .show()
    }

    private fun doSoftDelete() {
        lifecycleScope.launch {
            try {
                OrderRepository.softDelete(orderId)
                toast("订单已移至回收站")
                finish()
            } catch (e: Exception) {
                toast(e.message ?: "删除订单失败")
            }
        }
    }

    private fun showPaymentDialog() {
        val methods = arrayOf(
            "wechat" to getString(R.string.pay_channel_wechat),
            "alipay" to getString(R.string.pay_channel_alipay),
            "unionpay" to getString(R.string.pay_channel_union_pay)
        )
        var selected = -1
        val view = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }
        val group = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        methods.forEachIndexed { index, (_, label) ->
            val rb = RadioButton(this).apply {
                text = label
                textSize = 16f
                setTextColor(resources.getColor(R.color.black_90, null))
                id = View.generateViewId()
                setPadding(16, 24, 16, 24)
                setOnCheckedChangeListener { _, checked -> if (checked) selected = index }
            }
            group.addView(rb)
        }
        view.addView(group)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.title_payment))
            .setView(view)
            .setNegativeButton(getString(R.string.label_cancel), null)
            .setPositiveButton(getString(R.string.label_confirm)) { _, _ ->
                if (selected < 0) {
                    toast(getString(R.string.error_empty_pay_channel))
                    return@setPositiveButton
                }
                doPay(methods[selected].first)
            }
            .show()
    }

    private fun doPay(method: String) {
        lifecycleScope.launch {
            try {
                val result = OrderRepository.pay(orderId, method)
                toast("支付成功（${payChannelName(result.paymentMethod)}）")
                load()
            } catch (e: Exception) {
                toast(e.message ?: getString(R.string.message_paying))
                load()
            }
        }
    }

    class ItemAdapter : RecyclerView.Adapter<ItemAdapter.VH>() {
        private var items: List<OrderItemVo> = emptyList()
        fun submit(list: List<OrderItemVo>) { items = list; notifyDataSetChanged() }
        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
            val v = LayoutInflater.from(p.context).inflate(R.layout.item_order_detail_product, p, false)
            return VH(v)
        }
        override fun onBindViewHolder(h: VH, pos: Int) = h.bind(items[pos])
        override fun getItemCount() = items.size
        class VH(v: View) : RecyclerView.ViewHolder(v) {
            private val name: TextView = v.findViewById(R.id.detailProductName)
            private val price: TextView = v.findViewById(R.id.detailProductPrice)
            private val qty: TextView = v.findViewById(R.id.detailProductQty)
            private val subtotal: TextView = v.findViewById(R.id.detailProductSubtotal)
            fun bind(i: OrderItemVo) {
                name.text = i.name
                price.text = itemView.context.getString(R.string.unit_price_format, i.price)
                qty.text = itemView.context.getString(R.string.product_count_format, i.quantity)
                subtotal.text = "小计 ￥${money(i.subtotal)}"
            }
        }
    }
}
