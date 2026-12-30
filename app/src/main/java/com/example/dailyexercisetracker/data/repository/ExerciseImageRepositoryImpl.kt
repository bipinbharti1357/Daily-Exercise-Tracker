package com.example.dailyexercisetracker.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.core.net.toUri
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.dailyexercisetracker.domain.repository.ExerciseImageRepository
import com.example.dailyexercisetracker.utils.cameraPhotoDirectory
import com.example.dailyexercisetracker.utils.exerciseImageDirectory
import com.example.dailyexercisetracker.utils.exerciseImageFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ExerciseImageRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : ExerciseImageRepository {

    // Stores a reduced copy: access to the picked photo is temporary, and originals can be huge.
    override suspend fun import(uri: String): String? {
        val request = ImageRequest.Builder(context)
            .data(uri.toUri())
            .size(MAX_SIZE_PX)
            .allowHardware(false)
            .build()
        val image = (context.imageLoader.execute(request) as? SuccessResult)?.image ?: return null
        return withContext(Dispatchers.IO) {
            val name = "${UUID.randomUUID()}.webp"
            val file = exerciseImageFile(context, name)
            try {
                exerciseImageDirectory(context).mkdirs()
                val written = file.outputStream().use { image.toBitmap().compress(webp(), QUALITY, it) }
                if (written) name else null.also { file.delete() }
            } catch (_: IOException) {
                file.delete()
                null
            }
        }
    }

    override suspend fun deleteAllExcept(imageNames: Set<String>) = withContext(Dispatchers.IO) {
        exerciseImageDirectory(context).listFiles().orEmpty()
            .filter { it.name !in imageNames }
            .forEach { it.delete() }
        // Runs after a save, when any camera shot has already been copied.
        cameraPhotoDirectory(context).listFiles().orEmpty().forEach { it.delete() }
    }

    @Suppress("DEPRECATION")
    private fun webp(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }

    private companion object {
        const val MAX_SIZE_PX = 1024
        const val QUALITY = 85
    }
}
