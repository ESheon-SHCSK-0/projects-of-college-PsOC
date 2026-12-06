package com.android.practice.foodbus.feature.store

import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import coil.load
import com.android.practice.foodbus.BuildConfig
import com.android.practice.foodbus.R
import com.android.practice.foodbus.core.network.NetworkClient
import com.android.practice.foodbus.core.network.StoreReq
import com.android.practice.foodbus.core.network.unwrap
import com.android.practice.foodbus.core.util.RegionData
import com.android.practice.foodbus.core.util.showRegionPicker
import com.android.practice.foodbus.core.util.toast
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class StoreEditActivity : AppCompatActivity() {

    private sealed class ImageItem {
        data class Local(val uri: Uri) : ImageItem()
        data class Remote(val url: String) : ImageItem()
    }

    private var storeId: Long = -1L
    private var selectedRegion: String? = null
    private var pendingPhotoUri: Uri? = null
    private val images = mutableListOf<ImageItem>()

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            pendingPhotoUri?.let { images.add(ImageItem.Local(it)) }
            renderImages()
        }
    }
    private val pickImages = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(9)) { uris ->
        if (uris.isNotEmpty()) {
            images.addAll(uris.map { ImageItem.Local(it) })
            renderImages()
            toast("已选择 ${uris.size} 张图片")
        }
    }
    private val requestCamera = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) openCamera() else toast("需要相机权限才能拍照")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_store_edit)
        storeId = intent.getLongExtra("storeId", -1L)

        findViewById<TextView>(R.id.tvTitle).text = if (storeId > 0) "编辑店铺" else "创建店铺"
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnSave).setOnClickListener { save() }
        findViewById<Button>(R.id.btnPickRegion).setOnClickListener {
            showRegionPicker(selectedRegion) { region ->
                selectedRegion = region
                findViewById<TextView>(R.id.tvRegion).text = region
            }
        }
        findViewById<Button>(R.id.btnTakePhoto).setOnClickListener {
            requestCamera.launch(android.Manifest.permission.CAMERA)
        }
        findViewById<Button>(R.id.btnPickImages).setOnClickListener {
            pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        if (storeId > 0) loadDetail()
    }

    private fun loadDetail() {
        lifecycleScope.launch {
            try {
                val store = unwrap { NetworkClient.api.storeDetail(storeId) }
                text(R.id.etName).setText(store.name)
                text(R.id.etManager).setText(store.manager ?: "")
                text(R.id.etLicense).setText(store.licenseNo ?: "")
                text(R.id.etDesc).setText(store.description ?: "")
                text(R.id.etAddress).setText(store.address?.removePrefix(store.region.orEmpty())?.trim() ?: "")
                text(R.id.etAddressImage).setText(store.addressImageUrl ?: "")
                text(R.id.etPhone).setText(store.contactPhone ?: "")
                text(R.id.etHours).setText(store.businessHours ?: "")
                selectedRegion = store.region ?: RegionData.infer(store.address)
                findViewById<TextView>(R.id.tvRegion).text = selectedRegion ?: "未选择"
                images.clear()
                images.addAll(store.images.map { ImageItem.Remote(it) })
                renderImages()
            } catch (e: Exception) {
                toast(e.message ?: "加载店铺失败")
            }
        }
    }

    private fun renderImages() {
        val container = findViewById<LinearLayout>(R.id.imageContainer)
        container.removeAllViews()
        images.forEachIndexed { index, item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 6, 0, 6)
            }
            row.addView(TextView(this).apply {
                text = "${index + 1}"
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(36, -2)
            })
            val thumb = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(96, 96)
                scaleType = ImageView.ScaleType.CENTER_CROP
                when (item) {
                    is ImageItem.Local -> load(item.uri)
                    is ImageItem.Remote -> load(resolveUrl(item.url))
                }
            }
            row.addView(thumb)
            val controls = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
            }
            if (index > 0) controls.addView(smallButton("↑") { move(index, index - 1) })
            if (index < images.lastIndex) controls.addView(smallButton("↓") { move(index, index + 1) })
            controls.addView(smallButton("删除") { images.removeAt(index); renderImages() })
            row.addView(controls)
            container.addView(row)
        }
        findViewById<TextView>(R.id.tvImageHint).text =
            if (images.isEmpty()) "尚未选择图片；第 1 张将作为点餐端店铺头像"
            else "共 ${images.size} 张：第 1 张作头像，其余在点餐页顶部轮播"
    }

    private fun smallButton(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        textSize = 12f
        layoutParams = LinearLayout.LayoutParams(-2, 44)
        setOnClickListener { onClick() }
    }

    private fun move(from: Int, to: Int) {
        val item = images.removeAt(from)
        images.add(to, item)
        renderImages()
    }

    private fun openCamera() {
        val file = File(cacheDir, "camera_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        pendingPhotoUri = uri
        takePhoto.launch(uri)
    }

    private fun resolveUrl(url: String): String =
        if (url.startsWith("/uploads/")) BuildConfig.API_BASE_URL.trimEnd('/') + url else url

    private suspend fun uploadImage(uri: Uri): String {
        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("读取图片失败")
        val mime = contentResolver.getType(uri)?.takeIf { it.startsWith("image/") } ?: "image/jpeg"
        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
        val part = MultipartBody.Part.createFormData("file", "photo.jpg", body)
        return unwrap { NetworkClient.api.upload(part) }.url
    }

    private fun save() {
        val name = text(R.id.etName).text.toString().trim()
        val manager = text(R.id.etManager).text.toString().trim()
        val phone = text(R.id.etPhone).text.toString().trim().ifEmpty { null }
        if (name.isEmpty()) { toast("店铺名称不能为空"); return }
        if (manager.isEmpty()) { toast("负责人不能为空"); return }
        if (phone != null && !phone.matches(Regex("^1[3-9]\\d{9}$"))) { toast("联系电话必须为 11 位"); return }

        val detail = text(R.id.etAddress).text.toString().trim()
        val fullAddress = if (selectedRegion.isNullOrBlank()) detail.ifEmpty { null }
        else listOf(selectedRegion!!, detail).filter { it.isNotBlank() }.joinToString(" ")

        lifecycleScope.launch {
            try {
                val urls = mutableListOf<String>()
                for (item in images) {
                    urls.add(when (item) {
                        is ImageItem.Remote -> item.url
                        is ImageItem.Local -> uploadImage(item.uri)
                    })
                }
                val req = StoreReq(
                    name = name,
                    manager = manager,
                    licenseNo = text(R.id.etLicense).text.toString().trim().ifEmpty { null },
                    description = text(R.id.etDesc).text.toString().trim().ifEmpty { null },
                    address = fullAddress,
                    region = selectedRegion,
                    images = urls,
                    contactPhone = phone,
                    businessHours = text(R.id.etHours).text.toString().trim().ifEmpty { null },
                    addressImageUrl = text(R.id.etAddressImage).text.toString().trim().ifEmpty { null }
                )
                if (storeId > 0) unwrap { NetworkClient.api.updateStore(storeId, req) }
                else unwrap { NetworkClient.api.createStore(req) }
                toast(if (storeId > 0) "店铺资料已更新" else "店铺创建成功")
                finish()
            } catch (e: Exception) {
                toast(e.message ?: "保存失败")
            }
        }
    }

    private fun text(id: Int): EditText = findViewById(id)
}
