package com.example.dailyexercisetracker.testutil

import androidx.core.content.FileProvider
import org.junit.rules.ExternalResource

/**
 * FileProvider caches its directories for the life of the process, while Robolectric gives every
 * test new ones. Clearing the cache keeps tests independent of each other.
 */
class FileProviderResetRule : ExternalResource() {
    override fun before() {
        val cache = FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }
        (cache.get(null) as MutableMap<*, *>).clear()
    }
}
