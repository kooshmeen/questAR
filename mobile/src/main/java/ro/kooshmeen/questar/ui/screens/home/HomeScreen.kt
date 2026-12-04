package ro.kooshmeen.questar.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ro.kooshmeen.questar.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    appViewModel: AppViewModel,
    onNavigateToHuntList: () -> Unit,
    onNavigateToEscapeRoom: () -> Unit
) {
    val isCreatorMode by appViewModel.isCreatorMode.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Treasure Hunt") },
                actions = {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = "Creator mode",
                        tint = if (isCreatorMode) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    Switch(
                        checked = isCreatorMode,
                        onCheckedChange = { appViewModel.toggleCreatorMode() },
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (isCreatorMode) {
                CreatorModeBanner()
            }
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(onClick = onNavigateToHuntList, modifier = Modifier.fillMaxWidth(0.7f)) {
                        Text("Treasure Hunts")
                    }
                    Button(
                        onClick = onNavigateToEscapeRoom,
                        modifier = Modifier.fillMaxWidth(0.7f)
                    ) {
                        Text("Escape Rooms")
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorModeBanner() {
    Surface(color = MaterialTheme.colorScheme.primaryContainer) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(PaddingValues(vertical = 8.dp, horizontal = 16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Creator mode is ON",
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
