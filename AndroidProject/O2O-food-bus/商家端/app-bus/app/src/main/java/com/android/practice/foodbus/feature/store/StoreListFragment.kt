package com.android.practice.foodbus.feature.store

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.OpenStatusReq
import com.android.practice.foodbus.core.network.StoreVo
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.toast
import kotlinx.coroutines.launch

/** 店铺管理 Tab：逻辑与原子页面 StoreListActivity 一致（列表、营业状态切换、创建/详情）。 */
class StoreListFragment : Fragment() {

    private val stores = mutableListOf<StoreVo>()
    private lateinit var adapter: StoreAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ctx = requireContext()
        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.page_background))
        }

        val title = TextView(ctx).apply {
            text = "我的店铺"
            textSize = 20f
            setTextColor(ContextCompat.getColor(ctx, R.color.ink_900))
            gravity = Gravity.CENTER_VERTICAL
            setPadding(40, 0, 40, 0)
            setBackgroundColor(ContextCompat.getColor(ctx, R.color.surface_card))
            layoutParams = LinearLayout.LayoutParams(-1, 120)
        }
        root.addView(title)

        adapter = StoreAdapter(stores,
            onClick = { store ->
                startActivity(Intent(ctx, StoreDetailActivity::class.java).putExtra("storeId", store.id))
            },
            onToggle = { store -> toggleStatus(store) }
        )
        val rv = RecyclerView(ctx).apply {
            layoutManager = LinearLayoutManager(ctx)
            this.adapter = this@StoreListFragment.adapter
            clipToPadding = false
            setPadding(24, 24, 24, 24)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(rv)

        val addBtn = Button(ctx).apply {
            text = "＋ 创建店铺"
            textSize = 17f
            setTextColor(ContextCompat.getColor(ctx, R.color.white))
            background = ContextCompat.getDrawable(ctx, R.drawable.bg_button)
            layoutParams = LinearLayout.LayoutParams(-1, 110).apply { setMargins(32, 24, 32, 32) }
            setOnClickListener {
                startActivity(Intent(ctx, StoreEditActivity::class.java).putExtra("storeId", -1L))
            }
        }
        root.addView(addBtn)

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
                val list = unwrap { NetworkClient.api.stores() }
                stores.clear()
                stores.addAll(list)
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                toast(e.message ?: "加载店铺失败")
            }
        }
    }

    private fun toggleStatus(store: StoreVo) {
        val next = if (store.openStatus == "open") "closed" else "open"
        lifecycleScope.launch {
            try {
                val updated = unwrap { NetworkClient.api.setOpenStatus(store.id, OpenStatusReq(next)) }
                toast(if (next == "open") "已切换为营业中" else "已切换为已打烊")
                val index = stores.indexOfFirst { it.id == store.id }
                if (index >= 0) {
                    stores[index] = updated
                    adapter.notifyItemChanged(index)
                }
            } catch (e: Exception) {
                toast(e.message ?: "切换失败")
            }
        }
    }

    class StoreAdapter(
        private val items: List<StoreVo>,
        private val onClick: (StoreVo) -> Unit,
        private val onToggle: (StoreVo) -> Unit
    ) : RecyclerView.Adapter<StoreAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvStoreName)
            val info: TextView = v.findViewById(R.id.tvStoreInfo)
            val status: TextView = v.findViewById(R.id.tvStoreStatus)
            val toggle: Button = v.findViewById(R.id.btnToggleStatus)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_store, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = items[position]
            val open = s.openStatus == "open"
            holder.name.text = s.name
            holder.info.text = buildString {
                append("负责人：${s.manager?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
                append(s.description?.takeIf { it.isNotBlank() } ?: "暂无描述")
                s.address?.takeIf { it.isNotBlank() }?.let { append("\n地址：$it") }
                s.licenseNo?.takeIf { it.isNotBlank() }?.let { append("\n经营许可：$it") }
                append("\n商品 ${s.productCount} 件")
            }
            holder.status.text = "${if (open) "营业中" else "已打烊"} · 审核状态：${s.auditStatus}"
            holder.toggle.text = if (open) "切换为已打烊" else "切换为营业中"
            holder.toggle.setOnClickListener { onToggle(s) }
            holder.itemView.setOnClickListener { onClick(s) }
        }

        override fun getItemCount() = items.size
    }
}
