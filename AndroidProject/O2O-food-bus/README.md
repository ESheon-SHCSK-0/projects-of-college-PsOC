# Food 点餐 APP — 全栈应用交付总览（最新版）

> 依据课程页面 `https://android.sziit.top/chapters/03-ordering-app/unit-01-project-introduction/task-01-project-overview/` 的项目概括实现的完整全栈应用。
> 本文档汇总了根目录 README、`food-server/README.md`、`food-bus-sever/README.md`、`deploy/README-部署说明.md` 的全部内容，并更新到最新状态（云端部署 / 薄荷 UI / 主页重构 / 手机号验证码体系）。
> 项目概览请见 `项目介绍.md`；全部问题与解决方案请见 `项目问题总结-全栈复盘.md`。

## 一、项目组成

| 组件 | 位置 | 技术 | 端口 |
|---|---|---|---|
| 点餐后端 | `D:/WorkBuddy/WorkBuddySave/2026-11-23-16-27-26/food-server` | Spring Boot 3.4 + Kotlin + SQLite/MySQL + JWT | 8080 |
| 商家后端 | `D:/WorkBuddy/WorkBuddySave/2026-11-23-16-27-26/food-bus-sever` | Spring Boot 3.4 + Kotlin + SQLite/MySQL + JWT | 8081 |
| 点餐端 APP | `D:/Android-studio/food-teach` | Kotlin + View/DataBinding + Retrofit + 协程 | — |
| 商家端 APP | `D:/Android-studio/food-bus` | Kotlin + View/DataBinding + Retrofit + 协程 | — |
| 数据库 | 本地 `food-bus-sever/data/food.db`；云端 RDS MySQL `food` 库 | 两个后端共用同一份业务数据 | — |
| 图片存储 | 本地 `food-bus-sever/data/uploads`；云端阿里云 OSS | 两端共用 | — |

两个后端共用同一份数据库：商家新增/删除店铺或商品 → 点餐端立即可见/隐藏，历史订单保留。

### 访问地址与测试账号

**当前为公网部署，任意安卓设备、任何网络均可访问：**

| APP | 地址 | 账号 | 密码 |
|---|---|---|---|
| app-food（点餐端） | `http://223.4.205.73:8080/` | `devtest` | `123456` |
| app-food（短信注册账号） | 同上 | `19174214327` | `123456789` |
| app-bus（商家端） | `http://223.4.205.73:8081/` | `SHCSKBUS` | `123456789` |

> 历史调试地址：模拟器 `http://10.0.2.2:8080/`、局域网真机 `http://192.168.31.144:8080/`。切换地址后必须重新构建 APK。
> 云端 JWT 密钥与本地不同，从本地切到云端时旧 token 全部失效，需先「切换账号」清 token 再重新登录。

## 二、已实现功能（对照课程要求）

| 课程功能 | 实现情况 |
|---|---|
| 账号注册 / 登录 / 退出 | ✅ 统一手机号验证码注册；BCrypt 哈希；JWT 令牌 |
| 个人中心：查看修改头像/用户名、绑定手机号 | ✅ 个人信息页展示用户名与绑定手机号，各有修改入口；换绑需双验证码 |
| 优惠券 / 地址管理 / 关于入口 | ✅ 完整实现，主页右上角菜单收纳 |
| 门店列表（商标/地址图片、名称、负责人、营业状态） | ✅ 5 家在售店铺 + 商家端建店同步 |
| 店铺菜单/详细页 | ✅ 顶部图片与透明返回、菜单/详细平滑切换、地址/负责人/联系方式/经营许可 |
| 商品按分类展示 + 分类联动 | ✅ 商家端可管理分组；连续滚动自动高亮左侧分类 |
| 商家多图相册 | ✅ 拍照/图库多选，首图作店铺头像，其余在点餐页顶部轮播 |
| 省市区镇滚轮地址 | ✅ 两级 APP 均可滚轮选择到镇/街道，展示完整地址 |
| 点餐页定位筛选 | ✅ 系统定位或选择收货地址作为定位，按区域匹配商铺 |
| 购物车：件数/金额/增减/清空 | ✅ 明细面板完整交互 |
| 创建订单、订单列表与详情 | ✅ 事务下单、状态管理、优惠券抵扣快照 |
| 待支付倒计时 | ✅ 15 分钟演示倒计时，超时自动取消 |
| 支付方式选择（微信/支付宝/银联） | ✅ 弹窗选择，未选提示，取消关闭 |
| 支付后重新读取订单状态 | ✅ 支付成功后刷新详情页 |
| 订单回收站与批量删除 | ✅ 软删除保留 15 天，可恢复/彻底删除；待支付不可勾选 |
| 商家端底部导航 | ✅ 店铺 / 订单 / 主页；营业状态卡片切换 |
| UI 设计系统 | ✅ 薄荷青 + 米白 + 圆角卡片，两端统一；主页背景图与视差 |

