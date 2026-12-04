package ro.kooshmeen.questar.ui.screens.hunt.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ro.kooshmeen.questar.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HuntListScreen(
    appViewModel: AppViewModel,
    onStartHunt: (String) -> Unit,
    onEditHunt: (String) -> Unit,
    onCreateHunt: () -> Unit,
    onBack: () -> Unit,
    viewModel: HuntListViewModel = viewModel()
) {
    val isCreatorMode by appViewModel.isCreatorMode.collectAsState()
    val hunts by viewModel.hunts.collectAsState()
    val error by viewModel.error.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Treasure Hunts") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (isCreatorMode) {
                FloatingActionButton(onClick = onCreateHunt) {
                    Icon(Icons.Filled.Add, contentDescription = "Create hunt")
                }
            }
        }
    ) { padding ->
        if (hunts.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = error ?: "No treasure hunts yet",
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (error != null) MaterialTheme.colorScheme.error else Color.Unspecified,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(hunts, key = { it.id }) { hunt ->
                    ListItem(
                        headlineContent = { Text(hunt.name) },
                        supportingContent = {
                            Text("${hunt.hints.size} hints · ${if (hunt.isOrdered) "Ordered" else "Unordered"}")
                        },
                        modifier = Modifier.clickable {
                            if (isCreatorMode) onEditHunt(hunt.id) else onStartHunt(hunt.id)
                        }
                    )
                }
            }
        }
    }
}
