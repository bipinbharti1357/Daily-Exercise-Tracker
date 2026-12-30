package com.example.dailyexercisetracker.data.repository

import androidx.room.withTransaction
import com.example.dailyexercisetracker.data.local.dao.ExerciseDao
import com.example.dailyexercisetracker.data.local.database.AppDatabase
import com.example.dailyexercisetracker.data.local.entity.ExerciseEntity
import com.example.dailyexercisetracker.data.mapper.toDomain
import com.example.dailyexercisetracker.domain.model.Exercise
import com.example.dailyexercisetracker.domain.model.ExerciseTemplate
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.domain.repository.DateProvider
import com.example.dailyexercisetracker.domain.repository.ExerciseRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class ExerciseRepositoryImpl @Inject constructor(
    private val database: AppDatabase,
    private val exerciseDao: ExerciseDao,
    private val synchronizer: DailyProgressSynchronizer,
    private val dateProvider: DateProvider,
) : ExerciseRepository {

    override fun observeExercises(): Flow<List<Exercise>> =
        exerciseDao.observeExercises()
            .map { entities -> entities.map { it.toDomain() } }
            .distinctUntilChanged()

    override suspend fun getExercises(): List<Exercise> =
        exerciseDao.getExercises().map { it.toDomain() }

    override suspend fun addExercise(
        name: String,
        targetCount: Int,
        type: ExerciseType,
        imageName: String?,
    ) = editAndSyncToday {
        val nextOrder = (exerciseDao.getExercises().maxOfOrNull { it.displayOrder } ?: -1) + 1
        exerciseDao.insert(
            ExerciseTemplate(name, targetCount, type).toEntity(nextOrder).copy(imageName = imageName),
        )
    }

    override suspend fun updateExercise(
        id: Long,
        name: String,
        targetCount: Int,
        type: ExerciseType,
        imageName: String?,
    ) = editExercise(id) {
        it.copy(
            name = name,
            targetCount = targetCount,
            exerciseType = type.name,
            imageName = imageName,
        )
    }

    override suspend fun setActive(id: Long, isActive: Boolean) =
        editExercise(id) { it.copy(isActive = isActive) }

    override suspend fun deleteExercise(id: Long) =
        editExercise(id) { it.copy(isDeleted = true, imageName = null) }

    override suspend fun reorder(orderedIds: List<Long>) = database.withTransaction {
        val position = orderedIds.withIndex().associate { (index, id) -> id to index }
        val reordered = exerciseDao.getExercises()
            .sortedBy { position[it.id] ?: Int.MAX_VALUE }
            .mapIndexed { index, exercise -> exercise.copy(displayOrder = index) }
        exerciseDao.updateAll(reordered)
    }

    // Deleted exercises keep their rows, so an empty table really does mean "first launch",
    // even if the user has removed every exercise.
    override suspend fun initializeIfFirstLaunch(defaults: List<ExerciseTemplate>) =
        database.withTransaction {
            if (exerciseDao.getAllIncludingDeleted().isEmpty()) {
                exerciseDao.insertAll(defaults.mapIndexed { index, item -> item.toEntity(index) })
            }
        }

    override suspend fun restoreDefaults(defaults: List<ExerciseTemplate>) = editAndSyncToday {
        // Reuse rows with a matching name, preferring visible ones, so today's progress survives.
        val existing = exerciseDao.getAllIncludingDeleted().sortedBy { it.isDeleted }
        val reusedIds = mutableSetOf<Long>()
        defaults.forEachIndexed { index, item ->
            val match = existing.firstOrNull {
                it.id !in reusedIds && it.name.equals(item.name, ignoreCase = true)
            }
            if (match == null) {
                exerciseDao.insert(item.toEntity(index))
            } else {
                reusedIds += match.id
                exerciseDao.update(item.toEntity(index).copy(id = match.id, imageName = match.imageName))
            }
        }
        exerciseDao.updateAll(
            existing.filter { it.id !in reusedIds && !it.isDeleted }
                .map { it.copy(isDeleted = true, imageName = null) },
        )
    }

    private suspend fun editExercise(id: Long, edit: (ExerciseEntity) -> ExerciseEntity) =
        editAndSyncToday {
            exerciseDao.getExercise(id)?.let { exerciseDao.update(edit(it)) }
        }

    private suspend fun editAndSyncToday(edit: suspend () -> Unit) = database.withTransaction {
        edit()
        synchronizer.sync(dateProvider.today())
    }

    private fun ExerciseTemplate.toEntity(displayOrder: Int) = ExerciseEntity(
        name = name,
        targetCount = targetCount,
        exerciseType = type.name,
        displayOrder = displayOrder,
        isActive = true,
    )
}
