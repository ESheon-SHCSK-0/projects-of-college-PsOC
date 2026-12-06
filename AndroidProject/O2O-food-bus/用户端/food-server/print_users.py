#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
查看 Food 点餐 APP 后端用户数据（账号 + 密码哈希）。

密码由后端用 BCrypt 单向哈希存储，无法反推出明文密码。
本工具可列出账号资料、显示/导出密码哈希，并在你提供明文密码时用 BCrypt 校验是否正确。

用法（在 food-server 目录执行）：
    python print_users.py                    # 表格列出全部账号（哈希截断显示）
    python print_users.py --full             # 显示完整 BCrypt 哈希
    python print_users.py --csv users.csv    # 导出 CSV（含完整哈希）
    python print_users.py --check 用户名 密码  # 校验明文密码是否与该账号匹配
"""

import argparse
import csv
import os
import subprocess
import sys
import tempfile
from datetime import datetime
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent
DB_PATH = BASE_DIR.parent / "food-bus-sever" / "data" / "food.db"
JBCRYPT_JAR = None  # 自动查找

for root in (Path.home() / ".gradle" / "caches", Path.home() / ".m2" / "repository"):
    if root.exists():
        for jar in root.rglob("jbcrypt-*.jar"):
            JBCRYPT_JAR = str(jar)
            break
    if JBCRYPT_JAR:
        break


def fmt_time(ms):
    if not ms:
        return "-"
    try:
        return datetime.fromtimestamp(ms / 1000).strftime("%Y-%m-%d %H:%M:%S")
    except (ValueError, OSError, OverflowError):
        return str(ms)


def fetch_users():
    import sqlite3

    if not DB_PATH.exists():
        print(f"数据库不存在: {DB_PATH}\n请先启动一次后端服务（会自动迁移建库）。")
        sys.exit(1)
    conn = sqlite3.connect(str(DB_PATH))
    conn.row_factory = sqlite3.Row
    rows = conn.execute(
        """SELECT id, username, password_hash, nickname, gender, phone, created_at, updated_at
           FROM users ORDER BY id"""
    ).fetchall()
    conn.close()
    return rows


def print_table(rows, full=False):
    if not rows:
        print("当前没有任何注册账号。可以在 APP 里注册，或调用 POST /api/auth/register。")
        return
    headers = ["ID", "用户名", "昵称", "性别", "手机号", "注册时间", "密码哈希(BCrypt)"]
    hash_vals = [r["password_hash"] for r in rows]
    hwidth = max(len(h) for h in hash_vals) if hash_vals else 60
    if not full:
        hwidth = min(hwidth, 34)
    widths = [
        max(len(headers[0]), max(len(str(r["id"])) for r in rows)),
        max(len(headers[1]), max(len(r["username"] or "") for r in rows)),
        max(len(headers[2]), max(len(r["nickname"] or "") for r in rows)),
        max(len(headers[3]), 6),
        max(len(headers[4]), max(len(r["phone"] or "") for r in rows)),
        len(headers[5]),
        hwidth,
    ]

    def line():
        return "+" + "+".join("-" * (w + 2) for w in widths) + "+"

    def fmt(vals):
        return "| " + " | ".join(str(v).ljust(w) for v, w in zip(vals, widths)) + " |"

    print(f"\n共 {len(rows)} 个账号   数据库: {DB_PATH}")
    print(line())
    print(fmt(headers))
    print(line())
    for r in rows:
        h = r["password_hash"] if full else r["password_hash"][:31] + "..."
        print(
            fmt(
                [
                    r["id"],
                    r["username"],
                    r["nickname"] or "",
                    r["gender"] or "",
                    r["phone"] or "",
                    fmt_time(r["created_at"]),
                    h,
                ]
            )
        )
    print(line())
    if not full:
        print("提示：加 --full 显示完整哈希；哈希不可逆，无法看到明文密码。")


def export_csv(rows, out):
    import sqlite3

    with open(out, "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(["id", "username", "password_hash", "nickname", "gender", "phone", "created_at", "updated_at"])
        for r in rows:
            w.writerow(
                [
                    r["id"],
                    r["username"],
                    r["password_hash"],
                    r["nickname"],
                    r["gender"],
                    r["phone"],
                    fmt_time(r["created_at"]),
                    fmt_time(r["updated_at"]),
                ]
            )
    print(f"已导出 {len(rows)} 条到 {out}")


def find_jdk_bin():
    """探测可用的 javac/java 完整路径，避开 Windows 上可能损坏的 javapath launcher。"""
    candidates = [
        Path("D:/LessonUse/IdeaSetting/IntelliJ IDEA Community Edition 2024.2.0.2/jdk/bin"),
        Path("C:/Program Files/Java"),
    ]
    for root in candidates:
        if root.name == "Java" and root.exists():  # 子目录下找 bin
            for d in root.iterdir():
                if (d / "bin" / "javac.exe").exists():
                    candidates.insert(0, d / "bin")
                    break
    for d in candidates:
        if (d / "javac.exe").exists() and (d / "java.exe").exists():
            return str(d / "javac.exe"), str(d / "java.exe")
    return "javac", "java"


def check_password(username, password):
    rows = fetch_users()
    row = next((r for r in rows if r["username"] == username), None)
    if not row:
        print(f"账号不存在: {username}")
        return
    jar = JBCRYPT_JAR
    if not jar:
        print("未找到 jbcrypt jar，无法校验。请执行: pip install bcrypt")
        return
    javac, java = find_jdk_bin()
    java_src = """
import org.mindrot.jbcrypt.BCrypt;
public class PwdCheck {
    public static void main(String[] a) {
        System.out.println(BCrypt.checkpw(a[0], a[1]) ? "MATCH" : "NO_MATCH");
    }
}
"""
    with tempfile.TemporaryDirectory() as tmp:
        src = Path(tmp) / "PwdCheck.java"
        src.write_text(java_src, encoding="utf-8")
        subprocess.run([javac, "-cp", jar, str(src)], check=True)
        result = subprocess.run(
            [java, "-cp", jar + os.pathsep + tmp, "PwdCheck", password, row["password_hash"]],
            capture_output=True,
            text=True,
        )
        ok = result.stdout.strip() == "MATCH"
    print(f"账号 {username}: 密码 {'✅ 正确' if ok else '❌ 错误'}")


def main():
    ap = argparse.ArgumentParser(description="查看 Food 后端账号与密码哈希")
    ap.add_argument("--full", action="store_true", help="显示完整 BCrypt 哈希")
    ap.add_argument("--csv", metavar="FILE", help="导出 CSV 文件")
    ap.add_argument("--check", nargs=2, metavar=("USERNAME", "PASSWORD"), help="校验明文密码")
    args = ap.parse_args()

    if args.check:
        check_password(*args.check)
        return
    rows = fetch_users()
    print_table(rows, args.full)
    if args.csv:
        export_csv(rows, args.csv)


if __name__ == "__main__":
    main()
