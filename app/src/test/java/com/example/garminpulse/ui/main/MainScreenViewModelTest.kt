package com.example.garminpulse.ui.main

import com.example.garminpulse.data.AiCoachEngine
import com.example.garminpulse.data.DailyHealthSummary
import com.example.garminpulse.data.DataRepository
import com.example.garminpulse.data.FitWorkoutEncoder
import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Test

class MainScreenViewModelTest {
    @Test
    fun uiState_initiallyLoading() = runTest {
        val viewModel = MainScreenViewModel(FakeMyModelRepository())
        assertEquals(viewModel.uiState.first(), MainScreenUiState.Loading)
    }

    @Test
    fun aiCoachAndFitEncoder_generatesValidGarminFitWorkoutBinary() {
        val today = DailyHealthSummary.empty().copy(
            restingHeartRate = 48,
            maxHrConfigured = 187,
            hrZoneFloors = listOf(111, 133, 151, 159, 163),
            trainingReadinessScore = 80,
            hrvStatus = "BALANCED",
            sleepScore = 82,
        )
        val workout = AiCoachEngine.generatePersonalizedWorkout(
            todayHealth = today,
            history = listOf(today),
            recentActivities = emptyList(),
            focus = AiCoachEngine.TrainingFocus.VO2MAX_INTERVALS,
        )
        assertTrue(workout.steps.size >= 5)

        val fitBytes = FitWorkoutEncoder.encodeWorkoutToFitBytes(workout)
        assertTrue(fitBytes.size > 60)
        // Verify 14-byte FIT header and ".FIT" ASCII signature at bytes 8..11
        assertEquals(14, fitBytes[0].toInt())
        val signature = String(fitBytes.copyOfRange(8, 12), Charsets.US_ASCII)
        assertEquals(".FIT", signature)
    }
}

private class FakeMyModelRepository : DataRepository {
    override val data: Flow<List<String>> = flow { emit(listOf("Sample")) }
}
