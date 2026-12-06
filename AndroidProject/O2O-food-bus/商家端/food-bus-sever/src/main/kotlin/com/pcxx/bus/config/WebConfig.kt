package com.pcxx.bus.config

import org.springframework.context.annotation.Configuration
import org.springframework.web.servlet.config.annotation.CorsRegistry
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer
import java.io.File

@Configuration
class WebConfig(private val appProperties: AppProperties) : WebMvcConfigurer {

    override fun addResourceHandlers(registry: ResourceHandlerRegistry) {
        val dir = File(appProperties.upload.dir).absoluteFile
        dir.mkdirs()
        registry.addResourceHandler("/uploads/**")
            .addResourceLocations("file:${dir.absolutePath}/")
            .setCachePeriod(3600)
    }

    override fun addCorsMappings(registry: CorsRegistry) {
        val origins = appProperties.cors.list().toTypedArray()
        registry.addMapping("/api/**")
            .allowedOrigins(*origins)
            .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(false)
            .maxAge(3600)
    }
}
