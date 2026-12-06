# app-food · 薄荷清新设计系统

> 更新日期：2026-12-06　｜　风格目标：清新、轻松、便捷

## 1. 设计理念

从「快餐红 + 纯白 + 灰边框」的传统外卖风，转为「薄荷青 + 米白 + 圆角卡片」的轻盈风格。核心手法：

- **一处定义、全局生效**：所有颜色走 `res/values/colors.xml` 语义令牌，Kotlin/XML 统一引用，换肤只改令牌文件。
- **留白先于装饰**：用间距和圆角建立层级，减少生硬边框。
- **双色分工**：薄荷青负责「品牌/信任/营业」，暖橙红只留给「价格」，两者互补不冲突。

## 2. 色彩令牌（colors.xml）

| 令牌 | 色值 | 用途 |
|---|---|---|
| `brand` | `#0E9C84` | 主色：按钮填充、图标、进度、选中指示条 |
| `brand_dark` | `#0A7D69` | 深主色：文字、链接、选中文字（白底对比 ≥4.5:1，WCAG AA）|
| `brand_light` | `#E4F5F0` | 浅主色：选中态背景、胶囊底、标签底 |
| `brand_lighter` | `#F3FBF8` | 极浅主色：分区背景 |
| `page_background` | `#F5F9F7` | 页面底色（米白偏青）|
| `surface_card` | `#FFFFFF` | 卡片表面 |
| `divider` | `#E7EFEC` | 分隔线、描边 |
| `ink_900` | `#1C2B28` | 主文字（深墨青灰，比纯黑柔和）|
| `ink_700` | `#465B56` | 次要文字 |
| `ink_500` | `#798C87` | 辅助文字、未选中态 |
| `ink_300` | `#A9B8B4` | 占位提示、禁用 |
| `red_price` | `#E8603C` | 价格暖珊瑚（与薄荷互补，保留食欲感）|
| `product_label` | `#E8913C` | 标签暖橙 |
| `error`/`warning`/`success` | `#D94A4A`/`#E8913C`/`#0E9C84` | 语义状态色 |

兼容说明：旧令牌 `primary_red`→`brand`、`primary_red_light`→`brand_light`、`black_x` 系列→深墨青灰透明度，代码无需改动即可换肤。

## 3. 间距与圆角（dimens.xml）

- 间距刻度（4pt 基准）：`space_xs`=4 / `space_sm`=8 / `space_md`=12 / `space_lg`=16 / `space_xl`=24 / `space_xxl`=32 dp
- 圆角刻度：`radius_sm`=8 / `radius_md`=12 / `radius_lg`=16 / `radius_xl`=22 / `radius_pill`=999 dp
- 卡片内边距 `card_padding`=16dp

## 4. 关键组件规范

- **主按钮**：薄荷实心 + 12dp 圆角，按压变 `brand_dark`，禁用态 `ink_300`
- **输入框**：白底 + 1dp `divider` 描边 + 12dp 圆角，聚焦时 1.5dp 薄荷描边
- **卡片/列表项**：白底 + 16dp 圆角 + 1dp `divider` 描边 + 16dp 内边距
- **图片**：12dp 圆角（`clipToOutline`）
- **Tab 栏**：白底 + 选中项薄荷指示条（3dp），单色矢量图标（selected/normal selector）
- **购物车栏**：白底，价格为暖橙红，结算按钮为薄荷胶囊
- **营业状态**：薄荷青文字，符合「营业=绿」直觉

## 5. 改动文件清单

**资源**：`values/{colors,themes,styles,dimens}.xml`；`drawable/` 下按钮、输入框、卡片、徽章、圆形按钮、Tab/购物车图标等 20+ 文件；`layout/` 下店铺项、商品项、分类项、购物车项、订单项等布局。

**代码**：`MainActivity`（矢量 Tab 图标 + 选中态）、`StoreDetailActivity`（购物车栏、Tab 指示条、分类选中、详情卡片化）、`StoreListFragment`（定位胶囊按钮）。

## 6. 维护建议

- 新增页面一律使用语义令牌，禁止硬编码 `#RRGGBB`。
- emoji 图标不受 tint 控制（如原 🍽📋👤），需要精确配色时改用 `res/drawable` 单色 vector + selector。
- 本套令牌已同步到 app-bus（商家端，2026-12-06）：
  - `values/{colors,themes,dimens}.xml` 采用同一套薄荷令牌；旧 `primary_orange`→`brand`、`danger_red`→`error`、`text_gray`→`ink_700` 等别名保证历史代码零回归。
  - 组件：`bg_button`（薄荷实心/按压深薄荷/禁用灰）、`bg_input`（聚焦薄荷描边）、`bg_card`（白底 16dp 圆角+divider 描边）、`bg_rv_list_item`（按压薄荷浅底）。
  - Tab：emoji 改为单色矢量 selector —— 店铺（新增 `ic_tab_store*`）、订单/主页复用 app-food 的 `ic_tab_order*`/`ic_tab_personal*`；选中态 `brand_dark` + Bold。
  - 页面：三个主 Tab 标题栏改白底 + `ink_900` 文字；9 个 XML 布局中硬编码橙色/灰色全部改为语义令牌；商品价格用 `red_price` 暖珊瑚。
  - 真机验收：店铺/订单/主页/详情/编辑页均通过；APK 输出 `D:/Android-studio/food-bus/app/build/outputs/apk/debug/app-bus.apk`。
