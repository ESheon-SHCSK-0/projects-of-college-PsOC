package com.pcxx.bus.infra

import com.pcxx.bus.config.AppProperties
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
 * 与点餐后端共用同一个 food.db，因此两边使用完全相同的 V*.sql 迁移文件名，
 * 通过 schema_migrations 表保证每个版本只执行一次。
 */
@Component
class DbMigrator(
    private val jdbc: JdbcTemplate,
    private val props: AppProperties
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(DbMigrator::class.java)

    override fun run(args: ApplicationArguments) {
        if (!props.db.migrate) {
            log.warn("数据库迁移已关闭")
            return
        }
        val isMySql = props.db.type.equals("mysql", ignoreCase = true)

        if (!isMySql) {
            val dbPath = System.getenv("FOOD_DB_PATH") ?: System.getProperty("FOOD_DB_PATH") ?: "data/food.db"
            File(dbPath).absoluteFile.parentFile?.mkdirs()
            jdbc.execute("PRAGMA journal_mode=WAL")
            jdbc.execute("PRAGMA foreign_keys=ON")
            jdbc.execute("PRAGMA busy_timeout=5000")
            jdbc.execute("CREATE TABLE IF NOT EXISTS schema_migrations (version TEXT PRIMARY KEY, applied_at INTEGER NOT NULL)")
        } else {
            jdbc.execute(
                "CREATE TABLE IF NOT EXISTS schema_migrations (version VARCHAR(255) PRIMARY KEY, applied_at BIGINT NOT NULL) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
            )
            log.info("MySQL 模式：跳过 SQLite PRAGMA，schema_migrations 已就绪")
        }

        val resources = PathMatchingResourcePatternResolver()
            .getResources("classpath*:db/migration/V*.sql")
            .sortedBy { it.filename }

        for (resource in resources) {
            val version = resource.filename ?: continue
            val applied = jdbc.queryForObject(
                "SELECT COUNT(*) FROM schema_migrations WHERE version=?", Int::class.java, version
            ) ?: 0
            if (applied > 0) continue

            val sql = resource.inputStream.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { it.joinToString("\n") }
            }
            log.info("执行数据库迁移: {}", version)
            sql.lineSequence().map { it.substringBefore("--") }.joinToString("\n")
                .split(";").map { it.trim() }.filter { it.isNotEmpty() }
                .forEach { jdbc.execute(it) }
            jdbc.update("INSERT INTO schema_migrations(version, applied_at) VALUES (?,?)", version, System.currentTimeMillis())
        }
        log.info("商家端数据库迁移完成，共 {} 个脚本", resources.size)
    }
}
