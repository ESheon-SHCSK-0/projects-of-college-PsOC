package com.pcxx.food.infra

import com.pcxx.food.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.io.support.PathMatchingResourcePatternResolver
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

/**
 * 轻量可回滚迁移器：按文件名顺序执行 db/migration/V*.sql，记录版本，重复执行安全。
 * SQLite JDBC 的 Statement 无法一次执行多条语句，因此按分号拆分逐条执行。
 */
@Component
class DbMigrator(
    private val jdbc: JdbcTemplate,
    private val appProperties: AppProperties
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(DbMigrator::class.java)

    override fun run(args: ApplicationArguments) {
        if (!appProperties.db.migrate) {
            log.warn("数据库迁移已关闭（app.db.migrate=false）")
            return
        }
        val isMySql = appProperties.db.type.equals("mysql", ignoreCase = true)

        if (!isMySql) {
            // 仅 SQLite 需要建目录与 PRAGMA；MySQL 由 RDS 托管
            val dbPath = System.getenv("FOOD_DB_PATH")
                ?: System.getProperty("FOOD_DB_PATH")
                ?: "../food-bus-sever/data/food.db"
            val parent = File(dbPath).absoluteFile.parentFile
            parent?.mkdirs()
            log.info("数据库目录: {}", parent?.absolutePath)
            jdbc.execute("PRAGMA journal_mode=WAL")
            jdbc.execute("PRAGMA foreign_keys=ON")
            jdbc.execute("PRAGMA busy_timeout=5000")
            jdbc.execute(
                """
                CREATE TABLE IF NOT EXISTS schema_migrations (
                    version TEXT PRIMARY KEY,
                    applied_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
        } else {
            // MySQL：version 用 VARCHAR（TEXT 不能直接做主键），applied_at 用 BIGINT 存毫秒时间戳
            jdbc.execute(
                """
                CREATE TABLE IF NOT EXISTS schema_migrations (
                    version VARCHAR(255) PRIMARY KEY,
                    applied_at BIGINT NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """.trimIndent()
            )
            log.info("MySQL 模式：跳过 SQLite PRAGMA，schema_migrations 已就绪")
        }

        val resolver = PathMatchingResourcePatternResolver()
        val resources = resolver.getResources("classpath*:db/migration/V*.sql")
            .sortedBy { it.filename }

        for (resource in resources) {
            val version = resource.filename ?: continue
            val applied = jdbc.queryForObject(
                "SELECT COUNT(*) FROM schema_migrations WHERE version = ?",
                Int::class.java, version
            ) ?: 0
            if (applied > 0) continue

            val sql = resource.inputStream.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { lines ->
                    lines.joinToString("\n")
                }
            }
            log.info("执行数据库迁移: {}", version)
            splitSql(sql).forEach { statement ->
                if (statement.isNotBlank()) jdbc.execute(statement)
            }
            jdbc.update(
                "INSERT INTO schema_migrations(version, applied_at) VALUES (?, ?)",
                version, System.currentTimeMillis()
            )
        }
        log.info("数据库迁移完成，共 {} 个脚本", resources.size)
    }

    /** 去除行注释并按分号拆分，返回可逐条执行的 SQL 语句。 */
    private fun splitSql(sql: String): List<String> {
        val withoutComments = sql.lineSequence()
            .map { it.substringBefore("--") }
            .joinToString("\n")
        return withoutComments.split(";")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
}
