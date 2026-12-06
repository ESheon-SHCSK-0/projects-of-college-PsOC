package com.android.practice.food.feature.store

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.*
import com.android.practice.food.data.model.*
import com.android.practice.food.data.repo.CartRepository
import com.android.practice.food.data.repo.CatalogRepository
import com.android.practice.food.data.repo.CouponRepository
import com.android.practice.food.data.repo.OrderRepository
import com.android.practice.food.feature.order.OrderDetailActivity
import kotlinx.coroutines.launch

class StoreDetailActivity : BaseActivity() {

    private lateinit var headerPager: ViewPager2
    private lateinit var headerDots: LinearLayout
    private lateinit var headerTag: TextView
    private lateinit var storeNameOverlay: TextView
    private lateinit var tabMenu: TextView
    private lateinit var tabDetail: TextView
    private lateinit var menuContent: LinearLayout
    private lateinit var detailContent: ScrollView
    private lateinit var categoryRecycler: RecyclerView
    private lateinit var productRecycler: RecyclerView
    private lateinit var cartBar: LinearLayout
    private lateinit var cartPanel: LinearLayout
    private lateinit var cartRecycler: RecyclerView
    private lateinit var tvTotalQty: TextView
    private lateinit var tvTotalPrice: TextView
    private lateinit var btnCheckout: TextView
    private lateinit var progress: ProgressBar

    private var storeId: Long = 0
    private var store: StoreVo? = null
    private var cart: CartVo = CartVo()
    private var selectedCategory = 0
    private var isScrollingByClick = false
    private var currentTab = 0

    private var imageUrls: List<String> = emptyList()
    private val sliderHandler = Handler(Looper.getMainLooper())
    private val sliderRunnable = object : Runnable {
        override fun run() {
            if (imageUrls.size > 1) {
                headerPager.currentItem = (headerPager.currentItem + 1) % imageUrls.size
                sliderHandler.postDelayed(this, 3000)
            }
        }
    }

