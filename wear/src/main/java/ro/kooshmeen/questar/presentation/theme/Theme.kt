package ro.kooshmeen.questar.presentation.theme

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.MaterialTheme

@Composable
fun QuestARTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        content = content
    )
}