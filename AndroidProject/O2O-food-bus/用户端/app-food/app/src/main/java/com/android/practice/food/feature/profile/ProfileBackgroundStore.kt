package com.android.practice.food.feature.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

/**
 * 主页背景图本地存储：从系统相册选图后压缩保存到应用私有目录，
 * 不上传服务器，换设备/重装 APP 后恢复默认渐变背景。
 */
object ProfileBackgroundStore {

    private const val FILE_NAME = "profile_background.jpg"
    private const val MAX_SIDE = 2048

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun save(context: Context, uri: Uri) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        // ImageDecoder 会自动处理 EXIF 旋转；大图等比缩小，避免占用过多内存
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = max(info.size.width, info.size.height) / MAX_SIDE.toFloat()
            if (scale > 1f) {
                decoder.setTargetSize(
                    (info.size.width / scale).toInt().coerceAtLeast(1),
                    (info.size.height / scale).toInt().coerceAtLeast(1)
                )
            }
        }
        FileOutputStream(file(context)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
    }

    fun clear(context: Context) {
        file(context).delete()
    }
}
