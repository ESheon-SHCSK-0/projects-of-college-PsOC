#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""优惠券与地址模块冒烟测试。用法: python smoke_test_coupon_address.py http://localhost:8080"""
import json
import sys
import urllib.request
import urllib.error
import random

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


def main():
    u = "ca_" + str(random.randint(10000, 99999))
    call("POST", "/api/auth/register", {"username": u, "password": "123456"})
    s, r = call("POST", "/api/auth/login", {"username": u, "password": "123456"})
    tok = r["data"]["accessToken"]
    print(f"账号 {u} 登录 HTTP={s}")

    print("\n=== 优惠券 ===")
    s, r = call("GET", "/api/coupons/status", token=tok)
    check("抽取状态初始", s == 200 and r["data"]["remainingToday"] == 5, str(r))
    for i in range(5):
        s, r = call("POST", "/api/coupons/draw", token=tok)
        if i == 0:
            c = r["data"]["coupon"]
            days = (c["expireAt"] - c["createdAt"]) / 86400000
            check("抽中券字段完整", s == 200 and c["amount"] > 0 and c["threshold"] > 0, str(r))
            check("有效期1-8天", 1 <= days <= 8, f"days={days}")
            check("当日剩余次数递减", r["data"]["remainingToday"] == 4, str(r))
    s, r = call("POST", "/api/coupons/draw", token=tok)
    check("第6次抽取被拒绝", s == 400 and "次数" in r.get("message", ""), str(r))
    s, r = call("GET", "/api/coupons", token=tok)
    check("我的优惠券列表=5张", s == 200 and len(r["data"]) == 5, str(r)[:200])
    s, r = call("GET", "/api/coupons/status", token=tok)
    check("状态剩余=0", r["data"]["remainingToday"] == 0, str(r))

    print("\n=== 地址 ===")
    s, r = call("POST", "/api/addresses", {"receiverName": "张三", "phone": "13800138000",
                                          "detailAddress": "北京市朝阳区1号", "isDefault": False}, token=tok)
    check("新增地址(首个自动默认)", s == 200 and r["data"]["isDefault"], str(r))
    a1 = r["data"]["id"]
    s, r = call("POST", "/api/addresses", {"receiverName": "李四", "phone": "13900139000",
                                          "detailAddress": "上海市浦东新区2号", "isDefault": False}, token=tok)
    a2 = r["data"]["id"]
    check("新增第二个地址非默认", s == 200 and not r["data"]["isDefault"], str(r))
    s, r = call("GET", "/api/addresses", token=tok)
    check("地址列表=2条", s == 200 and len(r["data"]) == 2, str(r)[:200])
    check("默认地址排在最前", r["data"][0]["isDefault"], str(r)[:200])

    s, r = call("PUT", f"/api/addresses/{a2}/default", token=tok)
    check("设置默认地址", s == 200 and r["data"]["isDefault"], str(r))
    s, r = call("GET", "/api/addresses", token=tok)
    defaults = [a for a in r["data"] if a["isDefault"]]
    check("只有一个默认地址", len(defaults) == 1 and defaults[0]["id"] == a2, str(r)[:300])

    s, r = call("PUT", f"/api/addresses/{a1}", {"receiverName": "张三改", "phone": "13700137000",
                                               "detailAddress": "北京市海淀区3号", "isDefault": False}, token=tok)
    check("编辑地址", s == 200 and r["data"]["receiverName"] == "张三改" and r["data"]["phone"] == "13700137000", str(r))

    s, r = call("POST", "/api/addresses", {"receiverName": "王五", "phone": "12345",
                                          "detailAddress": "广州市天河区4号"}, token=tok)
    check("非法手机号被拒绝", s in (400, 422), str(r))

    s, r = call("DELETE", f"/api/addresses/{a2}", token=tok)
    check("删除默认地址", s == 200, str(r))
    s, r = call("GET", "/api/addresses", token=tok)
    check("删除后剩余1条", len(r["data"]) == 1, str(r)[:200])
    check("删除默认后自动补默认", r["data"][0]["isDefault"], str(r)[:200])

    print(f"\n结果: {passed} 通过 / {failed} 失败")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
