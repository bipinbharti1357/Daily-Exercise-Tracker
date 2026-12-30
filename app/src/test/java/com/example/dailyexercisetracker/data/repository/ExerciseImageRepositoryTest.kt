package com.example.dailyexercisetracker.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.testutil.FileProviderResetRule
import com.example.dailyexercisetracker.utils.cameraPhotoDirectory
import com.example.dailyexercisetracker.utils.exerciseImageDirectory
import com.example.dailyexercisetracker.utils.exerciseImageFile
import com.example.dailyexercisetracker.utils.newCameraPhotoUri
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExerciseImageRepositoryTest {
    @get:Rule
    val fileProviderReset = FileProviderResetRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val repository = ExerciseImageRepositoryImpl(context)

    @Test
    fun importStoresAReducedCopy() = runTest {
        val source = context.cacheDir.resolve("photo.jpg")
        source.outputStream().use {
            Bitmap.createBitmap(3000, 1500, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }

        val name = repository.import(source.toUri().toString())!!

        val stored = BitmapFactory.decodeFile(exerciseImageFile(context, name).path)
        assertEquals(1024 to 512, stored.width to stored.height)
    }

    @Test
    fun unreadableImageIsRejectedAndLeavesNothingBehind() = runTest {
        val source = context.cacheDir.resolve("broken.jpg").apply { writeText("not an image") }

        assertNull(repository.import(source.toUri().toString()))
        assertEquals(0, exerciseImageDirectory(context).listFiles().orEmpty().size)
    }

    @Test
    fun onlyUnusedImagesAreDeleted() = runTest {
        exerciseImageDirectory(context).mkdirs()
        listOf("a.webp", "b.webp").forEach { exerciseImageFile(context, it).writeText("x") }

        repository.deleteAllExcept(setOf("a.webp"))

        assertEquals(listOf("a.webp"), exerciseImageDirectory(context).list()?.toList())
    }

    @Test
    fun cameraShotIsImportedThenCleanedUp() = runTest {
        val uri = newCameraPhotoUri(context)
        context.contentResolver.openOutputStream(uri)!!.use {
            Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }

        val name = repository.import(uri.toString())!!
        repository.deleteAllExcept(setOf(name))

        assertEquals(listOf(name), exerciseImageDirectory(context).list()?.toList())
        assertEquals(0, cameraPhotoDirectory(context).list()?.size)
    }
}