## 三、验证结果

- 后端编译：`./gradlew compileKotlin` / `bootJar` 通过
- 冒烟测试（Python 脚本，均全通过）：
  - `smoke_test.py` — 21/21（注册/登录/令牌/门店/购物车/下单/支付/鉴权）
  - `smoke_test_coupon_address.py` — 18/18（优惠券抽取、地址增删与默认）
  - `smoke_test_order_recycle.py` — 18/18（取消、回收站、恢复、批量删除、优惠券快照）
  - `smoke_test_merchant.py` — 15/15（商户注册、建店、商品、店铺同步）
- Android 编译：jbr（JDK 25）+ Gradle 9.7，两端 `:app:assembleDebug` 均 BUILD SUCCESSFUL
- 真机调试（小米 nabu `29c054b8`）：两端登录、店铺、菜单、购物车、下单支付、订单、优惠券、地址、定位、商家建店/商品/分组/上传/OSS 全链路通过
- 云端验证：公网短信真实下发、两端登录、店铺/个人资料接口、图片 OSS URL、验证码写入 RDS 全部通过

## 四、启动方式

### 4.1 本地启动后端

```bash
# 点餐后端 8080
cd food-server
export JWT_SECRET="your-strong-random-secret-at-least-32-chars"
./start.sh          # Windows: start.bat

# 商家后端 8081（另开终端）
cd food-bus-sever
./start.sh          # Windows: start.bat
```

健康检查：`GET http://localhost:8080/api/health`、`GET http://localhost:8081/api/health`

> **必须注意**：`java -jar` 启动必须在各自项目目录内执行（相对路径 `data/food.db` 以 cwd 解析），否则会误建空库。8080 用 `FOOD_DB_PATH=../food-bus-sever/data/food.db`，8081 用 `FOOD_DB_PATH=data/food.db`。
> 两个后端首次启动时，先启动 8080 再启动 8081，避免并发执行迁移。

### 4.2 Android 客户端

用 Android Studio 打开 `D:/Android-studio/food-teach`（点餐端）或 `D:/Android-studio/food-bus`（商家端）。

- 编译环境：必须用 Android Studio 自带 jbr（JDK 25，`D:/Android-studio/Download/jbr`）+ Gradle 9.7
- 编译命令：`JAVA_HOME="D:/Android-studio/Download/jbr" ./gradlew :app:assembleDebug --no-daemon`
- `app/build.gradle.kts` 中 `API_BASE_URL`：
  - 模拟器：`http://10.0.2.2:8080/`
  - 真机（同 WiFi）：`http://<电脑局域网IP>:8080/`
  - 公网（当前）：`http://223.4.205.73:8080/`（商家端为 `8081/`）
- APP Manifest 已设 `usesCleartextTraffic=true`，targetSdk 36 下明文 HTTP 可用

APK 产物：
- `D:/Android-studio/food-teach/app/build/outputs/apk/debug/app-food.apk`
- `D:/Android-studio/food-bus/app/build/outputs/apk/debug/app-bus.apk`

## 五、点餐后端 API（food-server，8080）

