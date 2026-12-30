package com.example.dailyexercisetracker.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyexercisetracker.data.local.database.AppDatabase
import com.example.dailyexercisetracker.data.local.database.MIGRATION_3_4
import com.example.dailyexercisetracker.data.local.entity.DailyTaskEntity
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = android.app.Application::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun version1DataSurvivesTheUpgrade() = runTest {
        createDatabase(version = 1).use { db ->
            db.execSQL("INSERT INTO exercises VALUES (1, 'Stick', 50, 'REPS', 0, 1, 0)")
            db.execSQL(
                "INSERT INTO daily_exercise_progress VALUES (1, 1, '2026-03-10', 30, 0, 50, 'REPS', 1)",
            )
        }

        val database = openCurrent()
        val row = database.dailyExerciseProgressDao().observeBetween("2026-03-10", "2026-03-10").first().single()
        database.dailyTaskDao().insert(DailyTaskEntity(title = "Read", date = "2026-03-10"))
        val tasks = database.dailyTaskDao().observeTasks("2026-03-10").first()
        database.close()

        assertEquals("Stick", row.name)
        assertEquals(30, row.progress.completedCount)
        assertNull(row.imageName)
        assertEquals(listOf("Read"), tasks.map { it.title })
    }

    @Test
    fun repeatingTasksMoveToASingleDay() = runTest {
        createDatabase(version = 3).use { db ->
            db.execSQL("INSERT INTO daily_tasks VALUES (1, 'Read', '2026-03-10')")
            db.execSQL("INSERT INTO daily_tasks VALUES (2, 'Stretch', NULL)")
        }

        val database = openCurrent()
        val ticked = database.dailyTaskDao().observeTasks("2026-03-10").first()
        val unticked = database.dailyTaskDao().observeTasks(LocalDate.now().toString()).first()
        database.close()

        assertEquals(listOf("Read" to true), ticked.map { it.title to it.isCompleted })
        assertEquals(listOf("Stretch" to false), unticked.map { it.title to it.isCompleted })
    }

    private fun openCurrent() = Room.databaseBuilder(context, AppDatabase::class.java, NAME)
        .addMigrations(MIGRATION_3_4)
        .build()

    /** Builds the old database from the schema Room exported for [version]. */
    private fun createDatabase(version: Int): SQLiteDatabase {
        val json = File("schemas/${AppDatabase::class.java.name}/$version.json").readText()
        val schema = JSONObject(json).getJSONObject("database")
        val file = context.getDatabasePath(NAME).apply { parentFile?.mkdirs() }
        val db = SQLiteDatabase.openOrCreateDatabase(file, null)
        val entities = schema.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            db.execSQL(entity.getString("createSql").replace(TABLE_PLACEHOLDER, table))
            val indices = entity.optJSONArray("indices") ?: continue
            for (j in 0 until indices.length()) {
                db.execSQL(indices.getJSONObject(j).getString("createSql").replace(TABLE_PLACEHOLDER, table))
            }
        }
        val setup = schema.getJSONArray("setupQueries")
        for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
        db.version = version
        return db
    }

    private companion object {
        const val NAME = "migration-test.db"
        const val TABLE_PLACEHOLDER = "\${TABLE_NAME}"
    }
}
