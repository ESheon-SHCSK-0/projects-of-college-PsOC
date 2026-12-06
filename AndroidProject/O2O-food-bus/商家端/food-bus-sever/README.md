# food-bus-sever（商家端后端）

Spring Boot 3.4 + Kotlin + SQLite + JWT。端口 **8081**，与点餐后端 `food-server`（8080）**共用同一份数据库文件**：

```
D:/WorkBuddy/WorkBuddySave/2026-11-23-16-27-26/food-bus-sever/data/food.db
```

`food-server` 的默认 `FOOD_DB_PATH` 也已指向该文件（相对路径 `../food-bus-sever/data/food.db`），因此：

- 商家新增店铺 / 商品 → 点餐端主页与店铺详情立即可见
- 商家删除店铺（软删除）→ 点餐端主页立即消失，历史订单仍保留
- 两个服务都启用 SQLite WAL + busy_timeout，可同时运行

## 启动

双击 `start.bat`（Windows），或 `./start.sh`。启动后访问 `http://localhost:8081/api/health`。

### 测试账号（app-bus 商家端）

| 账号 | 密码 | 说明 |
|---|---|---|
| `padbus` | `123456` | 商家端真机调试账号；已保留「V7相册测试店」（负责人李四、3 张图片、广东省深圳市南山区粤海街道、2 个菜品） |
| `devtest` | `123456` | 点餐端调试账号（注册在 8080 端口），用于验证店铺同步与收货地址 |

注意：两个后端同时首次启动时，请先启动 `food-server` 再启动本服务，让 V5/V6/V7 迁移只执行一次。

## 主要接口

统一响应：`{ "code": 0, "message": "ok", "data": ... }`

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/merchant/register` | 商户注册 `{username,password,nickname?,phone?}` → `{accessToken,merchant}` |
| POST | `/api/merchant/login` | 商户登录 `{username,password}` |
| GET | `/api/merchant/profile` | 当前商户资料 |
| GET | `/api/merchant/stores` | 我的店铺列表 |
| POST | `/api/merchant/uploads` | 上传店铺图片（multipart 字段 `file`，返回 `{url:"/uploads/xxx.png"}`） |
| POST | `/api/merchant/stores` | 创建店铺（名称、负责人必填；`region` 省市区镇、`images` 相册 URL 数组；首图自动作为头像；默认营业中） |
| GET | `/api/merchant/stores/{id}` | 店铺详情（含商品列表 + 审核认证占位信息） |
| PUT | `/api/merchant/stores/{id}` | 修改店铺资料（经营许可、负责人、区域、相册等；`images` 为空数组表示清空相册，不传则不改动） |
| PUT | `/api/merchant/stores/{id}/open-status` | 切换营业状态 `{openStatus: open\|closed}` |
| DELETE | `/api/merchant/stores/{id}` | 删除店铺（软删除，点餐端同步隐藏） |
| GET | `/api/merchant/stores/{id}/products` | 商品列表 |
| POST | `/api/merchant/stores/{id}/products` | 新增商品 `{name,price,description?,imageUrl?,categoryId?}` |
| PUT | `/api/merchant/products/{id}` | 修改商品 |
| DELETE | `/api/merchant/products/{id}` | 删除商品 |

除注册/登录/健康检查外，均需在请求头携带 `Authorization: Bearer <accessToken>`。

图片上传目录默认为 `data/uploads`（可用 `UPLOAD_DIR` 覆盖），点餐后端从 `../food-bus-sever/data/uploads` 提供同样的 `/uploads/**` 静态访问，因此两端 APP 都能加载同一张图片。

## 审核认证

店铺详情返回 `audit` 对象：`{status:"pending", certified:false, title:"审核认证（后续开发）", message:"..."}`，供 APP 展示占位区块，后续开发时再接入真实审核流程。

## 冒烟测试

`python smoke_test_merchant.py http://localhost:8081`
