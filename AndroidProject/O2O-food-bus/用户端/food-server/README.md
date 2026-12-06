# Food 点餐 APP 后端服务

Spring Boot 3.4 + Kotlin + SQLite + JWT，为课程《点餐 APP Food》提供完整 REST API。

## 启动

```bash
cd food-server
# 设置环境变量（或复制 .env.example 的内容到 shell）
export JWT_SECRET="your-strong-random-secret-at-least-32-chars"
export SERVER_PORT=8080
export CORS_ALLOWED_ORIGINS="http://10.0.2.2:8080"   # Android 模拟器访问宿主机
./gradlew bootRun
```

Windows (PowerShell)：
```powershell
$env:JWT_SECRET = "your-strong-random-secret-at-least-32-chars"
$env:CORS_ALLOWED_ORIGINS = "*"
.\gradlew.bat bootRun
```

数据库文件已统一迁至商家端目录：`../food-bus-sever/data/food.db`（启动时自动创建并执行迁移与种子数据：4 家门店、18 个商品）。该数据库同时被商家后端 `food-bus-sever`（端口 8081）共用，商家增删店铺/商品会实时同步到点餐端。旧目录 `food-server/data/` 下的 `food.db` 是迁移前快照，不再使用。

健康检查：`GET http://localhost:8080/api/health`

### 测试账号（app-food 点餐端）

| 账号 | 密码 | 说明 |
|---|---|---|
| `devtest` | `123456` | 点餐端真机调试账号；已保留两条带省市区镇区域的收货地址 |
| `padbus` | `123456` | 商家端调试账号（在 `food-bus-sever/README.md` 中注册），其店铺会同步到点餐端 |

## API 端点

统一响应：`{"code":0,"message":"ok","data":...,"traceId":"..."}`，失败时 `code` 为业务错误码。

| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| POST | /api/auth/register | 注册 `{username,password}` | 否 |
| POST | /api/auth/login | 登录，返回 access/refresh Token | 否 |
| POST | /api/auth/refresh | 刷新 Token（轮换） | 否 |
| POST | /api/auth/logout | 登出并撤销 refresh Token | 否 |
| GET | /api/user/profile | 获取当前用户资料 | 是 |
| PUT | /api/user/profile | 修改 `{nickname,avatar,gender,phone}` | 是 |
| POST | /api/user/password | 修改密码 | 是 |
| GET | /api/stores | 门店列表（首图/商标/地址图片、负责人、区域、营业状态） | 是 |
| GET | /api/stores/{id} | 门店详情（含分类商品、相册多图、完整地址、负责人、联系方式、经营许可） | 是 |
| GET | /uploads/{file} | 商家端上传的图片（与 8081 端口共用目录） | 否 |
| GET | /api/cart | 购物车 | 是 |
| POST | /api/cart/items | 加入 `{productId,quantity}` | 是 |
| PUT | /api/cart/items/{productId} | 修改数量 `{quantity}` | 是 |
| DELETE | /api/cart/items/{productId} | 移除商品 | 是 |
| DELETE | /api/cart | 清空购物车 | 是 |
| GET | /api/orders | 我的订单（不含回收站订单） | 是 |
| GET | /api/orders/recycle-bin | 回收站订单（保留 15 天） | 是 |
| POST | /api/orders | 创建订单 `{storeId, couponId?}`，可用优惠券抵扣 | 是 |
| POST | /api/orders/batch-delete | 批量软删除 `{ids: []}`，跳过待支付订单 | 是 |
| GET | /api/orders/{id} | 订单详情（含优惠券快照与剩余支付秒数） | 是 |
| POST | /api/orders/{id}/pay | 支付 `{paymentMethod: wechat\|alipay\|unionpay}` | 是 |
| POST | /api/orders/{id}/cancel | 取消待支付订单，状态变为 `unfinished`（未完成） | 是 |
| DELETE | /api/orders/{id} | 软删除订单到回收站（待支付订单不可删） | 是 |
| POST | /api/orders/{id}/restore | 从回收站恢复订单 | 是 |
| DELETE | /api/orders/{id}/permanent | 回收站中彻底删除订单 | 是 |

鉴权方式：请求头 `Authorization: Bearer <accessToken>`。401 时客户端用 refreshToken 自动刷新重试。

