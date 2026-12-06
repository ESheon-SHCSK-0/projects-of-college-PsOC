package com.android.practice.foodbus.core.util

/**
 * 省 / 市 / 区 / 镇（街道）四级区域数据，供滚轮选取与系统定位反查使用。
 * 数据为课程演示用的精简地址库，可按需要继续扩充。
 */
object RegionData {

    private val data = linkedMapOf(
        "广东省" to linkedMapOf(
            "深圳市" to linkedMapOf(
                "南山区" to listOf("粤海街道", "沙河街道", "蛇口街道", "西丽街道", "招商街道"),
                "福田区" to listOf("园岭街道", "南园街道", "福田街道", "沙头街道"),
                "宝安区" to listOf("新安街道", "西乡街道", "福永街道", "沙井街道"),
                "罗湖区" to listOf("桂园街道", "黄贝街道", "笋岗街道")
            ),
            "广州市" to linkedMapOf(
                "天河区" to listOf("天河南街道", "石牌街道", "珠江新城街道", "员村街道"),
                "越秀区" to listOf("北京街道", "东山街道", "流花街道"),
                "海珠区" to listOf("赤岗街道", "新港街道", "江南中街道")
            ),
            "东莞市" to linkedMapOf(
                "莞城区" to listOf("莞城街道", "东城街道", "南城街道"),
                "长安镇" to listOf("长安镇", "新民村", "乌沙村")
            )
        ),
        "浙江省" to linkedMapOf(
            "杭州市" to linkedMapOf(
                "西湖区" to listOf("文三路街道", "翠苑街道", "转塘街道", "留下街道"),
                "滨江区" to listOf("长河街道", "西兴街道", "浦沿街道"),
                "拱墅区" to listOf("湖墅街道", "小河街道", "祥符街道")
            ),
            "宁波市" to linkedMapOf(
                "海曙区" to listOf("南门街道", "月湖街道", "西门街道"),
                "鄞州区" to listOf("白鹤街道", "百丈街道", "中河街道")
            )
        ),
        "江苏省" to linkedMapOf(
            "南京市" to linkedMapOf(
                "玄武区" to listOf("新街口街道", "孝陵卫街道", "锁金村街道"),
                "鼓楼区" to listOf("湖南路街道", "华侨路街道", "中央门街道")
            ),
            "苏州市" to linkedMapOf(
                "姑苏区" to listOf("观前街道", "平江街道", "沧浪新城"),
                "工业园区" to listOf("湖东街道", "湖西街道", "斜塘街道")
            )
        ),
        "北京市" to linkedMapOf(
            "市辖区" to linkedMapOf(
                "朝阳区" to listOf("三里屯街道", "望京街道", "建国门街道"),
                "海淀区" to listOf("中关村街道", "五道口街道", "学院路街道"),
                "东城区" to listOf("东华门街道", "景山街道")
            )
        ),
        "上海市" to linkedMapOf(
            "市辖区" to linkedMapOf(
                "浦东新区" to listOf("陆家嘴街道", "张江镇", "金桥镇"),
                "徐汇区" to listOf("徐家汇街道", "衡山路街道", "田林街道"),
                "黄浦区" to listOf("南京东路街道", "淮海中路街道")
            )
        ),
        "四川省" to linkedMapOf(
            "成都市" to linkedMapOf(
                "武侯区" to listOf("玉林街道", "跳伞塔街道", "浆洗街街道"),
                "锦江区" to listOf("春熙路街道", "书院街街道", "三圣街道")
            )
        ),
        "福建省" to linkedMapOf(
            "厦门市" to linkedMapOf(
                "思明区" to listOf("中华街道", "厦港街道", "莲前街道"),
                "湖里区" to listOf("金山街道", "湖里街道", "殿前街道")
            )
        )
    )

    val provinces: List<String> get() = data.keys.toList()
    fun cities(province: String): List<String> = data[province]?.keys?.toList().orEmpty()
    fun districts(province: String, city: String): List<String> = data[province]?.get(city)?.keys?.toList().orEmpty()
    fun towns(province: String, city: String, district: String): List<String> =
        data[province]?.get(city)?.get(district).orEmpty()

    /** 从完整地址 / 地理编码结果中匹配省市区镇，匹配不到返回 null。 */
    fun infer(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val province = provinces.firstOrNull { matches(text, it) } ?: return null
        val cityList = cities(province)
        // 直辖市只有"市辖区"一项，文本里通常不会出现该词，直接选中
        val city = cityList.firstOrNull { matches(text, it) } ?: cityList.singleOrNull() ?: return null
        val district = districts(province, city).firstOrNull { matches(text, it) } ?: return null
        val town = towns(province, city, district).firstOrNull { matches(text, it) } ?: return null
        return join(province, city, district, town)
    }

    /** 解析已保存的区域字符串，兼容 "省 市 区 镇" 与从地址文本反查。 */
    fun parse(region: String?): List<String>? {
        if (region.isNullOrBlank()) return null
        val parts = region.split(Regex("[\\s,，/]+")).filter { it.isNotBlank() }
        if (parts.size >= 4 && parts[0] in provinces && parts[1] in cities(parts[0]) &&
            parts[2] in districts(parts[0], parts[1]) && parts[3] in towns(parts[0], parts[1], parts[2])
        ) return parts.take(4)
        return infer(region)?.split(' ')
    }

    fun shortLabel(region: String?): String {
        val parts = parse(region) ?: return "定位"
        return parts.takeLast(2).joinToString("")
    }

    private fun join(vararg parts: String) = parts.joinToString(" ")

    private fun matches(text: String, name: String): Boolean {
        if (text.contains(name)) return true
        val short = name.removeSuffix("省").removeSuffix("市").removeSuffix("自治区")
        return short.length >= 2 && text.contains(short)
    }
}
