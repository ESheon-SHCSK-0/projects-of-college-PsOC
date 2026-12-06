package com.android.practice.food.feature.store

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseFragment
import com.android.practice.food.core.util.RegionData
import com.android.practice.food.core.util.loadImage
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.model.AddressVo
import com.android.practice.food.data.model.StoreVo
import com.android.practice.food.data.repo.AddressRepository
import com.android.practice.food.data.repo.CatalogRepository
import kotlinx.coroutines.launch
import java.util.Locale

class StoreListFragment : BaseFragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var progress: ProgressBar
    private lateinit var emptyView: TextView
    private lateinit var locationButton: TextView
    private lateinit var adapter: StoreAdapter
    private var stores: List<StoreVo> = emptyList()
    /** 当前定位区域；null 表示展示全部店铺。 */
    private var activeRegion: String? = null
    private val locationHandler = Handler(Looper.getMainLooper())

    private val requestLocation = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) locateBySystem() else toast("需要定位权限才能使用系统定位")
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val root = inflater.inflate(R.layout.fragment_simple_list, container, false)
        recyclerView = root.findViewById(R.id.recyclerView)
        progress = root.findViewById(R.id.progressBar)
        emptyView = root.findViewById(R.id.emptyView)
        locationButton = root.findViewById<TextView>(R.id.btnLocation).apply {
            visibility = View.VISIBLE
            setOnClickListener { showLocationMenu() }
        }
        adapter = StoreAdapter { store ->
            startActivity(Intent(requireContext(), StoreDetailActivity::class.java).apply {
                putExtra("storeId", store.id)
                putExtra("storeName", store.name)
            })
        }
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
        root.findViewById<TextView>(R.id.titleText).text = getString(R.string.title_store_list)
        load()
        return root
    }

    fun refresh() = load()

    private fun load() {
        progress.visibility = View.VISIBLE
        emptyView.visibility = View.GONE
        lifecycleScope.launch {
            try {
                stores = CatalogRepository.stores()
                applyFilter()
                progress.visibility = View.GONE
            } catch (e: Exception) {
                progress.visibility = View.GONE
                emptyView.visibility = View.VISIBLE
                emptyView.text = e.message ?: getString(R.string.message_empty_store_list)
            }
        }
    }

    private fun applyFilter() {
        val region = activeRegion
        val visible = if (region.isNullOrBlank()) stores else stores.filter { store ->
            sameArea(store.region ?: RegionData.infer(store.address), region)
        }
        adapter.submit(visible)
        emptyView.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
        if (visible.isEmpty() && !region.isNullOrBlank()) {
            emptyView.text = "当前定位区域暂无商铺，可切换为“显示全部店铺”"
        }
    }

    /** 区域逐级比较：省/市/区/镇只要前缀一致即认为属于同一区域。 */
    private fun sameArea(a: String?, b: String?): Boolean {
        val left = RegionData.parse(a) ?: return false
        val right = RegionData.parse(b) ?: return false
        val count = minOf(left.size, right.size)
        if (count == 0) return false
        return (0 until count).all { left[it] == right[it] }
    }

    private fun showLocationMenu() {
        val options = arrayOf("使用系统定位", "选择收货地址作为定位", "显示全部店铺")
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("选择定位方式")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> locateBySystem()
                    1 -> pickAddressLocation()
                    else -> {
                        activeRegion = null
                        updateLocationLabel()
                        applyFilter()
                    }
                }
            }
            .show()
    }

    private fun updateLocationLabel() {
        locationButton.text = if (activeRegion.isNullOrBlank())
            "定位" else RegionData.shortLabel(activeRegion)
    }

    private fun pickAddressLocation() {
        lifecycleScope.launch {
            try {
                val list = AddressRepository.list()
                if (list.isEmpty()) {
                    toast("暂无收货地址，请先到“我的 - 地址管理”新增")
                    return@launch
                }
                val labels = list.map { "${it.receiverName}  ${it.detailAddress}" }.toTypedArray()
                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                    .setTitle("选择收货地址作为定位")
                    .setSingleChoiceItems(labels, -1) { dialog, which ->
                        val address: AddressVo = list[which]
                        activeRegion = address.region ?: RegionData.infer(address.detailAddress)
                        dialog.dismiss()
                        updateLocationLabel()
                        applyFilter()
                        if (activeRegion.isNullOrBlank()) toast("该地址未识别区域，展示全部店铺")
                        else toast("已按 ${RegionData.shortLabel(activeRegion)} 匹配商铺")
                    }
                    .show()
            } catch (e: Exception) {
                toast(e.message ?: "读取地址失败")
            }
        }
    }

    private fun locateBySystem() {
        val permissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        val granted = permissions.any {
            ContextCompat.checkSelfPermission(requireContext(), it) == PackageManager.PERMISSION_GRANTED
        }
        if (!granted) {
            requestLocation.launch(permissions)
            return
        }
        doSystemLocate()
    }

    private fun doSystemLocate() {
        val manager = requireContext().getSystemService(Context.LOCATION_SERVICE) as LocationManager
        var location: Location? = null
        for (provider in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
            try {
                location = manager.getLastKnownLocation(provider)
                if (location != null) break
            } catch (_: SecurityException) {
            }
        }
        if (location != null) {
            resolveRegion(location)
            return
        }
        toast("正在获取当前位置…")
        var done = false
        val listener = object : LocationListener {
            override fun onLocationChanged(found: Location) {
                if (done) return
                done = true
                manager.removeUpdates(this)
                resolveRegion(found)
            }

            @Deprecated("Deprecated by Android")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        try {
            manager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0L, 0f, listener, Looper.getMainLooper())
            locationHandler.postDelayed({
                if (!done) {
                    done = true
                    manager.removeUpdates(listener)
                    requireActivity().runOnUiThread { toast("定位超时，请检查位置服务") }
                }
            }, 10000)
        } catch (e: Exception) {
            toast("无法定位：${e.message}")
        }
    }

    private fun resolveRegion(location: Location) {
        val geocoder = Geocoder(requireContext(), Locale.CHINA)
        try {
            geocoder.getFromLocation(location.latitude, location.longitude, 1) { results ->
                requireActivity().runOnUiThread {
                    val text = results.firstOrNull()?.let { address ->
                        listOfNotNull(address.adminArea, address.subAdminArea, address.locality, address.getAddressLine(0))
                            .joinToString(" ")
                    }
                    val region = RegionData.infer(text)
                    if (region == null) {
                        toast("已定位，但未匹配区域，展示全部店铺")
                    } else {
                        activeRegion = region
                        updateLocationLabel()
                        applyFilter()
                        toast("已定位到 $region")
                    }
                }
            }
        } catch (e: Exception) {
            toast("地址解析失败：${e.message}")
        }
    }

    class StoreAdapter(private val onClick: (StoreVo) -> Unit) : RecyclerView.Adapter<StoreAdapter.VH>() {
        private var items: List<StoreVo> = emptyList()
        fun submit(list: List<StoreVo>) { items = list; notifyDataSetChanged() }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_store, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])
        override fun getItemCount() = items.size

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            private val image: ImageView = view.findViewById(R.id.storeImage)
            private val imageTag: TextView = view.findViewById(R.id.storeImageTag)
            private val name: TextView = view.findViewById(R.id.storeName)
            private val distance: TextView = view.findViewById(R.id.storeDistance)
            private val status: TextView = view.findViewById(R.id.storeStatus)
            private val desc: TextView = view.findViewById(R.id.storeDesc)

            fun bind(s: StoreVo) {
                val firstImage = s.images.firstOrNull { it.isNotBlank() }?.trim()
                val logo = s.logoUrl?.takeIf { it.isNotBlank() }
                val addressImage = s.addressImageUrl?.takeIf { it.isNotBlank() }
                image.loadImage(firstImage ?: logo ?: addressImage ?: s.imageUrl)
                imageTag.text = when {
                    firstImage != null -> "店铺相册"
                    logo != null -> "商标"
                    addressImage != null -> "地址图片"
                    else -> "门店"
                }
                name.text = s.name.ifBlank { itemView.context.getString(R.string.placeholder_empty_store_name) }
                distance.text = "负责人 ${s.manager?.takeIf { it.isNotBlank() } ?: "暂无"}"
                val open = s.openStatus == "open"
                status.text = if (open) "营业中" else "已打烊"
                status.setTextColor(itemView.context.resources.getColor(if (open) R.color.primary_red else R.color.black_50, null))
                desc.text = s.address?.takeIf { it.isNotBlank() } ?: s.description ?: "欢迎光临"
                itemView.setOnClickListener { onClick(s) }
            }
        }
    }
}
