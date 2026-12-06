package com.android.practice.food.feature.order

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseFragment
import com.android.practice.food.core.util.formatTime
import com.android.practice.food.core.util.money
import com.android.practice.food.core.util.orderDeletable
import com.android.practice.food.core.util.orderStatusText
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.model.OrderVo
import com.android.practice.food.data.repo.OrderRepository
import kotlinx.coroutines.launch

class OrderListFragment : BaseFragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var emptyView: TextView
    private lateinit var manageButton: TextView
    private lateinit var selectionBar: LinearLayout
    private lateinit var selectAllButton: TextView
    private lateinit var deleteSelectedButton: TextView
    private lateinit var exitSelectionButton: TextView
    private lateinit var adapter: OrderAdapter

    private var allOrders: List<OrderVo> = emptyList()
    private var selectionMode = false
    private val selectedIds = mutableSetOf<Long>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val root = inflater.inflate(R.layout.fragment_order_list, container, false)
        recyclerView = root.findViewById(R.id.recyclerView)
        progress = root.findViewById(R.id.progressBar)
        emptyView = root.findViewById(R.id.emptyView)
        manageButton = root.findViewById(R.id.manageButton)
        selectionBar = root.findViewById(R.id.selectionBar)
        selectAllButton = root.findViewById(R.id.selectAllButton)
        deleteSelectedButton = root.findViewById(R.id.deleteSelectedButton)
        exitSelectionButton = root.findViewById(R.id.exitSelectionButton)
        root.findViewById<TextView>(R.id.titleText).text = getString(R.string.title_customer_order_manage)

        adapter = OrderAdapter(
            onOpen = { order ->
                if (selectionMode) handleCheck(order, !selectedIds.contains(order.id))
                else openDetail(order)
            },
            onCheck = { order, checked -> handleCheck(order, checked) }
        )
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        manageButton.setOnClickListener { showManageMenu() }
        selectAllButton.setOnClickListener { selectAll() }
        deleteSelectedButton.setOnClickListener { deleteSelected() }
        exitSelectionButton.setOnClickListener { exitSelection() }

        refresh()
        return root
    }

    fun refresh() {
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                allOrders = OrderRepository.list()
                selectedIds.retainAll(allOrders.map { it.id }.toSet())
                adapter.submit(allOrders, selectionMode, selectedIds)
                updateSelectionBar()
                progress.visibility = View.GONE
                emptyView.visibility = if (allOrders.isEmpty()) View.VISIBLE else View.GONE
                if (allOrders.isEmpty()) emptyView.text = "暂无订单，快去点餐吧"
            } catch (e: Exception) {
                progress.visibility = View.GONE
                emptyView.visibility = View.VISIBLE
                emptyView.text = e.message ?: "加载订单失败"
            }
        }
    }

    private fun openDetail(order: OrderVo) {
        startActivity(Intent(requireContext(), OrderDetailActivity::class.java).apply {
            putExtra("orderId", order.id)
        })
    }

    private fun showManageMenu() {
        val popup = PopupMenu(requireContext(), manageButton)
        popup.menu.add("回收站")
        popup.menu.add("筛选")
        popup.setOnMenuItemClickListener { item ->
            when (item.title.toString()) {
                "回收站" -> {
                    startActivity(Intent(requireContext(), OrderRecycleBinActivity::class.java))
                    true
                }
                "筛选" -> { enterSelection(); true }
                else -> false
            }
        }
        popup.show()
    }

    private fun enterSelection() {
        selectionMode = true
        selectedIds.clear()
        manageButton.text = "筛选中"
        selectionBar.visibility = View.VISIBLE
        adapter.submit(allOrders, true, selectedIds)
        updateSelectionBar()
        if (allOrders.none { orderDeletable(it.status) }) {
            toast("暂无可勾选的已完成或未完成订单")
        }
    }

    private fun exitSelection() {
        selectionMode = false
        selectedIds.clear()
        manageButton.text = "管理"
        selectionBar.visibility = View.GONE
        adapter.submit(allOrders, false, selectedIds)
        updateSelectionBar()
    }

    private fun handleCheck(order: OrderVo, checked: Boolean) {
        if (!orderDeletable(order.status)) {
            toast("该订单未结束，不允勾选")
            adapter.submit(allOrders, selectionMode, selectedIds)
            return
        }
        if (checked) selectedIds.add(order.id) else selectedIds.remove(order.id)
        adapter.submit(allOrders, selectionMode, selectedIds)
        updateSelectionBar()
    }

    private fun selectAll() {
        val selectable = allOrders.filter { orderDeletable(it.status) }
        if (selectable.isEmpty()) {
            toast("暂无可勾选的订单")
            return
        }
        selectedIds.clear()
        selectedIds.addAll(selectable.map { it.id })
        adapter.submit(allOrders, selectionMode, selectedIds)
        updateSelectionBar()
    }

    private fun updateSelectionBar() {
        deleteSelectedButton.text = if (selectedIds.isEmpty()) "删除选中" else "删除选中（${selectedIds.size}）"
        deleteSelectedButton.alpha = if (selectedIds.isEmpty()) 0.5f else 1f
    }

    private fun deleteSelected() {
        if (selectedIds.isEmpty()) {
            toast("请先勾选订单")
            return
        }
        lifecycleScope.launch {
            try {
                val result = OrderRepository.batchDelete(selectedIds.toList())
                val msg = if (result.skipped > 0)
                    "已删除 ${result.deleted} 个订单，跳过 ${result.skipped} 个未结束订单"
                else "已删除 ${result.deleted} 个订单，15 天后彻底清除"
                toast(msg)
                exitSelection()
                refresh()
            } catch (e: Exception) {
                toast(e.message ?: "删除失败")
            }
        }
    }

    class OrderAdapter(
        private val onOpen: (OrderVo) -> Unit,
        private val onCheck: (OrderVo, Boolean) -> Unit
    ) : RecyclerView.Adapter<OrderAdapter.VH>() {

        private var items: List<OrderVo> = emptyList()
        private var selectionMode = false
        private var selectedIds: Set<Long> = emptySet()

        fun submit(list: List<OrderVo>, selectionMode: Boolean, selectedIds: Set<Long>) {
            items = list
            this.selectionMode = selectionMode
            this.selectedIds = selectedIds
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
            val v = LayoutInflater.from(p.context).inflate(R.layout.item_order, p, false)
            return VH(v)
        }

        override fun onBindViewHolder(h: VH, pos: Int) = h.bind(items[pos])
        override fun getItemCount() = items.size

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            private val storeName: TextView = v.findViewById(R.id.orderStoreName)
            private val orderNo: TextView = v.findViewById(R.id.orderNo)
            private val time: TextView = v.findViewById(R.id.orderTime)
            private val summary: TextView = v.findViewById(R.id.orderSummary)
            private val amount: TextView = v.findViewById(R.id.orderAmount)
            private val status: TextView = v.findViewById(R.id.orderStatus)
            private val checkbox: CheckBox = v.findViewById(R.id.orderCheckbox)

            fun bind(o: OrderVo) {
                storeName.text = o.storeName ?: "门店"
                orderNo.text = String.format("订单号：%s", o.orderNo)
                time.text = formatTime(o.createdAt)
                summary.text = o.items.take(3).joinToString("、") { "${it.name} x${it.quantity}" } +
                    if (o.items.size > 3) " 等" else ""
                amount.text = "￥${money(o.payAmount ?: o.totalAmount)}"
                status.text = orderStatusText(o.status)
                val color = when (o.status) {
                    "paid" -> R.color.primary_red
                    "unfinished", "cancelled" -> R.color.black_50
                    else -> R.color.product_label
                }
                status.setTextColor(itemView.context.resources.getColor(color, null))

                checkbox.visibility = if (selectionMode) View.VISIBLE else View.GONE
                checkbox.setOnCheckedChangeListener(null)
                checkbox.isChecked = selectedIds.contains(o.id)
                val deletable = orderDeletable(o.status)
                checkbox.isEnabled = deletable
                checkbox.alpha = if (deletable) 1f else 0.4f
                checkbox.setOnCheckedChangeListener { _, checked -> onCheck(o, checked) }

                itemView.setOnClickListener { onOpen(o) }
            }
        }
    }
}
