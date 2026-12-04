package ro.kooshmeen.questar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text

@Composable
fun RoomTrackingScreen(steps: Int, x: Double, y: Double, inertialXCm: Int, inertialYCm: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "Room tracking", fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
            Text(text = "$steps", fontSize = 48.sp, color = MaterialTheme.colorScheme.onBackground)
            Text(text = "steps", fontSize = 14.sp, color = MaterialTheme.colorScheme.onBackground)
            Text(
                text = "PDR x %.1f  y %.1f m".format(x, y),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = "INS x $inertialXCm  y $inertialYCm cm",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
