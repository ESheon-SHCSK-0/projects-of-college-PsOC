#!/usr/bin/env python3
"""后端接口冒烟测试：覆盖注册、登录、门店、商品、购物车、订单、支付、资料修改。
用法：python smoke_test.py [base_url]
"""
import json
import sys
import time
import urllib.request
import urllib.error

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
TOKEN = ""
results = []


def call(method, path, body=None, auth=True):
    global TOKEN
    url = BASE + path
    data = json.dumps(body).encode("utf-8") if body is not None else None
    headers = {"Content-Type": "application/json"}
    if data:
        headers["Content-Length"] = str(len(data))
    if auth and TOKEN:
        headers["Authorization"] = "Bearer " + TOKEN
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read().decode("utf-8"))


def check(name, cond, detail=""):
    ok = "PASS" if cond else "FAIL"
    results.append((name, ok, detail))
    print(f"[{ok}] {name} {detail}")


# 等待服务就绪
for _ in range(40):
    try:
        with urllib.request.urlopen(BASE + "/api/health", timeout=2):
            break
    except Exception:
        time.sleep(1)
else:
    print("服务未就绪，退出")
    sys.exit(1)

status, r = call("GET", "/api/health", auth=False)
check("健康检查", status == 200 and r.get("data", {}).get("status") == "UP")

import random
uname = "smoke_" + str(random.randint(10000, 99999))
status, r = call("POST", "/api/auth/register", {"username": uname, "password": "123456"}, auth=False)
check("注册", r.get("code") == 0, f"code={r.get('code')}")

status, r = call("POST", "/api/auth/register", {"username": uname, "password": "123456"}, auth=False)
check("重复注册被拒", r.get("code") == 40901, f"code={r.get('code')}")

status, r = call("POST", "/api/auth/login", {"username": uname, "password": "wrong"}, auth=False)
check("错误密码被拒", r.get("code") == 40101, f"code={r.get('code')}")

status, r = call("POST", "/api/auth/login", {"username": uname, "password": "123456"}, auth=False)
check("登录", r.get("code") == 0, f"code={r.get('code')}")
tokens = r.get("data") or {}
TOKEN = tokens.get("accessToken", "")
refresh = tokens.get("refreshToken", "")
check("令牌签发", bool(TOKEN and refresh))

status, r = call("GET", "/api/user/profile")
check("获取当前用户", r.get("code") == 0 and r["data"]["username"] == uname)

status, r = call("PUT", "/api/user/profile", {"nickname": "冒烟测试用户", "phone": "13800138000"})
check("修改资料", r.get("code") == 0 and r["data"]["nickname"] == "冒烟测试用户")

status, r = call("GET", "/api/stores")
stores = r.get("data") or []
check("门店列表", r.get("code") == 0 and len(stores) >= 1, f"共{len(stores)}家")
store_id = stores[0]["id"] if stores else 1

status, r = call("GET", f"/api/stores/{store_id}")
store = r.get("data") or {}
cats = store.get("categories") or []
prod_count = sum(len(c.get("products", [])) for c in cats)
check("门店详情含分类商品", r.get("code") == 0 and len(cats) >= 1 and prod_count >= 1,
      f"{len(cats)}分类/{prod_count}商品")

product_id = None
for c in cats:
    if c.get("products"):
        product_id = c["products"][0]["id"]
        break

status, r = call("POST", "/api/cart/items", {"productId": product_id, "quantity": 2})
check("加入购物车", r.get("code") == 0 and r["data"]["totalQuantity"] == 2)

status, r = call("PUT", f"/api/cart/items/{product_id}", {"quantity": 3})
check("修改购物车数量", r.get("code") == 0 and r["data"]["totalQuantity"] == 3)

status, r = call("GET", "/api/cart")
check("购物车汇总金额", r.get("code") == 0 and r["data"]["totalAmount"] > 0,
      f"￥{r.get('data', {}).get('totalAmount')}")

status, r = call("POST", "/api/orders", {"storeId": store_id})
check("创建订单", r.get("code") == 0 and r["data"]["status"] == "pending_payment")
order = r.get("data") or {}
order_id = order.get("id")

status, r = call("GET", f"/api/orders/{order_id}")
check("订单详情", r.get("code") == 0 and len(r["data"]["items"]) >= 1)

status, r = call("GET", "/api/orders")
check("订单列表", r.get("code") == 0 and len(r["data"]) >= 1)

status, r = call("POST", f"/api/orders/{order_id}/pay", {"paymentMethod": "wechat"})
check("微信支付", r.get("code") == 0 and r["data"]["status"] == "paid", f"code={r.get('code')}")

status, r = call("POST", f"/api/orders/{order_id}/pay", {"paymentMethod": "alipay"})
check("重复支付被拒", r.get("code") == 40902, f"code={r.get('code')}")

status, r = call("GET", f"/api/orders/{order_id}")
check("支付后状态为已支付", r.get("data", {}).get("status") == "paid")

status, r = call("GET", "/api/protected-nope", auth=False)
check("未鉴权访问被拒", status == 401 or r.get("code") == 40100, f"http={status}")

status, r = call("POST", "/api/auth/refresh", {"refreshToken": refresh}, auth=False)
check("刷新令牌", r.get("code") == 0 and bool(r["data"]["accessToken"]), f"code={r.get('code')}")

passed = sum(1 for _, s, _ in results if s == "PASS")
print(f"\n结果：{passed}/{len(results)} 通过")
sys.exit(0 if passed == len(results) else 1)
