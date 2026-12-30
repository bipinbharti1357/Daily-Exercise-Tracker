package com.example.dailyexercisetracker.data.local.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Tasks used to repeat daily and now belong to one date. Existing tasks move to the day they were
 * last ticked, or to today when they were not ticked.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE daily_tasks RENAME TO daily_tasks_old")
        db.execSQL(
            "CREATE TABLE daily_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "title TEXT NOT NULL, date TEXT NOT NULL, isCompleted INTEGER NOT NULL)",
        )
        db.execSQL(
            "INSERT INTO daily_tasks (id, title, date, isCompleted) " +
                "SELECT id, title, COALESCE(completedDate, date('now', 'localtime')), " +
                "completedDate IS NOT NULL FROM daily_tasks_old",
        )
        db.execSQL("DROP TABLE daily_tasks_old")
        db.execSQL("CREATE INDEX index_daily_tasks_date ON daily_tasks (date)")
    }
}