统一响应：`{"code":0,"message":"ok","data":...,"traceId":"..."}`，失败时 `code` 为业务错误码。
鉴权方式：请求头 `Authorization: Bearer <accessToken>`；401 时客户端用 refreshToken 自动刷新重试。

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | `/api/auth/register` | ~~用户名密码注册~~ **已停用**，返回「请使用手机号验证码注册」 | 否 |
| POST | `/api/auth/login` | 用户名密码登录，返回 access/refresh Token | 否 |
| POST | `/api/auth/refresh` | 刷新 Token（轮换） | 否 |
| POST | `/api/auth/logout` | 登出并撤销 refresh Token | 否 |
| POST | `/api/auth/sms/send` | 发送短信验证码 | 否 |
| POST | `/api/auth/register-by-sms` | 手机号验证码注册 | 否 |
| POST | `/api/auth/login-by-sms` | 手机号验证码登录 | 否 |
| GET | `/api/user/profile` | 获取当前用户资料 | 是 |
| PUT | `/api/user/profile` | 修改 `{nickname,avatar,gender}`（**手机号不可改**，须走换绑接口） | 是 |
| POST | `/api/user/password` | 修改密码 | 是 |
| POST | `/api/user/phone/change` | 换绑手机号 `{oldPhone,oldCode,newPhone,newCode}` | 是 |
| DELETE | `/api/user/account` | 注销账号 `{phone,code}`（短信验证） | 是 |
| GET | `/api/stores` | 门店列表（首图/商标/地址图片、负责人、区域、营业状态） | 是 |
| GET | `/api/stores/{id}` | 门店详情（含分类商品、相册多图、完整地址、负责人、联系方式、经营许可） | 是 |
| GET | `/uploads/{file}` | 商家端上传的图片（与 8081 共用目录） | 否 |
| GET | `/api/cart` | 购物车 | 是 |
| POST | `/api/cart/items` | 加入 `{productId,quantity}` | 是 |
| PUT | `/api/cart/items/{productId}` | 修改数量 `{quantity}` | 是 |
| DELETE | `/api/cart/items/{productId}` | 移除商品 | 是 |
| DELETE | `/api/cart` | 清空购物车 | 是 |
| GET | `/api/orders` | 我的订单（不含回收站订单） | 是 |
| GET | `/api/orders/recycle-bin` | 回收站订单（保留 15 天） | 是 |
| POST | `/api/orders` | 创建订单 `{storeId, couponId?}`，可用优惠券抵扣 | 是 |
| POST | `/api/orders/batch-delete` | 批量软删除 `{ids:[]}`，跳过待支付订单 | 是 |
| GET | `/api/orders/{id}` | 订单详情（含优惠券快照与剩余支付秒数） | 是 |
| POST | `/api/orders/{id}/pay` | 支付 `{paymentMethod: wechat\|alipay\|unionpay}` | 是 |
| POST | `/api/orders/{id}/cancel` | 取消待支付订单，状态变为 `unfinished` | 是 |
| DELETE | `/api/orders/{id}` | 软删除订单到回收站（待支付订单不可删） | 是 |
| POST | `/api/orders/{id}/restore` | 从回收站恢复订单 | 是 |
| DELETE | `/api/orders/{id}/permanent` | 回收站中彻底删除订单 | 是 |
| GET | `/api/coupons/status` | 今日剩余抽取次数、每日上限、券总数 | 是 |
| GET | `/api/coupons` | 我的优惠券列表 | 是 |
| POST | `/api/coupons/draw` | 随机抽取一张券（每天限 5 次） | 是 |
| GET | `/api/addresses` | 地址列表（默认地址排最前） | 是 |
| POST | `/api/addresses` | 新增 `{receiverName,phone,region?,detailAddress,isDefault}` | 是 |
| PUT | `/api/addresses/{id}` | 修改地址（同上请求体） | 是 |
| PUT | `/api/addresses/{id}/default` | 设为默认地址 | 是 |
| DELETE | `/api/addresses/{id}` | 删除地址 | 是 |

### 优惠券与地址规则

- 优惠券：大额满减（满100减20 / 满150减30 / 满200减50）与小额满减（满30减5 / 满50减8 / 满60减10）各 50% 概率；有效期随机 1–8 天；每日次数由服务端按日期统计，第 6 次返回 400。
- 地址手机号规则：`^1[3-9]\d{9}$`（+86 大陆 11 位）。首个地址自动成为默认；删除默认地址后自动将最早的地址补为默认。
- `region` 为滚轮选取的 `省 市 区 镇` 字符串（如 `广东省 深圳市 南山区 粤海街道`），APP 将其与 `detailAddress` 拼接展示，并用于「选择收货地址作为定位」时的商铺区域匹配。

### 订单状态与回收站

- 状态：`pending_payment`（待支付）、`paid`（已完成）、`unfinished`（未完成，取消或超时后）、`cancelled`（历史兼容，展示为未完成）。
- 待支付订单不能直接删除，需先取消变为未完成；只有已完成/未完成订单可删除或批量勾选。
- 软删除写入 `orders.deleted_at`，从主列表移入回收站并保留 15 天：可恢复、可彻底删除；超期记录查询时自动清理。
- 下单传 `couponId` 可抵扣：`coupon_title/amount/threshold` 与 `discount_amount` 以快照写入订单，`pay_amount` 为抵扣后金额。

