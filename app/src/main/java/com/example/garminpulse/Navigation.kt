package com.example.garminpulse

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.garminpulse.ui.main.ActivityDetailScreenRoute
import com.example.garminpulse.ui.main.GarminPulseViewModel
import com.example.garminpulse.ui.main.MainScreen
import com.example.garminpulse.ui.main.MetricDetailScreenRoute

@Composable
fun MainNavigation() {
    val context = LocalContext.current
    val pulseViewModel: GarminPulseViewModel = viewModel {
        GarminPulseViewModel(context)
    }
    val backStack = rememberNavBackStack(Main)

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeLastOrNull()
            }
        },
        entryProvider = entryProvider {
            entry<Main> {
                MainScreen(
                    onItemClick = { navKey -> backStack.add(navKey) },
                    modifier = Modifier.fillMaxSize(),
                    pulseViewModel = pulseViewModel,
                )
            }
            entry<MetricDetailNavKey> { navKey ->
                MetricDetailScreenRoute(
                    metricName = navKey.metricName,
                    pulseViewModel = pulseViewModel,
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            entry<ActivityDetailNavKey> { navKey ->
                ActivityDetailScreenRoute(
                    activityId = navKey.activityId,
                    pulseViewModel = pulseViewModel,
                    onBack = {
                        if (backStack.size > 1) {
                            backStack.removeLastOrNull()
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        },
    )
}
