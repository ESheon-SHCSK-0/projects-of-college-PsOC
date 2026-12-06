#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""订单取消、回收站、筛选删除与优惠券详情冒烟测试。用法: python smoke_test_order_recycle.py http://localhost:8080"""
import json
import math
import random
import sys
import urllib.error
import urllib.request

BASE = sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080"
passed = failed = 0


def call(method, path, body=None, token=None):
    data = json.dumps(body).encode() if body is not None else None
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as r:
            return r.status, json.loads(r.read())
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read())


def check(name, cond, detail=""):
    global passed, failed
    if cond:
        passed += 1
        print(f"  [PASS] {name}")
    else:
        failed += 1
        print(f"  [FAIL] {name}  {detail}")


def add_product(token, product_id, qty):
    return call("POST", "/api/cart/items", {"productId": product_id, "quantity": qty}, token)


def main():
    u = "or_" + str(random.randint(10000, 99999))
    call("POST", "/api/auth/register", {"username": u, "password": "123456"})
    s, r = call("POST", "/api/auth/login", {"username": u, "password": "123456"})
    tok = r["data"]["accessToken"]
    print(f"账号 {u} 登录 HTTP={s}")

    print("\n=== 优惠券下单 + 订单详情 ===")
    call("POST", "/api/coupons/draw", token=tok)
    s, r = call("GET", "/api/coupons", token=tok)
    coupon = r["data"][0]
    qty = max(1, math.ceil(coupon["threshold"] / 22.0))
    add_product(tok, 1, qty)
    s, r = call("POST", "/api/orders", {"storeId": 1, "couponId": coupon["id"]}, token=tok)
    check("优惠券下单成功", s == 200, str(r))
    o = r["data"]
    check("订单详情含优惠券标题", o.get("couponTitle") == coupon["title"], str(o)[:300])
    check("订单含优惠金额", o.get("discountAmount", 0) > 0, str(o)[:300])
    expected = round(o["totalAmount"] - o["discountAmount"], 2)
    check("实付金额已抵扣", abs(o["payAmount"] - expected) < 0.01, str(o)[:300])
    oid = o["id"]

    print("\n=== 待支付限制 + 取消 ===")
    s, r = call("DELETE", f"/api/orders/{oid}", token=tok)
    check("待支付订单不可删除", s == 400 and "先取消" in r.get("message", ""), str(r))
    s, r = call("POST", f"/api/orders/{oid}/cancel", token=tok)
    check("取消订单成功", s == 200 and r["data"]["status"] == "unfinished", str(r))
    s, r = call("GET", f"/api/orders/{oid}", token=tok)
    check("详情状态为未完成", r["data"]["status"] == "unfinished", str(r)[:200])

    print("\n=== 软删除 + 回收站 ===")
    s, r = call("DELETE", f"/api/orders/{oid}", token=tok)
    check("取消后可删除", s == 200, str(r))
    s, r = call("GET", "/api/orders", token=tok)
    check("主列表不再显示已删除订单", all(x["id"] != oid for x in r["data"]), str(r)[:300])
    s, r = call("GET", "/api/orders/recycle-bin", token=tok)
    check("回收站可见该订单", any(x["id"] == oid for x in r["data"]), str(r)[:300])
    check("回收站剩余天数<=15", all(0 <= x["recycleRemainingDays"] <= 15 for x in r["data"]), str(r)[:300])

    print("\n=== 恢复 + 彻底删除 ===")
    s, r = call("POST", f"/api/orders/{oid}/restore", token=tok)
    check("从回收站恢复", s == 200 and r["data"]["status"] == "unfinished", str(r))
    s, r = call("GET", "/api/orders", token=tok)
    check("恢复后主列表可见", any(x["id"] == oid for x in r["data"]), str(r)[:300])
    call("DELETE", f"/api/orders/{oid}", token=tok)
    s, r = call("DELETE", f"/api/orders/{oid}/permanent", token=tok)
    check("回收站彻底删除", s == 200, str(r))
    s, r = call("GET", "/api/orders/recycle-bin", token=tok)
    check("彻底删除后回收站无该订单", all(x["id"] != oid for x in r["data"]), str(r)[:300])

    print("\n=== 批量筛选删除 ===")
    add_product(tok, 1, 1)
    s, r = call("POST", "/api/orders", {"storeId": 1}, token=tok)
    oid2 = r["data"]["id"]
    call("POST", f"/api/orders/{oid2}/pay", {"paymentMethod": "wechat"}, token=tok)
    add_product(tok, 1, 1)
    s, r = call("POST", "/api/orders", {"storeId": 1}, token=tok)
    oid3 = r["data"]["id"]
    s, r = call("POST", "/api/orders/batch-delete", {"ids": [oid2, oid3]}, token=tok)
    check("批量删除跳过待支付", s == 200 and r["data"]["deleted"] == 1 and r["data"]["skipped"] == 1, str(r))
    s, r = call("GET", "/api/orders", token=tok)
    check("待支付订单仍在", any(x["id"] == oid3 for x in r["data"]), str(r)[:300])
    check("已完成订单已移出", all(x["id"] != oid2 for x in r["data"]), str(r)[:300])

    print(f"\n结果: {passed} 通过 / {failed} 失败")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