### 后端架构

```
controller/  解析请求、调用服务、格式化响应（无业务逻辑）
service/     业务规则与编排（事务边界）
repository/  SQL 数据访问（避免 N+1）
config/      集中配置校验、CORS、请求 ID
common/      统一响应、类型化错误、全局异常处理
security/    JWT 签发校验、鉴权过滤器
infra/       可回滚迁移（V1–V8）
```

### 查看注册的账号与密码

密码由 BCrypt **单向哈希**存储（`users.password_hash`），无法反推明文。使用附带工具（在 food-server 目录执行）：

```bash
python print_users.py                       # 表格列出全部账号（哈希截断显示）
python print_users.py --full                # 显示完整 BCrypt 哈希
python print_users.py --csv users.csv       # 导出 CSV（含完整哈希）
python print_users.py --check 用户名 密码    # 校验某明文密码是否与该账号匹配
```

数据文件：`../food-bus-sever/data/food.db`。也可直接查：`sqlite3 ../food-bus-sever/data/food.db "SELECT username, password_hash FROM users;"`

## 六、商家后端 API（food-bus-sever，8081）

统一响应：`{ "code": 0, "message": "ok", "data": ... }`。除注册/登录/健康检查外，均需 `Authorization: Bearer <accessToken>`。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/merchant/register` | ~~用户名密码注册~~ **已停用**，须用手机号验证码注册 |
| POST | `/api/merchant/login` | 商户用户名密码登录 |
| POST | `/api/merchant/sms/send` | 发送短信验证码 |
| POST | `/api/merchant/register-by-sms` | 手机号验证码注册 |
| POST | `/api/merchant/login-by-sms` | 手机号验证码登录 |
| GET | `/api/merchant/profile` | 当前商户资料 |
| POST | `/api/merchant/phone/change` | 换绑手机号 |
| DELETE | `/api/merchant/account` | 注销账号（短信验证） |
| GET | `/api/merchant/stores` | 我的店铺列表 |
| POST | `/api/merchant/uploads` | 上传店铺图片（multipart 字段 `file`，返回 `{url:"/uploads/xxx.png"}`） |
| POST | `/api/merchant/stores` | 创建店铺（名称、负责人必填；`region` 省市区镇、`images` 相册 URL 数组；首图自动作头像；默认营业中） |
| GET | `/api/merchant/stores/{id}` | 店铺详情（含商品列表 + 审核认证占位信息 + 分组） |
| PUT | `/api/merchant/stores/{id}` | 修改店铺资料（`images` 空数组=清空相册，不传=不改动） |
| PUT | `/api/merchant/stores/{id}/open-status` | 切换营业状态 `{openStatus: open\|closed}` |
| DELETE | `/api/merchant/stores/{id}` | 删除店铺（软删除，点餐端同步隐藏） |
| GET | `/api/merchant/stores/{id}/products` | 商品列表 |
| POST | `/api/merchant/stores/{id}/products` | 新增商品 `{name,price,description?,imageUrl?,categoryId?}` |
| PUT | `/api/merchant/products/{id}` | 修改商品（可改 `categoryId`） |
| DELETE | `/api/merchant/products/{id}` | 删除商品 |
| GET | `/api/merchant/stores/{id}/categories` | 商品分组列表 |
| POST | `/api/merchant/stores/{id}/categories` | 新建分组 |
| PUT | `/api/merchant/stores/{id}/categories/{cid}` | 重命名分组 |
| DELETE | `/api/merchant/stores/{id}/categories/{cid}` | 删除分组（商品自动迁移到其它分组，无则建「菜单」） |
| GET | `/api/merchant/orders` | 本商家所有店铺的订单及订单项 |

- 图片上传目录默认 `data/uploads`（可用 `UPLOAD_DIR` 覆盖），点餐后端从 `../food-bus-sever/data/uploads` 提供相同的 `/uploads/**` 静态访问。
- 审核认证：店铺详情返回 `audit` 对象 `{status:"pending", certified:false, title:"审核认证（后续开发）", message:"..."}`，供 APP 展示占位区块。

## 七、手机号验证码注册 / 登录与账号安全

**注册方式已统一**：所有新账号必须通过手机号验证码注册；用户名密码注册接口已停用（返回「请使用手机号验证码注册」）。手机号与账号一一绑定，已注册手机号不可重复注册。

后端共用 `sms_codes` 表（V8 迁移）：验证码 6 位数字、SHA-256 加盐哈希存储、5 分钟有效、60 秒发送间隔、每日 10 次上限、最多校验 5 次、一次性使用。

### 短信场景与模板

发送验证码请求体：`{"phone":"13800138000","scene":"user_register"}`。

| 场景 | 用途 | 短信模板 |
|---|---|---|
| `user_register` / `merchant_register` | 注册 | 100001 |
| `user_login` / `merchant_login` | 登录 | 100001 |
| `user_delete` / `merchant_delete` | 注销账号验证 | 100001 |
| `user_unbind` / `user_bind` | 换绑：验证旧号 / 新号 | **100002** |

### 换绑与注销

- **换绑手机号**：`POST /api/user/phone/change`，请求体 `{"oldPhone":"...","oldCode":"...","newPhone":"...","newCode":"..."}`。旧号与新号验证码都通过、且新号未被其他账号绑定时，后端在同一事务内原子更新；任一校验失败都不改库。中途退出（未提交）时绑定信息保持不变。
- **注销账号**：`DELETE /api/user/account`，请求体 `{"phone":"...","code":"..."}`，短信验证当前绑定手机号通过后才清除账号数据。
- 商家端对应接口为 `/api/merchant/phone/change` 与 `/api/merchant/account`。

### 阿里云短信认证配置（生产）

后端使用**阿里云号码认证服务（PNVS）的「短信认证」**，调用 `dypnsapi` 的 `SendSmsVerifyCode`。使用平台赠送的签名和模板，**个人实名认证即可接入，无需企业资质报备**。

启动后端前设置环境变量（两个后端都要设置；下列为占位符，真实值见本地 `deploy/README-部署说明.md`）：

```bash
export ALIYUN_SMS_ACCESS_KEY_ID='<你的短信 AccessKey ID>'
export ALIYUN_SMS_ACCESS_KEY_SECRET='<你的短信 AccessKey Secret>'
export ALIYUN_SMS_SIGN_NAME='<赠送签名名称>'
export ALIYUN_SMS_TEMPLATE_CODE='100001'             # 注册/登录/注销通用模板
export ALIYUN_SMS_BIND_TEMPLATE_CODE='100002'        # 换绑手机号专用模板（默认 100002）
export ALIYUN_SMS_REGION_ID='cn-hangzhou'           # 可选，默认 cn-hangzhou
export ALIYUN_SMS_CODE_PARAM='code'                 # 可选，模板中验证码变量名，默认 code
export ALIYUN_SMS_TEMPLATE_PARAMS_EXTRA='{"min":"5"}'  # 可选，其余模板参数 JSON
```

获取方式：
1. 阿里云账号完成**个人实名认证**。
2. 打开 [号码认证服务控制台](https://dypns.console.aliyun.com/) 开通「短信认证」。
3. 在「赠送签名配置」页复制签名名称，在「赠送模板配置」页复制模板 CODE（两者必须配套，不支持自定义签名/模板）。
4. 创建 AccessKey（`AccessKey ID` / `AccessKey Secret`）；若使用 RAM 子用户，需授予 `dypns:SendSmsVerifyCode` 权限。

验证码由后端本地生成 6 位数字，通过 `TemplateParam` 下发；短信内容由赠送模板决定，例如 `您的验证码是${code}，有效期${min}分钟`。若模板变量名不是 `code`，设置 `ALIYUN_SMS_CODE_PARAM`；模板里若有 `min` 等其它变量，用 `ALIYUN_SMS_TEMPLATE_PARAMS_EXTRA` 补齐。验证码核验仍由本地数据库完成，不依赖阿里云核验接口。

### 本地开发模式

未配置上述密钥时，后端不真正发短信，而是在响应中返回 `devCode` 并在日志打印验证码；APP 检测到 `devCode` 后自动填入验证码框，方便课程演示与真机联调。生产环境务必配置密钥且不要开启 `SMS_DEV_MODE=true`。

## 八、架构与安全

- 后端三层架构：`controller → service → repository`，控制器无业务逻辑、服务层不依赖 HTTP 类型
- 配置集中管理并启动校验、类型化错误 + 全局处理、结构化日志 + 请求 ID（X-Trace-Id）
- 数据库迁移版本化可回滚（V1–V8）；JWT 访问令牌 2 小时 + 刷新令牌 7 天并轮换
- 令牌不存明文：Android 使用 EncryptedSharedPreferences，refresh token 服务端仅存 SHA-256 哈希
- CORS 显式来源、安全头、优雅停机
- 密码 BCrypt 哈希；日志不记录密码/令牌

### 传输方式现状

| 链路 | 传输方式 | 说明 |
|---|---|---|
| APP ↔ 后端 | ⚠️ 公网 + 明文 HTTP | `http://223.4.205.73:8080/` 与 `8081/`；无域名、无 HTTPS、无 ICP 备案 |
| 后端 ↔ RDS | ✅ 私域（阿里云内网） | 白名单仅放行 ECS 内网 IP |
| 后端 ↔ 短信 / OSS | ✅ 公网 HTTPS | RPC + HMAC-SHA1 签名；OSS 完整 HTTPS URL |

> 上生产加固清单：域名 + ICP 备案 + HTTPS，关闭 Manifest 的 `usesCleartextTraffic`；短信 AK 与 OSS AK 保持分离；JWT_SECRET 只存环境变量；APP 增加 `HttpException.errorBody` 解析避免「HTTP 400」无提示。

## 九、上云部署与运维（阿里云）

### 9.1 云资源

| 资源 | 信息 |
|---|---|
| RDS MySQL 8.0 | `rm-bp1306bxibw37jh4q.mysql.rds.aliyuncs.com:3306`，库 `food`，账号 `foodadmin`（密码见本地部署说明） |
| OSS | Bucket `food-teach-images`，地域 `oss-cn-hangzhou`，外网域名 `https://food-teach-images.oss-cn-hangzhou.aliyuncs.com` |
| ECS | 公网 `223.4.205.73`，内网 `172.17.123.197`，Ubuntu，root |
| APP 地址 | 点餐端 `http://223.4.205.73:8080/`、商家端 `http://223.4.205.73:8081/` |

### 9.2 前提配置

- ECS 安全组入方向放行 TCP `22`、`8080`、`8081`（授权对象 `0.0.0.0/0`）；控制台开启 root 密码登录。
- RDS 控制台建库 `food`（utf8mb4）、授权 `foodadmin` 读写、白名单加入 ECS 内网 IP `172.17.123.197`。
- OSS Bucket 设公共读；RAM 用户授权 OSS。

### 9.3 部署步骤（在 ECS 上执行）

```bash
# 1. 安装环境
apt-get update && apt-get install -y openjdk-21-jdk mysql-client wget

# 2. 建目录
mkdir -p /opt/food/{food-server,food-bus-sever,uploads}

# 3. 上传文件（从本地执行，需先打通 SSH）
scp food-server/build/libs/food-server-1.0.0.jar root@223.4.205.73:/opt/food/food-server/app.jar
scp food-bus-sever/build/libs/food-bus-sever-1.0.0.jar root@223.4.205.73:/opt/food/food-bus-sever/app.jar
scp deploy/01_schema_mysql.sql deploy/02_data_mysql.sql root@223.4.205.73:/opt/food/

# 4. 导入数据库
mysql -h rm-bp1306bxibw37jh4q.mysql.rds.aliyuncs.com -ufoodadmin -p'<RDS 密码>' food < /opt/food/01_schema_mysql.sql
mysql -h rm-bp1306bxibw37jh4q.mysql.rds.aliyuncs.com -ufoodadmin -p'<RDS 密码>' food < /opt/food/02_data_mysql.sql

# 5. 启动并验证
systemctl daemon-reload
systemctl enable food-server food-bus
systemctl start food-server food-bus
curl http://127.0.0.1:8080/api/health
curl http://127.0.0.1:8081/api/health
```

> Git Bash 传 `/opt/...` 参数会被 MSYS 转成 Windows 路径导致 SFTP ENOENT，命令前需 `export MSYS_NO_PATHCONV=1`。

### 9.4 环境变量文件

`/opt/food/food-server/env.sh`（点餐端 8080）：

```bash
export SERVER_PORT=8080
export DB_TYPE=mysql
export DB_DRIVER=com.mysql.cj.jdbc.Driver
export DB_JDBC_URL='jdbc:mysql://rm-bp1306bxibw37jh4q.mysql.rds.aliyuncs.com:3306/food?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false'
export DB_USER=foodadmin
export DB_PASSWORD='<RDS 密码>'
export DB_MIGRATE=false
export DB_POOL_SIZE=5
export JWT_SECRET='<强随机密钥>'
export CORS_ALLOWED_ORIGINS='*'
export OSS_ENABLED=false
export ALIYUN_SMS_ACCESS_KEY_ID='<短信 AccessKey ID>'
export ALIYUN_SMS_ACCESS_KEY_SECRET='<短信 AccessKey Secret>'
export ALIYUN_SMS_SIGN_NAME='<赠送签名名称>'
export ALIYUN_SMS_TEMPLATE_CODE='100001'
export ALIYUN_SMS_BIND_TEMPLATE_CODE='100002'
export ALIYUN_SMS_TEMPLATE_PARAMS_EXTRA='{"min":"5"}'
```

`/opt/food/food-bus-sever/env.sh`（商家端 8081）：同上，改 `SERVER_PORT=8081`，并追加 OSS 配置：

```bash
export OSS_ENABLED=true
export OSS_ENDPOINT='oss-cn-hangzhou.aliyuncs.com'
export OSS_ACCESS_KEY_ID='<OSS AccessKey ID>'
export OSS_ACCESS_KEY_SECRET='<OSS AccessKey Secret>'
export OSS_BUCKET='food-teach-images'
export OSS_PUBLIC_DOMAIN='https://food-teach-images.oss-cn-hangzhou.aliyuncs.com'
```

> **重要**：短信 AK（FoodTeachKey）与 OSS AK（FoodOSS）是两组不同 RAM 用户，**不可混用**。
> `DB_MIGRATE=false`：迁移已在本地完成，云端不重跑。

### 9.5 systemd 服务

`/etc/systemd/system/food-server.service`：

```ini
[Unit]
Description=Food Server (8080)
After=network.target

[Service]
Type=simple
WorkingDirectory=/opt/food/food-server
EnvironmentFile=-/opt/food/food-server/env.sh
ExecStart=/bin/bash -c 'source /opt/food/food-server/env.sh && exec java -jar /opt/food/food-server/app.jar'
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
```

`/etc/systemd/system/food-bus.service`：同上，路径换 `food-bus-sever`，Description 改 8081。两端已 `enable + start`，开机自启。

### 9.6 运维常用命令

```bash
systemctl restart food-server food-bus          # 重启
journalctl -u food-server -f                    # 看点餐端日志
journalctl -u food-bus -f                       # 看商家端日志
vim /opt/food/*/env.sh && systemctl restart ...  # 改环境变量后重启
```

### 9.7 数据回退

如需回退本地：两端 jar 不设 `DB_TYPE=mysql`（默认 sqlite）、`OSS_ENABLED=false`，用回本地 `food.db` 与 `data/uploads`。

## 十、关键文件索引

**后端**
- `food-server/README.md`、`food-bus-sever/README.md` — 各端 API 契约与启动说明
- `food-server/smoke_test*.py`、`food-bus-sever/smoke_test_merchant.py` — 冒烟测试脚本
- `food-server/src/main/resources/db/migration/V1__init.sql` — 表结构（V1–V8）
- `food-server/src/main/kotlin/com/pcxx/food/` — 点餐后端源码
- `food-bus-sever/src/main/kotlin/` — 商家后端源码

**Android**
- `app/build.gradle.kts` — 依赖、`API_BASE_URL`、APK 输出名
- `app/src/main/java/.../core/network/` — 网络层（令牌、401 刷新、错误映射）
- `app/src/main/java/.../data/` — DTO、API、仓库
- `app/src/main/java/.../feature/` — 登录/注册、主页、门店、商品、购物车、订单、支付、个人中心
- `D:/Android-studio/food-teach/UI设计系统-薄荷清新.md` — UI 设计令牌与组件规范

**部署与文档**
- `deploy/01_schema_mysql.sql`、`deploy/02_data_mysql.sql` — MySQL 表结构与全量数据
- `deploy/ssh_exec.py` — SSH 执行/上传工具
- `deploy/README-部署说明.md` — 部署步骤（含真实凭据，本地私有）
- `项目介绍.md` — 项目概览
- `项目问题总结-全栈复盘.md` — 全部问题与解决方案

> **安全提示**：本文档中所有密钥均为占位符。真实数据库密码、AccessKey Secret、JWT_SECRET 仅存于本地 `deploy/README-部署说明.md` 与云端 `env.sh`，请勿提交到公开仓库。
