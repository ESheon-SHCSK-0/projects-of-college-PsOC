package com.pcxx.bus.controller

import com.pcxx.bus.common.ApiResponse
import com.pcxx.bus.common.AppException
import com.pcxx.bus.common.ErrorCode
import com.pcxx.bus.config.AppProperties
import com.pcxx.bus.domain.UploadVo
import com.pcxx.bus.security.MerchantContext
import com.pcxx.bus.service.OssUploader
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.multipart.MultipartFile
import java.io.File
import java.util.UUID

/** 商家端上传店铺相册图片；与点餐端共用 upload 目录，返回相对路径供两端拼接自己的 API 地址。 */
@RestController
class UploadController(private val props: AppProperties, private val ossUploader: OssUploader) {

    @PostMapping("/api/merchant/uploads")
    fun upload(@RequestParam("file") file: MultipartFile): ApiResponse<UploadVo> {
        MerchantContext.get()
        if (file.isEmpty) throw AppException(ErrorCode.VALIDATION_FAILED, "图片不能为空")
        val type = file.contentType.orEmpty()
        if (!type.startsWith("image/")) throw AppException(ErrorCode.VALIDATION_FAILED, "只能上传图片")
        if (file.size > 12L * 1024 * 1024) throw AppException(ErrorCode.VALIDATION_FAILED, "单张图片不能超过 12MB")

        val ext = when (type) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/heic", "image/heif" -> "heic"
            else -> "jpg"
        }
        val name = "${UUID.randomUUID()}.$ext"
        if (ossUploader.isEnabled()) {
            val url = ossUploader.upload(file.bytes, "uploads/$name")
            return ApiResponse.ok(UploadVo(url))
        }
        val dir = File(props.upload.dir).absoluteFile.apply { mkdirs() }
        file.transferTo(File(dir, name))
        return ApiResponse.ok(UploadVo("/uploads/$name"))
    }
}