## Android 客户端配置

`app/build.gradle.kts` 中 `API_BASE_URL`：
- 模拟器：`http://10.0.2.2:8080/`
- 真机（同 WiFi）：`http://<电脑局域网IP>:8080/`

## 架构

```
controller/  解析请求、调用服务、格式化响应（无业务逻辑）
service/     业务规则与编排（事务边界）
repository/  SQL 数据访问（避免 N+1）
config/      集中配置校验、CORS、请求 ID
common/      统一响应、类型化错误、全局异常处理
security/    JWT 签发校验、鉴权过滤器
infra/       可回滚迁移
```

## 安全说明

- 密码 BCrypt 哈希；refresh Token 仅以 SHA-256 哈希存服务端
- access Token 2 小时，refresh Token 7 天，刷新时轮换
- CORS 显式来源；日志不记录密码/令牌
- 生产环境务必替换 JWT_SECRET 并将 CORS 设为具体域名

## 查看注册的账号与密码

密码由 BCrypt **单向哈希**存储（`users.password_hash` 列），无法反推出明文。
如需查看已注册账号或核对密码，使用附带的工具（在 food-server 目录执行）：

```bash
python print_users.py                       # 表格列出全部账号（哈希截断显示）
python print_users.py --full                # 显示完整 BCrypt 哈希
python print_users.py --csv users.csv       # 导出 CSV（含完整哈希）
python print_users.py --check 用户名 密码    # 校验某明文密码是否与该账号匹配
```

数据文件：`../food-bus-sever/data/food.db`（SQLite，与商家端共用）。也可直接用 sqlite3：`sqlite3 ../food-bus-sever/data/food.db "SELECT username, password_hash FROM users;"`

## 优惠券与地址接口

### 优惠券
| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| GET | `/api/coupons/status` | 今日剩余抽取次数、每日上限、券总数 | 是 |
| GET | `/api/coupons` | 我的优惠券列表 | 是 |
| POST | `/api/coupons/draw` | 随机抽取一张券（每天限 5 次） | 是 |

抽取规则：大额满减（满100减20 / 满150减30 / 满200减50）与小额满减（满30减5 / 满50减8 / 满60减10）各 50% 概率；有效期随机 1–8 天；每日次数由服务端按日期统计，第 6 次返回 400。

### 地址
| 方法 | 路径 | 说明 | 鉴权 |
|---|---|---|---|
| GET | `/api/addresses` | 地址列表（默认地址排最前） | 是 |
| POST | `/api/addresses` | 新增 `{receiverName, phone, region?, detailAddress, isDefault}` | 是 |
| PUT | `/api/addresses/{id}` | 修改地址（同上请求体） | 是 |
| PUT | `/api/addresses/{id}/default` | 设为默认地址 | 是 |
| DELETE | `/api/addresses/{id}` | 删除地址 | 是 |

手机号规则：`^1[3-9]\d{9}$`（+86 大陆 11 位）。首个地址自动成为默认；删除默认地址后自动将最早的地址补为默认。

`region` 为滚轮选取的 `省 市 区 镇` 字符串（如 `广东省 深圳市 南山区 粤海街道`），APP 会将它与 `detailAddress` 拼成完整地址展示，并用于“选择收货地址作为定位”时的商铺区域匹配。

冒烟测试：`python smoke_test_coupon_address.py http://localhost:8080`（18 项全部通过）

## 订单取消、回收站与优惠券详情

- 订单状态：`pending_payment`（待支付）、`paid`（已完成）、`unfinished`（未完成，取消或超时后）、`cancelled`（历史兼容，展示为未完成）。
- 待支付订单不能直接删除，需先调用取消接口变为未完成；只有已完成/未完成订单可删除或批量勾选。
- 软删除写入 `orders.deleted_at`，订单从主列表移入回收站并保留 15 天：可恢复，也可彻底删除；超期记录会在查询时自动清理。
- 下单时传 `couponId` 可抵扣：`coupon_title/amount/threshold` 与 `discount_amount` 以快照写入订单，`pay_amount` 为抵扣后金额，订单详情直接返回这些字段。
- 冒烟测试：`python smoke_test_order_recycle.py http://localhost:8080`（18 项全部通过）
