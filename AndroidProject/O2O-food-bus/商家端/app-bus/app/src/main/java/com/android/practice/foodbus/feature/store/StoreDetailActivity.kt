package com.android.practice.foodbus.feature.store

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.CategoryReq
import com.android.practice.foodbus.core.network.CategoryVo
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.ProductReq
import com.android.practice.foodbus.core.network.ProductVo
import com.android.practice.foodbus.core.network.StoreVo
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.confirm
import com.android.practice.foodbus.core.util.toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class StoreDetailActivity : AppCompatActivity() {

    private var storeId: Long = -1L
    private val categories = mutableListOf<CategoryVo>()
    private val products = mutableListOf<ProductVo>()
    private lateinit var adapter: ProductGroupAdapter

    override fun onResume() {
        super.onResume()
        if (storeId > 0) loadDetail()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_store_detail)
        storeId = intent.getLongExtra("storeId", -1L)

        adapter = ProductGroupAdapter(categories, products, { showProductDialog(it) }, { deleteProduct(it) })
        findViewById<RecyclerView>(R.id.rvProducts).apply {
            layoutManager = LinearLayoutManager(this@StoreDetailActivity)
            this.adapter = this@StoreDetailActivity.adapter
        }

        findViewById<android.widget.Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<android.widget.Button>(R.id.btnEditStore).setOnClickListener {
            startActivity(Intent(this, StoreEditActivity::class.java).putExtra("storeId", storeId))
        }
        findViewById<android.widget.Button>(R.id.btnDeleteStore).setOnClickListener {
            confirm("删除店铺", "删除后该店铺将从点餐端主页同步消失，确定删除吗？") { deleteStore() }
        }
        findViewById<android.widget.Button>(R.id.btnAddProduct).setOnClickListener { showProductDialog(null) }
        findViewById<android.widget.Button>(R.id.btnManageCategories).setOnClickListener { showCategoryManager() }
    }

    private fun loadDetail() {
        lifecycleScope.launch {
            try {
                val store = unwrap { NetworkClient.api.storeDetail(storeId) }
                render(store)
            } catch (e: Exception) {
                toast(e.message ?: "加载详情失败")
            }
        }
    }

    private fun render(store: StoreVo) {
        findViewById<TextView>(R.id.tvStoreName).text = store.name
        findViewById<TextView>(R.id.tvStoreInfo).text = buildString {
            append("状态：${if (store.openStatus == "open") "营业中" else "已打烊"}\n")
            append("负责人：${store.manager?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("经营许可：${store.licenseNo?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("描述：${store.description?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("所在区域：${store.region?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("地址：${store.address?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("店铺图片：${store.images.size} 张（第 1 张作点餐端头像）\n")
            append("电话：${store.contactPhone?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("营业时间：${store.businessHours?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("商标图片：${store.logoUrl?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("地址图片：${store.addressImageUrl?.takeIf { it.isNotBlank() } ?: "暂无"}\n")
            append("商品数量：${store.products.size} · 分组 ${store.categories.size} 个")
        }
        findViewById<TextView>(R.id.tvAuditInfo).text =
            "认证状态：${store.audit.status}\n${store.audit.message}"
        categories.clear(); categories.addAll(store.categories)
        products.clear(); products.addAll(store.products)
        adapter.refresh()
    }

    private fun deleteStore() {
        lifecycleScope.launch {
            try {
                unwrap { NetworkClient.api.deleteStore(storeId) }
                toast("店铺已删除，点餐端已同步")
                finish()
            } catch (e: Exception) {
                toast(e.message ?: "删除失败")
            }
        }
    }

    // ===== 分组管理弹窗：新建 / 重命名 / 删除 =====
    private fun showCategoryManager() {
        lifecycleScope.launch {
            try {
                val list = unwrap { NetworkClient.api.categories(storeId) }
                categories.clear(); categories.addAll(list)
                adapter.refresh()
                buildCategoryManagerDialog().show()
            } catch (e: Exception) {
                toast(e.message ?: "加载分组失败")
            }
        }
    }

    private fun buildCategoryManagerDialog(): androidx.appcompat.app.AlertDialog {
        val ctx = this
        val names = categories.map { "${it.name}（${it.productCount} 件）" }.toMutableList()
        val adapter = ArrayAdapter(ctx, android.R.layout.select_dialog_item, names)
        return MaterialAlertDialogBuilder(ctx)
            .setTitle("分组管理")
            .setAdapter(adapter) { _, which ->
                val cat = categories[which]
                confirm("分组操作", "对分组「${cat.name}」做什么？", {
                    showRenameCategoryDialog(cat)
                }, "重命名", {
                    confirm("删除分组",
                        "删除「${cat.name}」？该分组下的商品将迁移到其它分组（若无其它分组则新建「菜单」分组）。",
                        { deleteCategory(cat) })
                }, "删除")
            }
            .setPositiveButton("＋ 新建分组", null) // 下面覆盖，见 create()
            .setNegativeButton("关闭", null)
            .create().apply {
                setOnShowListener {
                    getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        showCreateCategoryDialog()
                    }
                }
            }
    }

    private fun showCreateCategoryDialog() {
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val name = EditText(this).apply { hint = "分组名称（如：热销推荐）" }
        val sort = EditText(this).apply {
            hint = "排序（数字，越小越靠前，选填）"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        container.addView(name); container.addView(sort)
        MaterialAlertDialogBuilder(this)
            .setTitle("新建分组")
            .setView(container)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val n = name.text.toString().trim()
                if (n.isEmpty()) { toast("分组名称不能为空"); return@setPositiveButton }
                val s = sort.text.toString().toIntOrNull() ?: 0
                lifecycleScope.launch {
                    try {
                        unwrap { NetworkClient.api.createCategory(storeId, CategoryReq(n, s)) }
                        toast("分组已创建")
                        loadDetail()
                    } catch (e: Exception) { toast(e.message ?: "创建失败") }
                }
            }.show()
    }

    private fun showRenameCategoryDialog(cat: CategoryVo) {
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val name = EditText(this).apply { setText(cat.name); hint = "分组名称" }
        val sort = EditText(this).apply {
            setText(cat.sortOrder.toString()); hint = "排序（数字）"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        container.addView(name); container.addView(sort)
        MaterialAlertDialogBuilder(this)
            .setTitle("重命名分组")
            .setView(container)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val n = name.text.toString().trim()
                if (n.isEmpty()) { toast("分组名称不能为空"); return@setPositiveButton }
                val s = sort.text.toString().toIntOrNull() ?: 0
                lifecycleScope.launch {
                    try {
                        unwrap { NetworkClient.api.updateCategory(storeId, cat.id, CategoryReq(n, s)) }
                        toast("分组已更新")
                        loadDetail()
                    } catch (e: Exception) { toast(e.message ?: "更新失败") }
                }
            }.show()
    }

    private fun deleteCategory(cat: CategoryVo) {
        lifecycleScope.launch {
            try {
                unwrap { NetworkClient.api.deleteCategory(storeId, cat.id) }
                toast("分组已删除，商品已迁移")
                loadDetail()
            } catch (e: Exception) { toast(e.message ?: "删除失败") }
        }
    }

    // ===== 商品新增/编辑弹窗（含分组选择） =====
    private fun showProductDialog(existing: ProductVo?) {
        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val name = EditText(this).apply { hint = "商品名称"; setText(existing?.name ?: "") }
        val price = EditText(this).apply {
            hint = "价格（元）"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(existing?.price?.toString() ?: "")
        }
        val desc = EditText(this).apply { hint = "商品描述（选填）"; setText(existing?.description ?: "") }

        container.addView(name); container.addView(price); container.addView(desc)

        // 分组选择：Spinner
        val catNames = mutableListOf<String>()
        val catIds = mutableListOf<Long>()
        categories.forEach { catNames.add(it.name); catIds.add(it.id) }
        val selectedCatId: Long?
        val spinner: Spinner?
        if (catNames.isEmpty()) {
            selectedCatId = null
            spinner = null
            container.addView(TextView(this).apply {
                text = "（暂无分组，保存后将归入默认分组「菜单」）"
                textSize = 13f
                setPadding(0, 8, 0, 8)
            })
        } else {
            val sp = Spinner(this)
            sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, catNames)
            val idx = if (existing != null) catIds.indexOf(existing.categoryId) else -1
            sp.setSelection(if (idx >= 0) idx else 0)
            container.addView(TextView(this).apply { text = "所属分组"; textSize = 13f; setPadding(0, 8, 0, 0) })
            container.addView(sp)
            spinner = sp
            selectedCatId = null
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "新增商品" else "修改商品")
            .setView(container)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val n = name.text.toString().trim()
                val p = price.text.toString().toDoubleOrNull()
                if (n.isEmpty()) { toast("商品名称不能为空"); return@setPositiveButton }
                if (p == null || p <= 0) { toast("价格必须大于 0"); return@setPositiveButton }
                val cid = if (spinner != null && catIds.isNotEmpty()) {
                    catIds[spinner.selectedItemPosition]
                } else selectedCatId
                val req = ProductReq(
                    name = n,
                    price = p,
                    description = desc.text.toString().trim().ifEmpty { null },
                    categoryId = cid
                )
                lifecycleScope.launch {
                    try {
                        if (existing == null) unwrap { NetworkClient.api.createProduct(storeId, req) }
                        else unwrap { NetworkClient.api.updateProduct(existing.id, req) }
                        toast(if (existing == null) "商品已新增" else "商品已修改")
                        loadDetail()
                    } catch (e: Exception) {
                        toast(e.message ?: "保存商品失败")
                    }
                }
            }
            .show()
    }

    private fun deleteProduct(product: ProductVo) {
        confirm("删除商品", "确定删除「${product.name}」吗？") {
            lifecycleScope.launch {
                try {
                    unwrap { NetworkClient.api.deleteProduct(product.id) }
                    toast("商品已删除")
                    loadDetail()
                } catch (e: Exception) {
                    toast(e.message ?: "删除失败")
                }
            }
        }
    }

    /**
     * 商品列表：按分组展示（分组标题行 + 商品行）。
     * 无分组时以默认分组「菜单」展示全部商品。
     */
    class ProductGroupAdapter(
        private val categories: List<CategoryVo>,
        private val products: List<ProductVo>,
        private val onEdit: (ProductVo) -> Unit,
        private val onDelete: (ProductVo) -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private sealed class Row {
            data class Header(val name: String, val count: Int) : Row()
            data class Item(val product: ProductVo) : Row()
        }
        private val rows = mutableListOf<Row>()

        private fun rebuild() {
            rows.clear()
            if (categories.isEmpty()) {
                if (products.isNotEmpty()) {
                    rows.add(Row.Header("菜单", products.size))
                    products.forEach { rows.add(Row.Item(it)) }
                }
                return
            }
            categories.forEach { cat ->
                val inCat = products.filter { it.categoryId == cat.id }
                rows.add(Row.Header(cat.name, inCat.size))
                inCat.forEach { rows.add(Row.Item(it)) }
            }
            // 孤儿商品（归属分组不存在）归入"其它"
            val knownIds = categories.map { it.id }.toSet()
            val orphans = products.filter { it.categoryId !in knownIds }
            if (orphans.isNotEmpty()) {
                rows.add(Row.Header("其它", orphans.size))
                orphans.forEach { rows.add(Row.Item(it)) }
            }
        }

        init { rebuild() }

        fun refresh() {
            rebuild()
            notifyDataSetChanged()
        }

        override fun getItemViewType(position: Int) = if (rows[position] is Row.Header) 0 else 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val ctx = parent.context
            return if (viewType == 0) {
                val v = LayoutInflater.from(ctx).inflate(R.layout.item_category_header_manage, parent, false)
                HeaderVH(v)
            } else {
                val v = LayoutInflater.from(ctx).inflate(R.layout.item_product_manage, parent, false)
                ProductVH(v)
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = rows[position]) {
                is Row.Header -> {
                    val h = holder as HeaderVH
                    h.title.text = row.name
                    h.count.text = "${row.count} 件"
                }
                is Row.Item -> {
                    val h = holder as ProductVH
                    val p = row.product
                    h.name.text = p.name
                    h.price.text = "￥${String.format("%.2f", p.price)} · 销量 ${p.sales}"
                    h.itemView.findViewById<android.widget.Button>(R.id.btnEditProduct).setOnClickListener { onEdit(p) }
                    h.itemView.findViewById<android.widget.Button>(R.id.btnDeleteProduct).setOnClickListener { onDelete(p) }
                }
            }
        }

        override fun getItemCount() = rows.size

        override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
            super.onAttachedToRecyclerView(recyclerView)
            rebuild()
            notifyDataSetChanged()
        }

        class HeaderVH(v: View) : RecyclerView.ViewHolder(v) {
            val title: TextView = v.findViewById(R.id.tvCategoryTitle)
            val count: TextView = v.findViewById(R.id.tvCategoryCount)
        }
        class ProductVH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.tvProductName)
            val price: TextView = v.findViewById(R.id.tvProductPrice)
        }
    }
}
