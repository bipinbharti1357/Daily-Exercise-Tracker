package com.example.dailyexercisetracker.presentation

import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.presentation.exercise.ExercisesEvent
import com.example.dailyexercisetracker.presentation.exercise.ImageSelector
import com.example.dailyexercisetracker.presentation.theme.ExerciseTrackerTheme
import com.example.dailyexercisetracker.testutil.FileProviderResetRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

// Tests the photo section alone: text fields inside a dialog never become idle under Robolectric.
@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class ExerciseEditorPhotoTest {
    @get:Rule
    val fileProviderReset = FileProviderResetRule()

    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<ExercisesEvent>()

    /** Stands in for the camera app. */
    private class FakeCamera(private val photoSaved: Boolean) : ActivityResultRegistry(), ActivityResultRegistryOwner {
        var requestedUri: String? = null
        override val activityResultRegistry = this

        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            check(contract is ActivityResultContracts.TakePicture)
            requestedUri = input.toString()
            dispatchResult(requestCode, photoSaved)
        }
    }

    private fun show(camera: FakeCamera, hasCamera: Boolean = true) {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        shadowOf(context.packageManager).setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, hasCamera)
        compose.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides camera) {
                ExerciseTrackerTheme(darkTheme = false) {
                    ImageSelector(image = null, isUnreadable = false) { events += it }
                }
            }
        }
    }

    @Test
    fun takenPhotoIsAddedToTheExercise() {
        val camera = FakeCamera(photoSaved = true)
        show(camera)

        compose.onNodeWithText("Take photo").performClick()
        compose.waitForIdle()

        assertEquals(listOf(ExercisesEvent.ImagePicked(camera.requestedUri!!)), events)
    }

    @Test
    fun cancellingTheCameraChangesNothing() {
        show(FakeCamera(photoSaved = false))

        compose.onNodeWithText("Take photo").performClick()
        compose.waitForIdle()

        assertEquals(emptyList<ExercisesEvent>(), events)
    }

    @Test
    fun cameraIsNotOfferedWithoutOne() {
        show(FakeCamera(photoSaved = false), hasCamera = false)

        compose.onNodeWithText("Take photo").assertDoesNotExist()
        compose.onNodeWithText("Choose photo").assertExists()
    }
}
