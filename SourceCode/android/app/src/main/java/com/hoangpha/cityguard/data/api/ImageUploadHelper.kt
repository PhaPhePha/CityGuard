package com.hoangpha.cityguard.data.api

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

internal data class PreparedUploadImage(
    val bytes: ByteArray,
    val mimeType: String,
    val filename: String
)

/** Nén ảnh về dưới ngưỡng dung lượng tối đa bằng cách giảm độ phân giải và chất lượng JPEG. */
internal fun compressImageToMaxBytes(
    bytes: ByteArray,
    maxBytes: Int,
    maxSide: Int
): ByteArray {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        error("Ảnh đính kèm không hợp lệ")
    }

    var sample = 1
    while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        ?: error("Không thể giải mã ảnh đính kèm")

    try {
        var quality = 85
        var result: ByteArray
        do {
            result = ByteArrayOutputStream().use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                    error("Không thể nén ảnh đính kèm")
                }
                output.toByteArray()
            }
            quality -= 10
        } while (result.size > maxBytes && quality >= 45)

        if (result.size > maxBytes) {
            error("Ảnh quá lớn, vui lòng chọn ảnh khác")
        }
        return result
    } finally {
        bitmap.recycle()
    }
}