    private lateinit var categoryAdapter: CategoryAdapter
    private lateinit var productAdapter: ProductAdapter
    private lateinit var cartAdapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        storeId = intent.getLongExtra("storeId", 0)
        setContentView(buildView())
        loadStore()
        loadCart()
    }

    override fun onResume() {
        super.onResume()
        loadCart()
    }

    override fun onDestroy() {
        sliderHandler.removeCallbacks(sliderRunnable)
        super.onDestroy()
    }

    private fun buildView(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        // 顶部店铺图片 + 透明返回按钮
        val header = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, resources.getDimensionPixelSize(R.dimen.store_detail_header_height))
        }
        headerPager = ViewPager2(this).apply {
            id = View.generateViewId()
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    renderDots(position)
                    if (imageUrls.size > 1) headerTag.text = "图片 ${position + 1}/${imageUrls.size}"
                }
            })
        }
        headerDots = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(-2, -2).apply {
                gravity = android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
                setMargins(0, 0, 0, 12)
            }
        }
        val back = TextView(this).apply {
            text = "‹"
            textSize = 36f
            setTextColor(resources.getColor(R.color.white, null))
            setPadding(28, 12, 40, 40)
            setBackgroundResource(R.color.transparent)
            // 必须限定为左上角自身大小，否则 FrameLayout 默认 MATCH_PARENT 会覆盖整个图片区域
            layoutParams = FrameLayout.LayoutParams(-2, -2).apply {
                gravity = android.view.Gravity.TOP or android.view.Gravity.START
            }
            setOnClickListener { finish() }
        }
        storeNameOverlay = TextView(this).apply {
            textSize = 20f
            setTextColor(resources.getColor(R.color.white, null))
            setTypeface(null, android.graphics.Typeface.BOLD)
            setShadowLayer(6f, 0f, 1f, resources.getColor(R.color.black_90, null))
            setPadding(24, 0, 24, 24)
            gravity = android.view.Gravity.START or android.view.Gravity.BOTTOM
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        headerTag = TextView(this).apply {
            text = "商标"
            textSize = 11f
            setTextColor(resources.getColor(R.color.white, null))
            background = resources.getDrawable(R.drawable.bg_image_tag, null)
            layoutParams = FrameLayout.LayoutParams(-2, -2).apply {
                gravity = android.view.Gravity.END or android.view.Gravity.BOTTOM
                setMargins(0, 0, 24, 24)
            }
        }
        header.addView(headerPager); header.addView(storeNameOverlay); header.addView(back)
        header.addView(headerDots); header.addView(headerTag)

        // 菜单 / 详细 导航
        val tabs = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(resources.getColor(R.color.white, null))
            layoutParams = LinearLayout.LayoutParams(-1, resources.getDimensionPixelSize(R.dimen.store_detail_tab_height))
        }
        tabMenu = TextView(this).apply {
            text = "菜单"; gravity = android.view.Gravity.CENTER
            textSize = 16f; setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            setOnClickListener { switchTab(0) }
        }
        tabDetail = TextView(this).apply {
            text = "详细"; gravity = android.view.Gravity.CENTER
            textSize = 16f; setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            setOnClickListener { switchTab(1) }
        }
        tabs.addView(tabMenu); tabs.addView(tabDetail)
        renderTabSelection()

        progress = ProgressBar(this).apply {
            isIndeterminate = true
            layoutParams = LinearLayout.LayoutParams(-1, 8)
        }

        val switcher = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            background = resources.getDrawable(R.color.white, null)
        }

        menuContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(-1, -1)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        categoryRecycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(context)
            layoutParams = LinearLayout.LayoutParams(96, -1)
            setBackgroundColor(resources.getColor(R.color.page_background, null))
        }
        productRecycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(context)
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
            clipToPadding = false
            setPadding(12, 0, 12, 12)
        }
        body.addView(categoryRecycler); body.addView(productRecycler)
        menuContent.addView(body)

        detailContent = ScrollView(this).apply {
            layoutParams = FrameLayout.LayoutParams(-1, -1)
            visibility = View.GONE
            alpha = 0f
            isVerticalScrollBarEnabled = false
        }
        val detailBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
            setPadding(20, 16, 20, 24)
        }
        detailContent.addView(detailBox)
        switcher.addView(menuContent); switcher.addView(detailContent)

        cartAdapter = CartAdapter(
            onMinus = { updateQty(it.productId, it.quantity - 1) },
            onPlus = { updateQty(it.productId, it.quantity + 1) },
            onRemove = { removeFromCart(it.productId) }
        )
        cartBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setBackgroundColor(resources.getColor(R.color.white, null))
            setPadding(16, 10, 16, 10)
            elevation = 16f
            layoutParams = LinearLayout.LayoutParams(-1, resources.getDimensionPixelSize(R.dimen.shopping_cart_bottom_bar_height))
        }
        val cartBadge = TextView(this).apply {
            text = "🛒"; textSize = 22f
            setPadding(12, 8, 12, 8)
            background = resources.getDrawable(R.drawable.bg_cart_badge, null)
            setOnClickListener { toggleCartPanel() }
        }
        tvTotalQty = TextView(this).apply {
            text = "0 件"; setTextColor(resources.getColor(R.color.ink_500, null)); textSize = 12f
            setPadding(10, 0, 0, 0)
            setOnClickListener { toggleCartPanel() }
        }
        tvTotalPrice = TextView(this).apply {
            text = "￥0.00"; setTextColor(resources.getColor(R.color.red_price, null)); textSize = 20f
            setTypeface(null, android.graphics.Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = 12 }
            setOnClickListener { toggleCartPanel() }
        }
        btnCheckout = TextView(this).apply {
            text = getString(R.string.label_create_order)
            setTextColor(resources.getColor(R.color.white, null))
            setTextSize(15f)
            setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(32, 14, 32, 14)
            background = resources.getDrawable(R.drawable.bg_shopping_cart_create_order, null)
            setOnClickListener { checkout() }
        }
        cartBar.addView(cartBadge); cartBar.addView(tvTotalQty); cartBar.addView(tvTotalPrice); cartBar.addView(btnCheckout)

        cartPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            setBackgroundColor(resources.getColor(R.color.white, null))
            layoutParams = LinearLayout.LayoutParams(-1, 420)
            elevation = 12f
        }
        val panelTitle = TextView(this).apply {
            text = "购物车明细"; textSize = 16f; setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(resources.getColor(R.color.black_90, null))
            setPadding(16, 12, 16, 12)
        }
        val clear = TextView(this).apply {
            text = getString(R.string.label_clear_shopping_cart)
            setTextColor(resources.getColor(R.color.link_text, null)); textSize = 14f
            setPadding(16, 12, 16, 12)
            gravity = android.view.Gravity.END
            layoutParams = LinearLayout.LayoutParams(-1, -2)
            setOnClickListener { clearCart() }
        }
        cartRecycler = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(context)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
            adapter = cartAdapter
        }
        cartPanel.addView(panelTitle); cartPanel.addView(clear); cartPanel.addView(cartRecycler)

        root.addView(header)
        root.addView(tabs)
        root.addView(progress)
        root.addView(switcher)
        root.addView(cartPanel)
        root.addView(cartBar)
        return root
    }

    private fun renderTabSelection() {
        tabMenu.setTextColor(resources.getColor(if (currentTab == 0) R.color.brand_dark else R.color.ink_500, null))
        tabDetail.setTextColor(resources.getColor(if (currentTab == 1) R.color.brand_dark else R.color.ink_500, null))
        tabMenu.setTypeface(null, if (currentTab == 0) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        tabDetail.setTypeface(null, if (currentTab == 1) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
        tabMenu.background = tabIndicator(currentTab == 0)
        tabDetail.background = tabIndicator(currentTab == 1)
    }

    /** 选中 Tab 底部显示薄荷指示条，未选中透明 */
    private fun tabIndicator(active: Boolean): android.graphics.drawable.Drawable {
        val bar = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.RECTANGLE
            setColor(resources.getColor(if (active) R.color.brand else R.color.transparent, null))
        }
        val insetTop = resources.getDimensionPixelSize(R.dimen.store_detail_tab_height) - resources.getDimensionPixelSize(R.dimen.space_xs)
        return android.graphics.drawable.LayerDrawable(arrayOf(bar)).apply {
            setLayerInset(0, 0, insetTop, 0, 0)
        }
    }

    private fun switchTab(tab: Int) {
        if (tab == currentTab) return
        val out = if (currentTab == 0) menuContent else detailContent
        val incoming = if (tab == 0) menuContent else detailContent
        val direction = if (tab == 0) -1f else 1f
        currentTab = tab
        renderTabSelection()
        out.animate().alpha(0f).translationX(40f * direction).setDuration(180).withEndAction {
            out.visibility = View.GONE
            incoming.visibility = View.VISIBLE
            incoming.alpha = 0f
            incoming.translationX = -40f * direction
            incoming.animate().alpha(1f).translationX(0f).setDuration(200).start()
        }.start()
    }

    private fun loadStore() {
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                store = CatalogRepository.store(storeId)
                val s = store!!
                storeNameOverlay.text = s.name
                // 首图作为商铺列表头像，菜单页轮播展示其余图片；只有一张时仍显示该图
                val uploaded = s.images.filter { it.isNotBlank() }
                imageUrls = uploaded.drop(1).ifEmpty {
                    uploaded.take(1).ifEmpty {
                        listOfNotNull(s.logoUrl?.takeIf { it.isNotBlank() }
                            ?: s.addressImageUrl?.takeIf { it.isNotBlank() }
                            ?: s.imageUrl?.takeIf { it.isNotBlank() })
                    }
                }
                headerPager.adapter = HeaderPagerAdapter(imageUrls)
                renderDots(0)
                headerTag.text = if (imageUrls.size > 1) {
                    "图片 1/${imageUrls.size}"
                } else when {
                    s.logoUrl?.isNotBlank() == true -> "商家商标"
                    s.addressImageUrl?.isNotBlank() == true -> "地址图片"
                    else -> "门店图片"
                }
                sliderHandler.removeCallbacks(sliderRunnable)
                if (imageUrls.size > 1) sliderHandler.postDelayed(sliderRunnable, 3000)
                renderDetail(s)

                categoryAdapter = CategoryAdapter(s.categories) { pos -> scrollToCategory(pos) }
                categoryRecycler.adapter = categoryAdapter
                productAdapter = ProductAdapter(s.categories) { productId -> addToCart(productId) }
                productRecycler.adapter = productAdapter
                productRecycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                    override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                        if (isScrollingByClick) return
                        val lm = rv.layoutManager as LinearLayoutManager
                        productAdapter.categoryIndexAt(lm.findFirstVisibleItemPosition())?.let {
                            categoryAdapter.select(it)
                        }
                    }
                })
                progress.visibility = View.GONE
            } catch (e: Exception) {
                progress.visibility = View.GONE
                toast(e.message ?: "加载失败")
            }
        }
    }

    private fun renderDetail(s: StoreVo) {
        val box = (detailContent.getChildAt(0) as LinearLayout)
        box.removeAllViews()
        val rows = listOf(
            "店铺名称" to s.name,
            "营业状态" to if (s.openStatus == "open") "营业中" else "已打烊",
            "店铺地址" to (s.address?.takeIf { it.isNotBlank() } ?: "暂无"),
            "负责人" to (s.manager?.takeIf { it.isNotBlank() } ?: "暂无"),
            "联系方式" to (s.contactPhone?.takeIf { it.isNotBlank() } ?: "暂无"),
            "营业时间" to (s.businessHours?.takeIf { it.isNotBlank() } ?: "暂无"),
            "经营许可" to (s.licenseNo?.takeIf { it.isNotBlank() } ?: "暂无"),
            "店铺描述" to (s.description?.takeIf { it.isNotBlank() } ?: "暂无")
        )
        rows.forEach { (label, value) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setBackgroundColor(resources.getColor(R.color.surface_card, null))
                setPadding(14, 14, 14, 14)
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = resources.getDimensionPixelSize(R.dimen.space_sm)
                }
                background = resources.getDrawable(R.drawable.bg_order_list_item, null)
            }
            val labelView = TextView(this).apply {
                text = label; textSize = 14f
                setSingleLine(true)
                setTextColor(resources.getColor(R.color.ink_500, null))
                layoutParams = LinearLayout.LayoutParams(130, -2)
            }
            val valueView = TextView(this).apply {
                text = value; textSize = 15f
                setTextColor(resources.getColor(if (label == "营业状态" && s.openStatus == "open") R.color.brand_dark else R.color.ink_900, null))
                setTypeface(null, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            row.addView(labelView); row.addView(valueView)
            box.addView(row)
        }
    }

    private fun loadCart() {
        lifecycleScope.launch {
            try {
                cart = CartRepository.get()
                renderCart()
            } catch (e: Exception) {
                // 静默处理购物车加载失败
            }
        }
    }

    private fun renderCart() {
        tvTotalQty.text = "${cart.totalQuantity} 件"
        tvTotalPrice.text = "￥${money(cart.totalAmount)}"
        cartAdapter.submit(cart.items)
    }

    private fun scrollToCategory(pos: Int) {
        selectedCategory = pos
        categoryAdapter.select(pos)
        isScrollingByClick = true
        val lm = productRecycler.layoutManager as LinearLayoutManager
        lm.scrollToPositionWithOffset(productAdapter.offsetOfCategory(pos), 0)
        productRecycler.post { isScrollingByClick = false }
    }

    private fun toggleCartPanel() {
        cartPanel.visibility = if (cartPanel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
    }

    private fun addToCart(productId: Long) {
        lifecycleScope.launch {
            try {
                cart = CartRepository.add(productId, 1)
                renderCart()
                toast("已加入购物车")
            } catch (e: Exception) { toast(e.message ?: "添加失败") }
        }
    }

    private fun updateQty(productId: Long, qty: Int) {
        lifecycleScope.launch {
            try {
                cart = if (qty <= 0) CartRepository.remove(productId) else CartRepository.update(productId, qty)
                renderCart()
            } catch (e: Exception) { toast(e.message ?: "更新失败") }
        }
    }

    private fun removeFromCart(productId: Long) = updateQty(productId, 0)

    private fun clearCart() {
        showConfirm(this, getString(R.string.alert_title_clear_shopping_cart),
            getString(R.string.alert_message_clear_shopping_cart)) {
            lifecycleScope.launch {
                try { cart = CartRepository.clear(); renderCart(); cartPanel.visibility = View.GONE }
                catch (e: Exception) { toast(e.message ?: "清空失败") }
            }
        }
    }

    private fun checkout() {
        if (cart.totalQuantity == 0) { toast("购物车为空"); return }
        lifecycleScope.launch {
            val usable = try {
                CouponRepository.list().filter {
                    !it.used && it.expireAt > System.currentTimeMillis() && cart.totalAmount >= it.threshold
                }
            } catch (e: Exception) { emptyList() }
            val labels = mutableListOf("不使用优惠券").apply {
                addAll(usable.map { "${it.title}（满${money(it.threshold)}减${money(it.amount)}）" })
            }
            val labelArray = labels.toTypedArray()
            var selected = 0
            androidx.appcompat.app.AlertDialog.Builder(this@StoreDetailActivity)
                .setTitle("选择优惠券")
                .setSingleChoiceItems(labelArray, 0) { _, which -> selected = which }
                .setNegativeButton("暂不结算", null)
                .setPositiveButton("确定") { _, _ ->
                    val couponId = if (selected == 0) null else usable.getOrNull(selected - 1)?.id
                    confirmCreateOrder(couponId)
                }
                .show()
        }
    }

    private fun confirmCreateOrder(couponId: Long?) {
        showConfirm(this, getString(R.string.title_create_order_confirm), getString(R.string.message_create_order_confirm)) {
            lifecycleScope.launch {
                try {
                    val order = OrderRepository.create(storeId, couponId)
                    cartPanel.visibility = View.GONE
                    startActivity(Intent(this@StoreDetailActivity, OrderDetailActivity::class.java).apply {
                        putExtra("orderId", order.id)
                    })
                } catch (e: Exception) { toast(e.message ?: getString(R.string.message_create_order_failed)) }
            }
        }
    }

    private fun renderDots(current: Int) {
        headerDots.removeAllViews()
        if (imageUrls.size <= 1) return
        repeat(imageUrls.size) { index ->
            headerDots.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(9, 9).apply { if (index > 0) leftMargin = 8 }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (index == current) Color.WHITE else Color.parseColor("#88FFFFFF"))
                }
            })
        }
    }

    // ===== Adapter: 顶部店铺图片轮播 =====
    class HeaderPagerAdapter(private val urls: List<String>) : RecyclerView.Adapter<HeaderPagerAdapter.VH>() {
        class VH(val image: ImageView) : RecyclerView.ViewHolder(image)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH = VH(ImageView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(-1, -1)
            scaleType = ImageView.ScaleType.CENTER_CROP
        })

        override fun onBindViewHolder(holder: VH, position: Int) = holder.image.loadImage(urls[position])

        override fun getItemCount() = urls.size
    }

    // ===== Adapter: 分类 =====
    class CategoryAdapter(
        private val categories: List<CategoryVo>,
        private val onSelect: (Int) -> Unit
    ) : RecyclerView.Adapter<CategoryAdapter.VH>() {
        private var selected = 0
        fun select(pos: Int) {
            if (selected == pos) return
            val old = selected; selected = pos
            notifyItemChanged(old); notifyItemChanged(pos)
        }
        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
            val v = LayoutInflater.from(p.context).inflate(R.layout.item_category, p, false)
            return VH(v)
        }
        override fun onBindViewHolder(h: VH, pos: Int) = h.bind(pos)
        override fun getItemCount() = categories.size
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            private val tv: TextView = v.findViewById(R.id.categoryName)
            fun bind(pos: Int) {
                tv.text = categories[pos].name
                val active = pos == selected
                tv.setBackgroundColor(itemView.context.resources.getColor(if (active) R.color.brand_light else R.color.transparent, null))
                tv.setTextColor(itemView.context.resources.getColor(if (active) R.color.brand_dark else R.color.ink_700, null))
                tv.setTypeface(null, if (active) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
                tv.setPadding(8, 28, 8, 28)
                itemView.setOnClickListener { onSelect(pos); select(pos) }
            }
        }
    }

    // ===== Adapter: 商品（按分类分组，扁平化连续滚动） =====
    class ProductAdapter(
        private val categories: List<CategoryVo>,
        private val onAdd: (Long) -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val rows = mutableListOf<Row>()
        private val offsets = mutableListOf<Int>()
        init { rebuild() }
        private fun rebuild() {
            rows.clear(); offsets.clear()
            categories.forEach { cat ->
                offsets.add(rows.size)
                rows.add(Row.Header(cat.name))
                cat.products.forEach { rows.add(Row.Item(it)) }
            }
        }
        fun offsetOfCategory(categoryIndex: Int): Int =
            offsets.getOrNull(categoryIndex)?.coerceAtMost(maxOf(0, rows.size - 1)) ?: 0

        /** 首个可见行落在哪个分类区间：包含分类标题与其下所有商品行。 */
        fun categoryIndexAt(rowPos: Int): Int? {
            if (rows.isEmpty()) return null
            var result: Int? = null
            for (i in offsets.indices) {
                if (rowPos >= offsets[i]) result = i else break
            }
            return result ?: 0
        }
        override fun getItemViewType(pos: Int) = if (rows[pos] is Row.Header) 0 else 1
        override fun onCreateViewHolder(p: ViewGroup, t: Int): RecyclerView.ViewHolder {
            return if (t == 0) HeaderVH(LayoutInflater.from(p.context).inflate(R.layout.item_category_header, p, false))
            else ItemVH(LayoutInflater.from(p.context).inflate(R.layout.item_product, p, false), onAdd)
        }
        override fun onBindViewHolder(h: RecyclerView.ViewHolder, pos: Int) {
            when (val row = rows[pos]) {
                is Row.Header -> (h as HeaderVH).bind(row.name)
                is Row.Item -> (h as ItemVH).bind(row.product)
            }
        }
        override fun getItemCount() = rows.size
        sealed class Row { data class Header(val name: String) : Row(); data class Item(val product: ProductVo) : Row() }
        class HeaderVH(v: View) : RecyclerView.ViewHolder(v) {
            private val tv: TextView = v.findViewById(R.id.headerName)
            fun bind(name: String) { tv.text = name }
        }
        class ItemVH(v: View, private val onAdd: (Long) -> Unit) : RecyclerView.ViewHolder(v) {
            private val image: ImageView = v.findViewById(R.id.productImage)
            private val name: TextView = v.findViewById(R.id.productName)
            private val desc: TextView = v.findViewById(R.id.productDesc)
            private val price: TextView = v.findViewById(R.id.productPrice)
            private val btn: TextView = v.findViewById(R.id.btnAdd)
            fun bind(p: ProductVo) {
                image.loadImage(p.imageUrl)
                name.text = p.name
                desc.text = p.description ?: "月售 ${p.sales} · 评分 ${p.rating}"
                price.text = "￥${money(p.price)}"
                btn.setOnClickListener { onAdd(p.id) }
            }
        }
    }

    // ===== Adapter: 购物车明细 =====
    class CartAdapter(
        private val onMinus: (CartItemVo) -> Unit,
        private val onPlus: (CartItemVo) -> Unit,
        private val onRemove: (CartItemVo) -> Unit
    ) : RecyclerView.Adapter<CartAdapter.VH>() {
        private var items: List<CartItemVo> = emptyList()
        fun submit(list: List<CartItemVo>) { items = list; notifyDataSetChanged() }
        override fun onCreateViewHolder(p: ViewGroup, t: Int): VH {
            val v = LayoutInflater.from(p.context).inflate(R.layout.item_cart, p, false)
            return VH(v)
        }
        override fun onBindViewHolder(h: VH, pos: Int) = h.bind(items[pos])
        override fun getItemCount() = items.size
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            private val name: TextView = v.findViewById(R.id.cartItemName)
            private val price: TextView = v.findViewById(R.id.cartItemPrice)
            private val qty: TextView = v.findViewById(R.id.cartItemQty)
            private val minus: TextView = v.findViewById(R.id.btnMinus)
            private val plus: TextView = v.findViewById(R.id.btnPlus)
            private val remove: TextView = v.findViewById(R.id.btnRemove)
            fun bind(item: CartItemVo) {
                name.text = item.name
                price.text = "￥${money(item.subtotal)}"
                qty.text = item.quantity.toString()
                minus.setOnClickListener { onMinus(item) }
                plus.setOnClickListener { onPlus(item) }
                remove.setOnClickListener { onRemove(item) }
            }
        }
    }
}
