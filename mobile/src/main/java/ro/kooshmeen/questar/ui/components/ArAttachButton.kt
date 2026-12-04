package ro.kooshmeen.questar.ui.components

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import ro.kooshmeen.questar.data.model.Hint

@Composable
fun ArAttachButton(hint: Hint, onAttachClick: () -> Unit) {
    OutlinedButton(onClick = onAttachClick) {
        Text(if (hint.arAnchorId == null) "Attach AR Hint" else "AR Attached")
    }
}
