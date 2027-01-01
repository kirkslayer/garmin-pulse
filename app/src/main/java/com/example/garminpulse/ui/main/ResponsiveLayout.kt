package com.example.garminpulse.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ScreenSizeClass {
    COMPACT,  // < 600 dp (Smartphone Hochformat)
    MEDIUM,   // 600..839 dp (Kompaktes Tablet / Querformat)
    EXPANDED, // >= 840 dp (Tablet Querformat / Großes Tablet)
}

@Composable
fun rememberScreenSizeClass(): ScreenSizeClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp >= 840 -> ScreenSizeClass.EXPANDED
        widthDp >= 600 -> ScreenSizeClass.MEDIUM
        else -> ScreenSizeClass.COMPACT
    }
}

@Composable
fun isTabletWidth(): Boolean = LocalConfiguration.current.screenWidthDp >= 600

@Composable
fun isExpandedTabletWidth(): Boolean = LocalConfiguration.current.screenWidthDp >= 840

@Composable
fun AdaptiveTwoPane(
    isTwoPane: Boolean,
    horizontalSpacing: Dp = 16.dp,
    verticalSpacing: Dp = 14.dp,
    leftWeight: Float = 1f,
    rightWeight: Float = 1f,
    modifier: Modifier = Modifier,
    left: @Composable ColumnScope.() -> Unit,
    right: @Composable ColumnScope.() -> Unit,
) {
    if (isTwoPane) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        ) {
            Column(
                modifier = Modifier.weight(leftWeight),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                content = left,
            )
            Column(
                modifier = Modifier.weight(rightWeight),
                verticalArrangement = Arrangement.spacedBy(verticalSpacing),
                content = right,
            )
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            left()
            right()
        }
    }
}

@Composable
fun AdaptiveTwoColumnCards(
    isTwoColumn: Boolean,
    horizontalSpacing: Dp = 14.dp,
    verticalSpacing: Dp = 14.dp,
    modifier: Modifier = Modifier,
    cards: List<@Composable () -> Unit>,
) {
    if (!isTwoColumn) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            cards.forEach { it() }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        ) {
            cards.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        pair[0]()
                    }
                    if (pair.size > 1) {
                        Box(modifier = Modifier.weight(1f)) {
                            pair[1]()
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
