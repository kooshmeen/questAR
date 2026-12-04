package ro.kooshmeen.questar.ui.screens.hunt.creator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import ro.kooshmeen.questar.data.model.Hint
import ro.kooshmeen.questar.ui.components.HintListItem

private val DEFAULT_LOCATION = LatLng(44.4351, 26.0469) // Bucharest, used until the first hint is placed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuntCreatorScreen(
    huntId: String?,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    onAttachArHint: (hintId: String) -> Unit,
    arAttachResult: Pair<String, String>? = null,
    onArAttachResultConsumed: () -> Unit = {}
) {
    val viewModel: HuntCreatorViewModel = viewModel(
        factory = viewModelFactory {
            initializer { HuntCreatorViewModel(huntId) }
        }
    )
    val hunt by viewModel.hunt.collectAsState()
    val saved by viewModel.saved.collectAsState()
    var showSaveDialog by remember { mutableStateOf(false) }

    LaunchedEffect(saved) {
        if (saved) onSaved()
    }

    LaunchedEffect(arAttachResult) {
        if (arAttachResult != null) {
            viewModel.attachArAnchor(arAttachResult.first, arAttachResult.second)
            onArAttachResultConsumed()
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        val firstHint = hunt.hints.firstOrNull()
        val target = if (firstHint != null) LatLng(firstHint.lat, firstHint.lng) else DEFAULT_LOCATION
        position = CameraPosition.fromLatLngZoom(target, 15f)
    }
    val sheetState = rememberStandardBottomSheetState(initialValue = SheetValue.PartiallyExpanded)
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)

    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 220.dp,
        sheetContent = {
            HintListSheet(
                hints = hunt.hints,
                isOrdered = hunt.isOrdered,
                onOrderedChange = viewModel::setOrdered,
                onHintTextChange = viewModel::updateHintText,
                onHintRemove = viewModel::removeHint,
                onHintMove = viewModel::moveHint,
                onAttachArHint = onAttachArHint,
                onFinishClick = { showSaveDialog = true }
            )
        },
        topBar = {
            TopAppBar(
                title = { Text(if (huntId == null) "New Hunt" else "Edit Hunt") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        GoogleMap(
            modifier = Modifier.fillMaxSize().padding(padding),
            cameraPositionState = cameraPositionState,
            onMapClick = { latLng -> viewModel.addHint(latLng.latitude, latLng.longitude) }
        ) {
            for ((_, lat, lng, text) in hunt.hints) {
                Marker(
                    state = MarkerState(position = LatLng(lat, lng)),
                    title = if (text.isBlank()) "Hint" else text
                )
            }
        }
    }

    if (showSaveDialog) {
        SaveHuntDialog(
            initialName = hunt.name,
            onConfirm = { name ->
                showSaveDialog = false
                viewModel.save(name)
            },
            onDismiss = { showSaveDialog = false }
        )
    }
}

@Composable
private fun HintListSheet(
    hints: List<Hint>,
    isOrdered: Boolean,
    onOrderedChange: (Boolean) -> Unit,
    onHintTextChange: (String, String) -> Unit,
    onHintRemove: (String) -> Unit,
    onHintMove: (Int, Int) -> Unit,
    onAttachArHint: (hintId: String) -> Unit,
    onFinishClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isOrdered) "Ordered hunt" else "Unordered hunt")
            Switch(checked = isOrdered, onCheckedChange = onOrderedChange)
        }

        LazyColumn(modifier = Modifier.fillMaxWidth().height(280.dp)) {
            items(hints, key = { it.id }) { hint ->
                val index = hints.indexOf(hint)
                HintListItem(
                    hint = hint,
                    isOrdered = isOrdered,
                    canMoveUp = index > 0,
                    canMoveDown = index < hints.lastIndex,
                    onTextChange = { text -> onHintTextChange(hint.id, text) },
                    onRemove = { onHintRemove(hint.id) },
                    onMoveUp = { onHintMove(index, index - 1) },
                    onMoveDown = { onHintMove(index, index + 1) },
                    onAttachArHint = { onAttachArHint(hint.id) }
                )
            }
        }

        Button(
            onClick = onFinishClick,
            enabled = hints.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
        ) {
            Text("Finish & Save")
        }
    }
}

@Composable
private fun SaveHuntDialog(
    initialName: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Name this hunt") },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = name.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
