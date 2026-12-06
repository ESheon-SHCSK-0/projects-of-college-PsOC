package com.pcxx.food.service

import com.fasterxml.jackson.databind.ObjectMapper
import com.pcxx.food.common.AppException
import com.pcxx.food.common.ErrorCode
import com.pcxx.food.config.SmsProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

interface SmsSender {
    /** 返回 devCode：生产模式为 null；开发模式返回明文验证码供本地联调。 */
    fun send(phone: String, code: String, templateCode: String): String?
}

/**
 * 阿里云号码认证服务（PNVS）短信认证：调用 dypnsapi 的 SendSmsVerifyCode。
 * 使用系统赠送的签名与模板，个人实名认证即可接入，无需企业资质报备。
 * 验证码由本地生成并通过 TemplateParam 直接下发，校验仍由本地 SQLite 完成。
 */
@Component
class AliyunSmsSender(
    private val props: SmsProperties,
    private val mapper: ObjectMapper
) : SmsSender {

    private val log = LoggerFactory.getLogger(javaClass)
    private val client = HttpClient.newBuilder().build()
    private val timestampFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneOffset.UTC)

    override fun send(phone: String, code: String, templateCode: String): String? {
        if (!props.configured) {
            log.warn("[SMS-DEV] 未配置阿里云短信认证参数，验证码不实际发送。phone={}, code={}", phone, code)
            return code
        }
        if (props.devMode) {
            log.warn("[SMS-DEV] 开发模式：验证码不实际发送。phone={}, code={}", phone, code)
            return code
        }
        try {
            val params = linkedMapOf<String, String>()

            // 阿里云 RPC 公共参数
            params["Action"] = "SendSmsVerifyCode"
            params["Version"] = "2017-05-25"
            params["Format"] = "JSON"
            params["AccessKeyId"] = props.accessKeyId
            params["Timestamp"] = timestampFormatter.format(Instant.now())
            params["SignatureNonce"] = UUID.randomUUID().toString()
            params["SignatureMethod"] = "HMAC-SHA1"
            params["SignatureVersion"] = "1.0"
            params["RegionId"] = props.regionId

            // 业务参数
            params["PhoneNumber"] = phone
            params["CountryCode"] = "86"
            params["SignName"] = props.signName
            params["TemplateCode"] = templateCode.ifBlank { props.templateCode }
            params["TemplateParam"] = buildTemplateParam(code)
            params["CodeLength"] = code.length.toString()
            params["ValidTime"] = props.ttlSeconds.toString()
            params["Interval"] = props.intervalSeconds.toString()
            params["DuplicatePolicy"] = "1"
            params["CodeType"] = "1"
            params["ReturnVerifyCode"] = "false"
            if (props.schemeName.isNotBlank()) params["SchemeName"] = props.schemeName
            if (props.outId.isNotBlank()) params["OutId"] = props.outId

            val canonical = canonicalQuery(params)
            val signature = sign(canonical, props.accessKeySecret)
            val url = "https://dypnsapi.aliyuncs.com/?$canonical&Signature=${percentEncode(signature)}"

            val request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build()
            val response = client.send(request, HttpResponse.BodyHandlers.ofString())
            val root = mapper.readTree(response.body())
            val resultCode = root.path("Code").asText("")
            val success = root.path("Success").asBoolean(false)
            if (!success || resultCode != "OK") {
                val message = root.path("Message").asText("短信发送失败")
                log.error("阿里云短信认证发送失败: code={} message={} body={}", resultCode, message, response.body())
                throw AppException(ErrorCode.SMS_SEND_FAILED, "短信发送失败：$message")
            }
            log.info("短信验证码已发送 phone={}", maskPhone(phone))
            return null
        } catch (e: AppException) {
            throw e
        } catch (e: Exception) {
            log.error("阿里云短信认证请求异常", e)
            throw AppException(ErrorCode.SMS_SEND_FAILED, "短信发送失败，请稍后重试")
        }
    }

    /** 验证码直接写入模板参数；阿里云只负责下发，核验由本地 SQLite 完成。 */
    private fun buildTemplateParam(code: String): String {
        val parts = mutableListOf(
            "${mapper.writeValueAsString(props.codeParamName)}:${mapper.writeValueAsString(code)}"
        )
        val extra = props.extraTemplateParams.trim()
        if (extra.startsWith("{") && extra.endsWith("}")) {
            val inner = extra.removePrefix("{").removeSuffix("}").trim()
            if (inner.isNotEmpty()) parts.add(inner)
        }
        return "{${parts.joinToString(",")}}"
    }

    private fun canonicalQuery(params: Map<String, String>): String =
        params.entries.sortedBy { it.key }
            .joinToString("&") { (key, value) -> "${percentEncode(key)}=${percentEncode(value)}" }

    private fun sign(canonicalQuery: String, accessKeySecret: String): String {
        val stringToSign = listOf("GET", percentEncode("/"), percentEncode(canonicalQuery))
            .joinToString("&")
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec("$accessKeySecret&".toByteArray(Charsets.UTF_8), "HmacSHA1"))
        return Base64.getEncoder().encodeToString(mac.doFinal(stringToSign.toByteArray(Charsets.UTF_8)))
    }

    /** 阿里云 RPC 签名要求 RFC3986 编码：空格 %20，星号 %2A，波浪号保持原样。 */
    private fun percentEncode(value: String): String =
        URLEncoder.encode(value, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")

    private fun maskPhone(phone: String): String =
        if (phone.length == 11) "${phone.substring(0, 3)}****${phone.substring(7)}" else "****"
}
