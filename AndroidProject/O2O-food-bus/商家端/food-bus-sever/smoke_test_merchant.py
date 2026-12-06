#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""商家端后端冒烟测试 + 与点餐端数据同步验证。
用法：python smoke_test_merchant.py http://localhost:8081 http://localhost:8080
"""
import json
import sys
import time
import urllib.request
import urllib.error

BUS = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8081"
FOOD = sys.argv[2] if len(sys.argv) > 2 else "http://localhost:8080"
passed = failed = 0


def call(base, method, path, body=None, token=None, expected=200):
    global passed, failed
    data = json.dumps(body).encode() if body is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(base + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            status, raw = resp.status, resp.read().decode()
    except urllib.error.HTTPError as e:
        status, raw = e.code, e.read().decode()
    try:
        payload = json.loads(raw)
    except Exception:
        payload = {"raw": raw}
    ok = status == expected and payload.get("code", 0) == 0
    if ok:
        passed += 1
    else:
        failed += 1
        print(f"  FAIL {method} {path} -> {status} {raw[:300]}")
    return payload.get("data")


print("== 商家端接口 ==")
suffix = str(int(time.time()))[-6:]
username = "bus" + suffix
reg = call(BUS, "POST", "/api/merchant/register",
           {"username": username, "password": "123456", "nickname": "测试商家", "phone": "13800138000"})
assert reg and reg["accessToken"], "注册失败"
token = reg["accessToken"]
print("  注册/登录成功")

call(BUS, "GET", "/api/merchant/profile", token=token)

store = call(BUS, "POST", "/api/merchant/stores", {
    "name": "冒烟测试店铺" + suffix,
    "manager": "测试负责人",
    "licenseNo": "TEST-LICENSE-001",
    "logoUrl": "https://example.com/logo.png",
    "addressImageUrl": "https://example.com/address.png",
    "description": "自动化测试创建",
    "address": "测试路 1 号",
    "contactPhone": "13900139000",
    "businessHours": "09:00-22:00",
}, token=token)
assert store and store["id"], "创建店铺失败"
sid = store["id"]
print(f"  创建店铺 #{sid}")

stores = call(BUS, "GET", "/api/merchant/stores", token=token)
assert any(s["id"] == sid for s in stores), "店铺列表缺少新店铺"
detail = call(BUS, "GET", f"/api/merchant/stores/{sid}", token=token)
assert detail["audit"]["title"] == "审核认证（后续开发）", "审核认证占位信息缺失"

prod = call(BUS, "POST", f"/api/merchant/stores/{sid}/products",
            {"name": "测试商品", "price": 12.5, "description": "测试"}, token=token)
assert prod and prod["id"], "新增商品失败"
pid = prod["id"]
call(BUS, "PUT", f"/api/merchant/products/{pid}",
     {"name": "测试商品(改)", "price": 18.8}, token=token)
call(BUS, "PUT", f"/api/merchant/stores/{sid}",
     {"name": "冒烟测试店铺(改)" + suffix, "manager": "测试负责人", "description": "已修改"}, token=token)
closed = call(BUS, "PUT", f"/api/merchant/stores/{sid}/open-status", {"openStatus": "closed"}, token=token)
assert closed["openStatus"] == "closed", "营业状态切换失败"
opened = call(BUS, "PUT", f"/api/merchant/stores/{sid}/open-status", {"openStatus": "open"}, token=token)
assert opened["openStatus"] == "open", "营业状态恢复失败"
print("  商品/店铺修改与营业状态切换成功")

print("== 与点餐端同步 ==")
user = "sync" + suffix
login = call(FOOD, "POST", "/api/auth/register", {"username": user, "password": "123456"})
if not login or not login.get("accessToken"):
    login = call(FOOD, "POST", "/api/auth/login", {"username": user, "password": "123456"})
ftoken = login["accessToken"]
food_stores = call(FOOD, "GET", "/api/stores", token=ftoken)
assert any(s["id"] == sid for s in food_stores), "点餐端未同步到新店铺"
food_detail = call(FOOD, "GET", f"/api/stores/{sid}", token=ftoken)
assert food_detail["id"] == sid, "点餐端店铺详情不可用"
print("  点餐端主页已显示新店铺")

call(BUS, "DELETE", f"/api/merchant/products/{pid}", token=token)
call(BUS, "DELETE", f"/api/merchant/stores/{sid}", token=token)
food_stores2 = call(FOOD, "GET", "/api/stores", token=ftoken)
assert not any(s["id"] == sid for s in food_stores2), "点餐端未同步删除店铺"
print("  删除后点餐端已同步隐藏")

print(f"\n结果：{passed} 通过，{failed} 失败")
sys.exit(1 if failed else 0)
