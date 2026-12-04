package ro.kooshmeen.questar.ui.screens.hunt.player

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import ro.kooshmeen.questar.ui.screens.ar.ArViewHintScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuntPlayerScreen(huntId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: HuntPlayerViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                HuntPlayerViewModel(context.applicationContext as Application, huntId)
            }
        }
    )

    val hunt by viewModel.hunt.collectAsState()
    val currentHint by viewModel.currentHint.collectAsState()
    val hasMoreHints by viewModel.hasMoreHints.collectAsState()
    val arrived by viewModel.arrivedAtCurrentHint.collectAsState()
    var viewingAr by remember { mutableStateOf(false) }

    LaunchedEffect(currentHint?.id) { viewingAr = false }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.startLocationUpdates() }

    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) viewModel.startLocationUpdates()
        else permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(hunt?.name ?: "Treasure Hunt") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        val hint = currentHint
        val arAnchorId = hint?.arAnchorId

        if (arrived && viewingAr && hint != null && arAnchorId != null) {
            ArViewHintScreen(
                cloudAnchorId = arAnchorId,
                hintText = hint.text,
                onDone = { viewingAr = false }
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (!arrived) {
                        Text("Follow your watch", style = MaterialTheme.typography.headlineSmall)
                    } else if (hint != null) {
                        Text("You arrived!", style = MaterialTheme.typography.headlineSmall)
                        if (arAnchorId != null) {
                            Button(onClick = { viewingAr = true }) {
                                Text("View hint in AR")
                            }
                        } else {
                            Text(hint.text, style = MaterialTheme.typography.bodyLarge)
                        }
                        if (hasMoreHints) {
                            Button(onClick = viewModel::advanceToNextHint) {
                                Text("Next hint")
                            }
                        } else {
                            Text("Hunt complete!", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
