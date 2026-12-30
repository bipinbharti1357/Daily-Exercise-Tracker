package com.example.dailyexercisetracker.domain.repository

/** Keeps the app's own copies of exercise photos. */
interface ExerciseImageRepository {
    /** Copies the image at [uri] and returns its stored name, or null if it cannot be read. */
    suspend fun import(uri: String): String?

    suspend fun deleteAllExcept(imageNames: Set<String>)
}
