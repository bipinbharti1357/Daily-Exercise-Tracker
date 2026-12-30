package com.example.dailyexercisetracker.presentation.components

import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.example.dailyexercisetracker.utils.exerciseImageFile

/** An exercise's stored photo. Decorative: the exercise name is always shown next to it. */
@Composable
fun StoredExerciseImage(imageName: String, modifier: Modifier = Modifier) {
    ExerciseImage(exerciseImageFile(LocalContext.current, imageName), modifier)
}

/** Any image source Coil supports, such as a file or a content URI string. */
@Composable
fun ExerciseImage(source: Any, modifier: Modifier = Modifier) {
    AsyncImage(
        model = source,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}
