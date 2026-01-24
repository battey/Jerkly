package com.jerkly.detector.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jerkly.detector.processing.PhoneOrientation
import com.jerkly.detector.processing.TopJerkTracker
import com.jerkly.detector.viewmodel.MeasurementMode
import com.jerkly.detector.viewmodel.TripViewModel
import com.jerkly.detector.viewmodel.UiState
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: TripViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showHelpDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Jerkly") },
                actions = {
                    IconButton(onClick = { showHelpDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Help")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Orientation Selector
            item {
                OrientationSelector(
                    selectedOrientation = uiState.phoneOrientation,
                    onOrientationSelected = { viewModel.setPhoneOrientation(it) },
                    enabled = !uiState.isRunning
                )
            }

            // Mode Selector
            item {
                ModeSelector(
                    selectedMode = uiState.measurementMode,
                    onModeSelected = { viewModel.setMeasurementMode(it) },
                    enabled = !uiState.isRunning
                )
            }

            // Start/Stop Button
            item {
                Button(
                    onClick = {
                        if (uiState.isRunning) {
                            viewModel.stopTrip()
                        } else {
                            viewModel.startTrip()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (uiState.isRunning) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (uiState.isRunning) "Stop Trip" else "Start Trip",
                        fontSize = 18.sp
                    )
                }
            }

            // Elapsed Time
            item {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Elapsed Time",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = formatElapsedTime(uiState.elapsedSeconds),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Status message (calibration or stabilization)
            if (uiState.steadyStateMessage != null && uiState.isRunning) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text(
                            text = uiState.steadyStateMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            // Top 10 Longitudinal Jerks (Braking, Acceleration)
            item {
                JerkListSection(
                    title = "Top 10 Longitudinal Jerks",
                    subtitle = if (uiState.measurementMode == MeasurementMode.CONTINUOUS) 
                        "Hard braking, jack-rabbit starts (last 60s)" 
                    else 
                        "Hard braking, jack-rabbit starts",
                    jerks = uiState.topLongitudinalJerks,
                    tripStartTimestampNs = uiState.tripStartTimestampNs,
                    currentElapsedSeconds = uiState.elapsedSeconds
                )
            }

            // Top 10 Lateral Jerks (Cornering)
            item {
                JerkListSection(
                    title = "Top 10 Lateral Jerks",
                    subtitle = if (uiState.measurementMode == MeasurementMode.CONTINUOUS) 
                        "Hard cornering (last 60s)" 
                    else 
                        "Hard cornering",
                    jerks = uiState.topLateralJerks,
                    tripStartTimestampNs = uiState.tripStartTimestampNs,
                    currentElapsedSeconds = uiState.elapsedSeconds
                )
            }

            // Top 10 Vertical Jerks (Potholes, Speed Bumps)
            item {
                JerkListSection(
                    title = "Top 10 Vertical Jerks",
                    subtitle = if (uiState.measurementMode == MeasurementMode.CONTINUOUS) 
                        "Potholes, speed bumps (last 60s)" 
                    else 
                        "Potholes, speed bumps",
                    jerks = uiState.topVerticalJerks,
                    tripStartTimestampNs = uiState.tripStartTimestampNs,
                    currentElapsedSeconds = uiState.elapsedSeconds
                )
            }

            // Safety Disclaimer
            item {
                Text(
                    text = "For entertainment. Mount phone securely. Don't interact while driving.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }

    // Help Dialog
    if (showHelpDialog) {
        HelpDialog(onDismiss = { showHelpDialog = false })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrientationSelector(
    selectedOrientation: PhoneOrientation,
    onOrientationSelected: (PhoneOrientation) -> Unit,
    enabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Phone Orientation",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "How is your phone mounted?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedOrientation == PhoneOrientation.VERTICAL,
                    onClick = { onOrientationSelected(PhoneOrientation.VERTICAL) },
                    label = { Text("Vertical") },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedOrientation == PhoneOrientation.HORIZONTAL,
                    onClick = { onOrientationSelected(PhoneOrientation.HORIZONTAL) },
                    label = { Text("Horizontal") },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when (selectedOrientation) {
                    PhoneOrientation.VERTICAL -> "Screen facing driver, top forward"
                    PhoneOrientation.HORIZONTAL -> "Screen facing up, top forward"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeSelector(
    selectedMode: MeasurementMode,
    onModeSelected: (MeasurementMode) -> Unit,
    enabled: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Measurement Mode",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "How should jerks be tracked?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMode == MeasurementMode.TRIP,
                    onClick = { onModeSelected(MeasurementMode.TRIP) },
                    label = { Text("Trip") },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = selectedMode == MeasurementMode.CONTINUOUS,
                    onClick = { onModeSelected(MeasurementMode.CONTINUOUS) },
                    label = { Text("Continuous") },
                    enabled = enabled,
                    modifier = Modifier.weight(1f)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when (selectedMode) {
                    MeasurementMode.TRIP -> "Track top 10 jerks for entire trip"
                    MeasurementMode.CONTINUOUS -> "Track top 10 jerks from last 60 seconds"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun JerkListSection(
    title: String,
    subtitle: String,
    jerks: List<TopJerkTracker.JerkEvent>,
    tripStartTimestampNs: Long,
    currentElapsedSeconds: Long
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            if (jerks.isEmpty()) {
                Text(
                    text = "No jerks detected yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                jerks.forEachIndexed { index, jerk ->
                    JerkItem(
                        rank = index + 1,
                        jerk = jerk,
                        tripStartTimestampNs = tripStartTimestampNs,
                        currentElapsedSeconds = currentElapsedSeconds
                    )
                    if (index < jerks.size - 1) {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun JerkItem(
    rank: Int,
    jerk: TopJerkTracker.JerkEvent,
    tripStartTimestampNs: Long,
    currentElapsedSeconds: Long
) {
    // Calculate event's elapsed time relative to trip start
    val eventElapsedSeconds = if (tripStartTimestampNs > 0 && jerk.timestampNs > tripStartTimestampNs) {
        (jerk.timestampNs - tripStartTimestampNs) / 1_000_000_000L
    } else {
        0L
    }
    // Calculate time offset (how long ago the event occurred)
    val timeOffsetSeconds = currentElapsedSeconds - eventElapsedSeconds
    // Clamp to reasonable range to avoid showing huge negative times
    val clampedOffset = timeOffsetSeconds.coerceIn(0L, currentElapsedSeconds)
    val timeOffset = formatRelativeTime(clampedOffset)

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = String.format("%.2f m/s³", jerk.magnitude),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "$timeOffset ago",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun HelpDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = MaterialTheme.shapes.large
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "UI Guide",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                HelpItem(
                    title = "Start/Stop Trip",
                    description = "Tap to begin or end a trip. The app monitors motion while running."
                )

                HelpItem(
                    title = "Measurement Mode",
                    description = "Trip mode tracks the top 10 jerks for the entire trip. Continuous mode shows only the top 10 jerks from the last 60 seconds."
                )

                HelpItem(
                    title = "Top 10 Longitudinal Jerks",
                    description = "Largest forward/backward acceleration changes. Typically caused by hard braking or rapid acceleration (jack-rabbit starts)."
                )

                HelpItem(
                    title = "Top 10 Lateral Jerks",
                    description = "Largest left/right acceleration changes. Typically caused by hard cornering or lane changes."
                )

                HelpItem(
                    title = "Top 10 Vertical Jerks",
                    description = "Largest vertical acceleration changes (up/down). Typically caused by potholes, speed bumps, or road imperfections."
                )

                HelpItem(
                    title = "Phone Orientation",
                    description = "Choose how your phone is mounted:\n• Vertical: Screen facing driver, top pointing forward (dashboard/windshield mount)\n• Horizontal: Screen facing up, top pointing forward (cup holder/flat mount)"
                )

                HelpItem(
                    title = "How It Works",
                    description = "The app uses your phone's motion sensors to detect acceleration changes (jerk) in three directions. Mount the phone in portrait mode with the top pointing forward. Select the matching orientation before starting a trip."
                )

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Got it")
                }
            }
        }
    }
}

@Composable
fun HelpItem(title: String, description: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun formatElapsedTime(seconds: Long): String {
    val minutes = TimeUnit.SECONDS.toMinutes(seconds)
    val secs = seconds % 60
    return String.format("%02d:%02d", minutes, secs)
}

/**
 * Format relative time in a human-readable format like "30 s ago", "5 m ago", "2 h ago"
 */
fun formatRelativeTime(seconds: Long): String {
    when {
        seconds < 60 -> return "$seconds s"
        seconds < 3600 -> {
            val minutes = TimeUnit.SECONDS.toMinutes(seconds)
            return "$minutes m"
        }
        else -> {
            val hours = TimeUnit.SECONDS.toHours(seconds)
            return "$hours h"
        }
    }
}
