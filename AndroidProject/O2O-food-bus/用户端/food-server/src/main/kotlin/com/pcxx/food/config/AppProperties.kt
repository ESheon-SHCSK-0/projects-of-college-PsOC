package com.pcxx.food.config

import jakarta.annotation.PostConstruct
import org.slf4j.LoggerFactory
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.stereotype.Component

/**
 * 集中配置：所有配置项来自环境变量（经 application.yml 映射），启动时校验，快速失败。
 */
@Component
@ConfigurationProperties(prefix = "app")
class AppProperties {
    var jwt: Jwt = Jwt()
    var cors: Cors = Cors()
    var order: Order = Order()
    var db: Db = Db()
    var upload: Upload = Upload()

    class Upload {
        var dir: String = "../food-bus-sever/data/uploads"
        var oss: Oss = Oss()
    }

    class Oss {
        var enabled: Boolean = false
        var endpoint: String = "oss-cn-hangzhou.aliyuncs.com"
        var accessKeyId: String = ""
        var accessKeySecret: String = ""
        var bucket: String = ""
        var publicDomain: String = ""
    }

    class Jwt {
        var secret: String = ""
        var accessTtlMs: Long = 7_200_000
        var refreshTtlMs: Long = 604_800_000
    }

    class Cors {
        var allowedOrigins: String = "*"
    }

    class Order {
        var payTimeoutMinutes: Long = 15
    }

    class Db {
        var migrate: Boolean = true
        var type: String = "sqlite"
    }

    @PostConstruct
    fun validate() {
        require(jwt.secret.length >= 32) { "JWT_SECRET 至少需要 32 个字符" }
        require(jwt.accessTtlMs > 0) { "JWT_ACCESS_TTL_MS 必须大于 0" }
        require(jwt.refreshTtlMs > jwt.accessTtlMs) { "JWT_REFRESH_TTL_MS 必须大于访问令牌有效期" }
        require(order.payTimeoutMinutes > 0) { "ORDER_PAY_TIMEOUT_MINUTES 必须大于 0" }
        com.pcxx.food.infra.DbHelper.configure(db.type)
        LoggerFactory.getLogger(AppProperties::class.java).info("配置校验通过，数据库方言={}", db.type)
    }

    fun allowedOriginList(): List<String> =
        cors.allowedOrigins.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
