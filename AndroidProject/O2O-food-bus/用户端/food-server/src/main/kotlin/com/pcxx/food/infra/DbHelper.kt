package com.pcxx.food.infra

import org.springframework.jdbc.core.JdbcTemplate

/**
 * 跨数据库方言帮助类：屏蔽 SQLite 与 MySQL 在自增主键与 UPSERT 上的语法差异。
 * 通过 JVM 系统属性/环境变量 db.type（由 application.yml 的 app.db.type 注入）判断方言。
 */
object DbHelper {

    @Volatile
    private var mysql: Boolean = false

    /** 由配置层在启动时调用，设置当前数据库方言。 */
    fun configure(type: String?) {
        mysql = type.equals("mysql", ignoreCase = true)
    }

    fun isMySql(): Boolean = mysql

    /** 取得本连接最后一次 INSERT 的自增主键（SQLite/MySQL 均为连接级函数）。 */
    fun lastInsertId(jdbc: JdbcTemplate): Long {
        val sql = if (mysql) "SELECT LAST_INSERT_ID()" else "SELECT last_insert_rowid()"
        return jdbc.queryForObject(sql, Long::class.java) ?: throw IllegalStateException("无法获取自增主键")
    }
}
