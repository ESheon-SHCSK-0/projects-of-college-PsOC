package com.android.practice.foodbus.feature.store

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.OpenStatusReq
import com.android.practice.foodbus.core.network.StoreVo
import com.android.practice.foodbus.core.network.TokenStore
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.toast
import com.android.practice.foodbus.feature.auth.LoginActivity
import kotlinx.coroutines.launch

class StoreListActivity : AppCompatActivity() {

    private lateinit var adapter: StoreAdapter
    private val stores = mutableListOf<StoreVo>()

    override fun onResume() {
        super.onResume()
        loadStores()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_store_list)

        adapter = StoreAdapter(stores,
            onClick = { store ->
                startActivity(Intent(this, StoreDetailActivity::class.java).putExtra("storeId", store.id))
            },
            onToggle = { store -> toggleStatus(store) }
        )
        findViewById<RecyclerView>(R.id.rvStores).apply {
            layoutManager = LinearLayoutManager(this@StoreListActivity)
            this.adapter = this@StoreListActivity.adapter
        }

        findViewById<Button>(R.id.btnAddStore).setOnClickListener {
            startActivity(Intent(this, StoreEditActivity::class.java).putExtra("storeId", -1L))
        }
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            TokenStore.clear(this)
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun toggleStatus(store: StoreVo) {
        val next = if (store.openStatus == "open") "closed" else "open"
        lifecycleScope.launch {
            try {
                val updated = unwrap { NetworkClient.api.setOpenStatus(store.id, OpenStatusReq(next)) }
                toast(if (next == "open") "已切换为营业中" else "已切换为已打烊")
                val index = stores.indexOfFirst { it.id == store.id }
                if (index >= 0) { stores[index] = updated; adapter.notifyItemChanged(index) }
            } catch (e: Exception) {
                toast(e.message ?: "切换失败")
            }
        }
    }

    private fun loadStores() {
        lifecycleScope.launch {
            try {
                val list = unwrap { NetworkClient.api.stores() }
                stores.clear(); stores.addAll(list)
                adapter.notifyDataSetChanged()
            } catch (e: Exception) {
                toast(e.message ?: "加载店铺失败")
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
