package com.android.practice.foodbus.core.util

import android.content.Context
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.TextView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** 省 / 市 / 区 / 镇 四级滚轮选择器：上一列变化时自动重置后面几列。 */
fun Context.showRegionPicker(current: String?, onPicked: (String) -> Unit) {
    val initial = RegionData.parse(current) ?: run {
        val p = RegionData.provinces[0]
        val c = RegionData.cities(p)[0]
        val d = RegionData.districts(p, c)[0]
        listOf(p, c, d, RegionData.towns(p, c, d)[0])
    }
    var province = initial[0]
    var city = initial[1]
    var district = initial[2]
    var town = initial[3]

    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(36, 20, 36, 8)
    }
    val hint = TextView(this).apply {
        text = "滚轮选择到镇/街道，详细地址请在下方单独填写"
        textSize = 13f
        setPadding(0, 0, 0, 10)
    }
    container.addView(hint)

    val pickers = arrayOfNulls<NumberPicker>(4)
    val labels = listOf("省", "市", "区", "镇")

    fun valuesAt(index: Int): List<String> = when (index) {
        0 -> RegionData.provinces
        1 -> RegionData.cities(province)
        2 -> RegionData.districts(province, city)
        else -> RegionData.towns(province, city, district)
    }

    fun configure(index: Int, selected: String) {
        val np = pickers[index] ?: return
        val values = valuesAt(index)
        np.displayedValues = null
        np.minValue = 0
        np.maxValue = (values.size - 1).coerceAtLeast(0)
        np.displayedValues = values.toTypedArray()
        np.wrapSelectorWheel = false
        np.value = values.indexOf(selected).coerceAtLeast(0)
    }

    labels.forEachIndexed { index, label ->
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        row.addView(TextView(this).apply {
            text = label
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(72, -2)
        })
        pickers[index] = NumberPicker(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, 150, 1f)
            setOnValueChangedListener { _, _, _ ->
                when (index) {
                    0 -> {
                        province = valuesAt(0)[value]
                        city = RegionData.cities(province).getOrNull(0).orEmpty()
                        district = RegionData.districts(province, city).getOrNull(0).orEmpty()
                        town = RegionData.towns(province, city, district).getOrNull(0).orEmpty()
                        configure(1, city); configure(2, district); configure(3, town)
                    }
                    1 -> {
                        city = valuesAt(1)[value]
                        district = RegionData.districts(province, city).getOrNull(0).orEmpty()
                        town = RegionData.towns(province, city, district).getOrNull(0).orEmpty()
                        configure(2, district); configure(3, town)
                    }
                    2 -> {
                        district = valuesAt(2)[value]
                        town = RegionData.towns(province, city, district).getOrNull(0).orEmpty()
                        configure(3, town)
                    }
                    else -> town = valuesAt(3)[value]
                }
            }
        }
        row.addView(pickers[index])
        container.addView(row)
        configure(index, initial[index])
    }

    MaterialAlertDialogBuilder(this)
        .setTitle("选择所在区域")
        .setView(container)
        .setNegativeButton("取消", null)
        .setPositiveButton("确定") { _, _ ->
            onPicked(listOf(province, city, district, town).joinToString(" "))
        }
        .show()
}
