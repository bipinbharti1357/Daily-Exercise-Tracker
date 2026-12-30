package com.example.dailyexercisetracker.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.data.local.database.AppDatabase
import com.example.dailyexercisetracker.testutil.TODAY
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class)
class DailyTaskRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        AppDatabase::class.java,
    ).build()
    private val repository = DailyTaskRepositoryImpl(database.dailyTaskDao())

    @After
    fun close() = database.close()

    private suspend fun tasks(daysFromToday: Long = 0) =
        repository.observeTasks(TODAY.plusDays(daysFromToday)).first()

    @Test
    fun tasksBelongToOneDay() = runTest {
        repository.addTask("Read", TODAY)
        repository.addTask("Pack", TODAY.plusDays(1))

        repository.setCompleted(tasks().single().id, true)

        assertEquals(listOf("Read" to true), tasks().map { it.title to it.isCompleted })
        assertEquals(listOf("Pack" to false), tasks(daysFromToday = 1).map { it.title to it.isCompleted })
        repository.setCompleted(tasks().single().id, false)
        assertEquals(false, tasks().single().isCompleted)
    }

    @Test
    fun renamingKeepsCompletionAndDeletingRemovesOnlyThatTask() = runTest {
        repository.addTask("Read", TODAY)
        repository.addTask("Stretch", TODAY)
        val (first, second) = tasks()
        repository.setCompleted(first.id, true)

        repository.renameTask(first.id, "Read a book")
        assertEquals(first.copy(title = "Read a book", isCompleted = true), tasks().first())

        repository.deleteTask(first.id)
        assertEquals(listOf(second), tasks())
    }
}
