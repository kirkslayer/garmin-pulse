package com.example.garminpulse

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object Main : NavKey

@Serializable
data class MetricDetailNavKey(val metricName: String) : NavKey

@Serializable
data class ActivityDetailNavKey(val activityId: Long) : NavKey
