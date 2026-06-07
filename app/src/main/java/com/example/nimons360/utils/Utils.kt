package com.example.nimons360.utils

import android.content.Context
import android.net.Uri
import java.io.File

private const val PHOTO_DIR_NAME = "favorite_location_photos"

fun createPhotoFile(context: Context): File {
    val photosDir = File(context.filesDir, PHOTO_DIR_NAME)
    if (!photosDir.exists()) photosDir.mkdirs()

    return File(
        photosDir,
        "camera_${System.currentTimeMillis()}.jpg"
    )
}

fun copyGalleryPhotoToAppStorage(context: Context, sourceUri: Uri): String {
    val photosDir = File(context.filesDir, PHOTO_DIR_NAME)
    if (!photosDir.exists()) photosDir.mkdirs()

    val fileName = "photo_${System.currentTimeMillis()}.jpg"
    val destFile = File(photosDir, fileName)

    context.contentResolver.openInputStream(sourceUri).use { input ->
        destFile.outputStream().use { output ->
            input?.copyTo(output) ?: error("Cannot open input stream")
        }
    }

    return destFile.absolutePath
}
