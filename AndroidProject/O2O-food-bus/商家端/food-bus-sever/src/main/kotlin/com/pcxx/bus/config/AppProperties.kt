package com.pcxx.bus.config

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.stereotype.Component

@Component
@ConfigurationProperties(prefix = "app")
class AppProperties {
    var jwt: JwtProperties = JwtProperties()
    var cors: CorsProperties = CorsProperties()
    var db: DbProperties = DbProperties()
    var upload: UploadProperties = UploadProperties()

    class UploadProperties {
        var dir: String = "data/uploads"
        var oss: OssProperties = OssProperties()
    }

    class OssProperties {
        var enabled: Boolean = false
        var endpoint: String = "oss-cn-hangzhou.aliyuncs.com"
        var accessKeyId: String = ""
        var accessKeySecret: String = ""
        var bucket: String = ""
        var publicDomain: String = ""
    }

    class JwtProperties {
        var secret: String = ""
        var accessTtlMs: Long = 604800000
        var refreshTtlMs: Long = 604800000
    }

    class CorsProperties {
        var allowedOrigins: String = "*"
        fun list(): List<String> = allowedOrigins.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    }

    class DbProperties {
        var migrate: Boolean = true
        var type: String = "sqlite"
    }
}
