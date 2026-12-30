package com.example.dailyexercisetracker.utils

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

fun exerciseImageDirectory(context: Context): File = File(context.filesDir, "exercise_images")

fun exerciseImageFile(context: Context, imageName: String): File =
    File(exerciseImageDirectory(context), imageName)

/** Full-size camera shots wait here until the exercise is saved. */
fun cameraPhotoDirectory(context: Context): File = File(context.cacheDir, "camera")

/** A new, empty location that the camera app may write one photo to. */
fun newCameraPhotoUri(context: Context): Uri {
    val directory = cameraPhotoDirectory(context).apply { mkdirs() }
    val file = File(directory, "${UUID.randomUUID()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
