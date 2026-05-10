package com.prathamngundikere.paryavarankavalu

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

fun compressImage(imageFile: File, maxSizeKB: Int = 500): File {
    var bitmap = BitmapFactory.decodeFile(imageFile.absolutePath)
    var quality = 100
    var stream = ByteArrayOutputStream()

    // Scale down if the image is too large
    val maxWidth = 1080
    if (bitmap.width > maxWidth) {
        val ratio = bitmap.height.toFloat() / bitmap.width.toFloat()
        bitmap = Bitmap.createScaledBitmap(bitmap, maxWidth, (maxWidth * ratio).toInt(), true)
    }

    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)

    // Reduce quality iteratively until under the 500KB limit
    while (stream.toByteArray().size / 1024 > maxSizeKB && quality > 10) {
        stream.reset()
        quality -= 10
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
    }

    val compressedFile = File(imageFile.parent, "compressed_${imageFile.name}")
    val fos = FileOutputStream(compressedFile)
    fos.write(stream.toByteArray())
    fos.flush()
    fos.close()

    return compressedFile
}