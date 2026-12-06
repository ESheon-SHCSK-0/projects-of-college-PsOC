package com.android.practice.food.feature.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.practice.food.R
import com.android.practice.food.core.ui.base.BaseActivity
import com.android.practice.food.core.util.RegionData
import com.android.practice.food.core.util.showConfirm
import com.android.practice.food.core.util.showRegionPicker
import com.android.practice.food.core.util.toast
import com.android.practice.food.data.model.AddressReq
import com.android.practice.food.data.model.AddressVo
import com.android.practice.food.data.repo.AddressRepository
import kotlinx.coroutines.launch

class AddressActivity : BaseActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var progress: ProgressBar
    private lateinit var adapter: AddressAdapter
    private var addresses: List<AddressVo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildView())
        load()
    }

    override fun onResume() {
        super.onResume()
        if (::recyclerView.isInitialized) load()
    }

    private fun buildView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(resources.getColor(R.color.page_background, null))
        }
        // 标题 + 返回 + 新增
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            setPadding(24, 24, 24, 16)
        }
        header.addView(TextView(this).apply {
            text = "‹ 返回"; textSize = 16f
            setTextColor(resources.getColor(R.color.black_80, null))
            setOnClickListener { finish() }
        })
        header.addView(TextView(this).apply {
            text = "地址管理"; textSize = 20f; setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        })
        header.addView(TextView(this).apply {
            text = "+ 新增"; textSize = 16f
            setTextColor(resources.getColor(R.color.primary_red, null))
            setOnClickListener { showEditor(null) }
        })
        root.addView(header)

        progress = ProgressBar(this).apply { isIndeterminate = true }
        root.addView(progress, LinearLayout.LayoutParams(-1, -2))

        recyclerView = RecyclerView(this).apply {
            layoutManager = LinearLayoutManager(this@AddressActivity)
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        adapter = AddressAdapter()
        recyclerView.adapter = adapter
        root.addView(recyclerView)

        emptyView = TextView(this).apply {
            text = "暂无地址，点击右上角新增"; textSize = 14f
            setTextColor(resources.getColor(R.color.black_50, null))
            gravity = android.view.Gravity.CENTER
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(emptyView)
        return root
    }

    private fun load() {
        lifecycleScope.launch {
            try {
                addresses = AddressRepository.list()
                adapter.submit(addresses)
                emptyView.visibility = if (addresses.isEmpty()) View.VISIBLE else View.GONE
                recyclerView.visibility = if (addresses.isEmpty()) View.GONE else View.VISIBLE
            } catch (e: Exception) {
                toast(e.message ?: "加载地址失败")
            } finally {
                progress.visibility = View.GONE
            }
        }
    }

    /** 新增或编辑地址弹窗 */
    private fun showEditor(existing: AddressVo?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 16)
        }
        val nameInput = EditText(this).apply { hint = "接收人姓名"; setText(existing?.receiverName ?: "") }
        val phoneInput = EditText(this).apply {
            hint = "手机号（11位）"; inputType = android.text.InputType.TYPE_CLASS_PHONE
            setText(existing?.phone ?: "")
        }
        var selectedRegion = existing?.region ?: RegionData.infer(existing?.detailAddress)
        val regionText = TextView(this).apply {
            text = selectedRegion ?: "未选择区域（可点击按钮滚轮选择）"
            textSize = 14f
            setTextColor(resources.getColor(R.color.black_60, null))
            setPadding(0, 8, 0, 4)
        }
        val regionButton = Button(this).apply {
            text = "滚轮选择省 / 市 / 区 / 镇"
            textSize = 14f
            setOnClickListener {
                showRegionPicker(selectedRegion) { region ->
                    selectedRegion = region
                    regionText.text = region
                }
            }
        }
        val detailInput = EditText(this).apply {
            hint = "详细地址（街道、门牌号等）"
            setText(existing?.detailAddress?.removePrefix(selectedRegion.orEmpty())?.trim() ?: "")
            minLines = 2
        }
        val defaultCheck = CheckBox(this).apply { text = "设为默认地址"; isChecked = existing?.isDefault ?: false }
        container.addView(nameInput); container.addView(phoneInput)
        container.addView(regionButton); container.addView(regionText)
        container.addView(detailInput); container.addView(defaultCheck)

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle(if (existing == null) "新增地址" else "编辑地址")
            .setView(container)
            .setNegativeButton("取消", null)
            .setPositiveButton("保存") { _, _ ->
                val name = nameInput.text.toString().trim()
                val phone = phoneInput.text.toString().trim()
                val detail = detailInput.text.toString().trim()
                if (name.isBlank()) { toast("请填写接收人姓名"); return@setPositiveButton }
                if (!phone.matches(Regex("^1[3-9]\\d{9}$"))) {
                    toast("手机号必须是 11 位中国大陆号码"); return@setPositiveButton
                }
                if (detail.isBlank()) { toast("请填写详细地址"); return@setPositiveButton }
                val fullAddress = if (selectedRegion.isNullOrBlank()) detail
                else listOf(selectedRegion!!, detail).filter { it.isNotBlank() }.joinToString(" ")
                val req = AddressReq(
                    receiverName = name,
                    phone = phone,
                    detailAddress = fullAddress,
                    region = selectedRegion,
                    isDefault = defaultCheck.isChecked
                )
                lifecycleScope.launch {
                    try {
                        if (existing == null) AddressRepository.add(req)
                        else AddressRepository.update(existing.id, req)
                        toast(if (existing == null) "新增成功" else "修改成功")
                        load()
                    } catch (e: Exception) {
                        toast(e.message ?: "保存失败")
                    }
                }
            }
            .show()
    }

    private fun onSetDefault(address: AddressVo) {
        lifecycleScope.launch {
            try {
                AddressRepository.setDefault(address.id)
                toast("已设为默认地址")
                load()
            } catch (e: Exception) {
                toast(e.message ?: "设置失败")
            }
        }
    }

    private fun onDelete(address: AddressVo) {
        showConfirm(this, "删除地址", "确定删除「${address.receiverName}」的地址吗？") {
            lifecycleScope.launch {
                try {
                    AddressRepository.delete(address.id)
                    toast("已删除")
                    load()
                } catch (e: Exception) {
                    toast(e.message ?: "删除失败")
                }
            }
        }
    }

    inner class AddressAdapter : RecyclerView.Adapter<AddressAdapter.VH>() {
        private val items = mutableListOf<AddressVo>()
        fun submit(list: List<AddressVo>) { items.clear(); items.addAll(list); notifyDataSetChanged() }
        override fun onCreateViewHolder(parent: ViewGroup, pos: Int): VH {
            val v = LinearLayout(parent.context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 28, 32, 28)
                layoutParams = RecyclerView.LayoutParams(-1, -2)
                background = resources.getDrawable(R.drawable.bg_rv_list_item, null)
            }
            return VH(v)
        }
        override fun onBindViewHolder(holder: VH, pos: Int) = holder.bind(items[pos])
        override fun getItemCount() = items.size

        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            private val root = v as LinearLayout
            fun bind(a: AddressVo) {
                root.removeAllViews()
                root.addView(TextView(root.context).apply {
                    text = "${a.receiverName}  ${a.phone}" + if (a.isDefault) "  【默认】" else ""
                    textSize = 17f; setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(resources.getColor(R.color.black_90, null))
                })
                root.addView(TextView(root.context).apply {
                    text = a.detailAddress; textSize = 14f
                    setTextColor(resources.getColor(R.color.black_50, null))
                    setPadding(0, 8, 0, 16)
                })
                val actions = LinearLayout(root.context).apply { orientation = LinearLayout.HORIZONTAL }
                if (!a.isDefault) {
                    actions.addView(TextView(root.context).apply {
                        text = "设为默认"; textSize = 14f
                        setTextColor(resources.getColor(R.color.primary_red, null))
                        setPadding(0, 8, 32, 8)
                        setOnClickListener { onSetDefault(a) }
                    })
                }
                actions.addView(TextView(root.context).apply {
                    text = "编辑"; textSize = 14f
                    setTextColor(resources.getColor(R.color.black_80, null))
                    setPadding(0, 8, 32, 8)
                    setOnClickListener { showEditor(a) }
                })
                actions.addView(TextView(root.context).apply {
                    text = "删除"; textSize = 14f
                    setTextColor(resources.getColor(R.color.primary_red, null))
                    setPadding(0, 8, 0, 8)
                    setOnClickListener { onDelete(a) }
                })
                root.addView(actions)
            }
        }
    }
}
