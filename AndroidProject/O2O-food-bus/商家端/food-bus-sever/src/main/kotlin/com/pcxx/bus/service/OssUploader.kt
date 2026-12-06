package com.pcxx.bus.service

import com.aliyun.oss.OSS
import com.aliyun.oss.OSSClientBuilder
import com.pcxx.bus.config.AppProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.io.ByteArrayInputStream

/** 阿里云 OSS 图片上传；未启用时由调用方回退本地目录。 */
@Component
class OssUploader(private val props: AppProperties) {

    private val log = LoggerFactory.getLogger(OssUploader::class.java)

    private val client: OSS? by lazy {
        val cfg = props.upload.oss
        if (!cfg.enabled || cfg.accessKeyId.isBlank() || cfg.bucket.isBlank()) {
            log.info("OSS 未启用，图片上传使用本地目录")
            null
        } else {
            log.info("OSS 已启用：bucket={}, endpoint={}", cfg.bucket, cfg.endpoint)
            OSSClientBuilder().build(cfg.endpoint, cfg.accessKeyId, cfg.accessKeySecret)
        }
    }

    fun isEnabled(): Boolean = client != null

    /** 上传字节数组，返回公网可访问的完整 URL。 */
    fun upload(bytes: ByteArray, objectKey: String): String {
        val oss = client ?: error("OSS 未启用")
        val cfg = props.upload.oss
        oss.putObject(cfg.bucket, objectKey, ByteArrayInputStream(bytes))
        val domain = cfg.publicDomain.ifBlank { "https://${cfg.bucket}.${cfg.endpoint}" }
        return "$domain/$objectKey"
    }
}
