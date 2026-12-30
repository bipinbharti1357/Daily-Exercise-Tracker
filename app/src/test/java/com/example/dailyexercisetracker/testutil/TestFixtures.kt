package com.example.dailyexercisetracker.testutil

import com.example.dailyexercisetracker.domain.model.Exercise
import com.example.dailyexercisetracker.domain.model.ExerciseProgress
import com.example.dailyexercisetracker.domain.model.ExerciseType
import com.example.dailyexercisetracker.domain.repository.DateProvider
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

val TODAY: LocalDate = LocalDate.of(2026, 3, 10)

class FakeDateProvider(initial: LocalDate = TODAY) : DateProvider {
    val date = MutableStateFlow(initial)
    override fun today(): LocalDate = date.value
    override fun observeToday(): Flow<LocalDate> = date
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

fun progress(
    id: Long = 1,
    completed: Int = 0,
    target: Int = 50,
    name: String = "Exercise $id",
    type: ExerciseType = ExerciseType.REPS,
) = ExerciseProgress(id, name, type, target, completed)

fun exercise(id: Long, name: String = "Exercise $id") =
    Exercise(id, name, 20, ExerciseType.REPS, id.toInt(), isActive = true)
