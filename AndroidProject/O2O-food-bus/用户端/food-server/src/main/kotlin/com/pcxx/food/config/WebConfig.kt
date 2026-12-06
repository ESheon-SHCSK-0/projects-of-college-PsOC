package com.pcxx.food.config

import com.pcxx.food.common.TraceContext
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.web.filter.OncePerRequestFilter
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.io.File
import java.util.UUID

@Configuration
class WebConfig(private val appProperties: AppProperties) : WebMvcConfigurer {

    /** 商家端上传的图片与点餐端共用同一目录，两个端口均可直接访问。 */
    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        val dir = File(appProperties.upload.dir).absoluteFile
        dir.mkdirs()
        registry.addResourceHandler("/uploads/**")
            .addResourceLocations("file:${dir.absolutePath}/")
            .setCachePeriod(3600)
    }

    override fun addCorsMappings(registry: CorsRegistry) {
        // 显式来源；当配置为 * 时仅允许开发用途（生产应替换为具体来源）
        val origins = appProperties.allowedOriginList().toTypedArray()
        registry.addMapping("/api/**")
            .allowedOrigins(*origins)
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .exposedHeaders("X-Trace-Id")
            .allowCredentials(false)
            .maxAge(3600)
    }

    /** 请求 ID + 结构化访问日志；绝不以非法字符污染日志。 */
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    fun traceFilter() = object : OncePerRequestFilter() {
        private val log = LoggerFactory.getLogger("ACCESS")

        override fun doFilterInternal(req: HttpServletRequest, res: HttpServletResponse, chain: FilterChain) {
            val traceId = req.getHeader("X-Trace-Id")?.takeIf { it.matches(Regex("[A-Za-z0-9-]{1,64}")) }
                ?: UUID.randomUUID().toString()
            TraceContext.set(traceId)
            res.setHeader("X-Trace-Id", traceId)
            val start = System.currentTimeMillis()
            try {
                chain.doFilter(req, res)
            } finally {
                val cost = System.currentTimeMillis() - start
                log.info(
                    "event=request method={} uri={} status={} cost_ms={} traceId={} user={}",
                    req.method, sanitize(req.requestURI), res.status, cost, traceId,
                    req.getAttribute("authUser") ?: "-"
                )
                TraceContext.clear()
            }
        }

        private fun sanitize(uri: String): String = uri.replace(Regex("/\\d+"), "/{id}")
    }
}
