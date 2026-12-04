package ro.kooshmeen.questar.ui.screens.escaperoom

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ro.kooshmeen.questar.data.model.InertialFix
import ro.kooshmeen.questar.data.model.PdrStep
import ro.kooshmeen.questar.ui.screens.escaperoom.EscapeRoomViewModel.Phase
import kotlin.math.hypot

private val STEP_LENGTH_RANGE_M = 0.3..1.2

// TODO: for now only the dead reckoning feasibility test, without AR component
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EscapeRoomScreen(onBack: () -> Unit, viewModel: EscapeRoomViewModel = viewModel()) {
    val phase by viewModel.phase.collectAsState()
    val steps by viewModel.steps.collectAsState()
    val inertialFixes by viewModel.inertialFixes.collectAsState()
    val stepLength by viewModel.stepLength.collectAsState()
    val logStatus by viewModel.logStatus.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Room tracking test") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (phase == Phase.IDLE) {
                SetupContent(stepLength, onStepLengthChange = viewModel::setStepLength, onStart = viewModel::startRoom)
            } else {
                RunStats(steps, stepLength, inertialFixes, finished = phase == Phase.FINISHED)
                Tracks(steps, inertialFixes, modifier = Modifier.fillMaxWidth().weight(1f))
                Text(
                    "Green = start, red = end, up = direction faced at start",
                    style = MaterialTheme.typography.bodySmall
                )
                if (phase == Phase.RECORDING) {
                    Button(onClick = viewModel::stopRoom, modifier = Modifier.fillMaxWidth()) { Text("Stop room") }
                } else {
                    val status = logStatus
                    if (status != null) Text(status, style = MaterialTheme.typography.bodySmall)
                    Button(onClick = viewModel::newRun, modifier = Modifier.fillMaxWidth()) { Text("New run") }
                }
            }
        }
    }
}

@Composable
private fun SetupContent(stepLength: Double, onStepLengthChange: (Double) -> Unit, onStart: () -> Unit) {
    var stepLengthText by remember { mutableStateOf(stepLength.toString()) }
    fun parse(text: String): Double? {
        val value = text.replace(',', '.').toDoubleOrNull()
        if (value == null || value !in STEP_LENGTH_RANGE_M) return null
        return value
    }
    val parsed = parse(stepLengthText)

    Text(
        "1. Open the app on the watch.\n" +
            "2. Stand on the start spot facing forward, watch raised as if reading it.\n" +
            "3. Start, walk with the watch kept raised, come back to the start spot, Stop.\n\n" +
            "Two trackers run at once: PDR (steps × heading) and inertial (acceleration integrated twice). " +
            "Standing still ~30 s is a useful run too: the true answer is 0 m for both.",
        style = MaterialTheme.typography.bodyMedium
    )
    OutlinedTextField(
        value = stepLengthText,
        onValueChange = { text ->
            stepLengthText = text
            val value = parse(text)
            if (value != null) onStepLengthChange(value)
        },
        label = { Text("Step length (m)") },
        isError = parsed == null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
    Button(onClick = onStart, enabled = parsed != null, modifier = Modifier.fillMaxWidth()) {
        Text("Start room")
    }
}

@Composable
private fun RunStats(steps: List<PdrStep>, stepLength: Double, inertialFixes: List<InertialFix>, finished: Boolean) {
    val last = steps.lastOrNull()
    // the watch's index is the real count; the list can be shorter if messages got lost
    val stepCount = last?.index ?: 0
    val lost = stepCount - steps.size
    // PDR's estimate
    val walked = stepCount * stepLength
    val pdrFromStart = if (last != null) hypot(last.x, last.y) else 0.0
    val lastFix = inertialFixes.lastOrNull()
    val inertialFromStart = if (lastFix != null) hypot(lastFix.xCm / 100.0, lastFix.yCm / 100.0) else 0.0

    fun fromStartText(label: String, meters: Double) = if (finished && walked > 0) {
        "$label end → start error: %.2f m (%.0f%% of walked)".format(meters, meters / walked * 100)
    } else {
        "$label distance from start: %.2f m".format(meters)
    }

    Text(
        "Steps: $stepCount   Walked: %.1f m".format(walked) + if (lost > 0) "   ($lost lost)" else "",
        style = MaterialTheme.typography.titleMedium
    )
    Text(fromStartText("PDR", pdrFromStart), style = MaterialTheme.typography.bodyLarge)
    Text(fromStartText("Inertial", inertialFromStart), style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun Tracks(steps: List<PdrStep>, inertialFixes: List<InertialFix>, modifier: Modifier = Modifier) {
    // inertial can drift far enough to shrink PDR to a dot => each track can be hidden
    var showPdr by remember { mutableStateOf(true) }
    var showInertial by remember { mutableStateOf(true) }
    val pdrColor = MaterialTheme.colorScheme.primary
    val inertialColor = MaterialTheme.colorScheme.tertiary
    val pdrPoints = remember(steps) { pdrTrackPoints(steps) }
    val inertialPoints = remember(inertialFixes) { inertialTrackPoints(inertialFixes) }

    val tracks = mutableListOf<PlotTrack>()
    if (showPdr) tracks.add(PlotTrack(pdrPoints, pdrColor, showPoints = true))
    if (showInertial) tracks.add(PlotTrack(inertialPoints, inertialColor, showPoints = false))

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrackChip("PDR", pdrColor, showPdr) { showPdr = !showPdr }
            TrackChip("Inertial", inertialColor, showInertial) { showInertial = !showInertial }
        }
        TrajectoryPlot(tracks = tracks, modifier = Modifier.fillMaxWidth().weight(1f))
    }
}

private fun pdrTrackPoints(steps: List<PdrStep>): List<TrackPoint> {
    val points = mutableListOf<TrackPoint>()
    for (step in steps) {
        points.add(TrackPoint(step.x, step.y))
    }
    return points
}

private fun inertialTrackPoints(fixes: List<InertialFix>): List<TrackPoint> {
    val points = mutableListOf<TrackPoint>()
    for (fix in fixes) {
        points.add(TrackPoint(fix.xCm / 100.0, fix.yCm / 100.0))
    }
    return points
}

@Composable
private fun TrackChip(label: String, color: Color, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Box(Modifier.size(10.dp).background(color, CircleShape)) }
    )
}
