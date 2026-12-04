package ro.kooshmeen.questar.ui.screens.ar

import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Session
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.PlaneDiscoveryGuide
import io.github.sceneview.rememberEngine
import kotlinx.coroutines.launch
import ro.kooshmeen.questar.ar.AnchorManager
import ro.kooshmeen.questar.ar.PlaneDetectionManager

@Composable
fun ArAttachScreen(onHosted: (cloudAnchorId: String) -> Unit, onCancel: () -> Unit) {
    val engine = rememberEngine()
    val planeDetectionManager = remember { PlaneDetectionManager() }
    val anchorManager = remember { AnchorManager() }
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf<Session?>(null) }
    var latestFrame by remember { mutableStateOf<Frame?>(null) }
    var cameraReady by remember { mutableStateOf(false) }
    var isTracking by remember { mutableStateOf(false) }
    var trackingFailure by remember { mutableStateOf<TrackingFailureReason?>(null) }
    var hosting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val planes by planeDetectionManager.detectedPlanes.collectAsState()

    DisposableEffect(Unit) {
        onDispose { planeDetectionManager.reset() }
    }

    Box(Modifier.fillMaxSize()) {
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            planeRenderer = true,
            cloudAnchorMode = Config.CloudAnchorMode.ENABLED,
            onSessionCreated = { session = it },
            onSessionUpdated = { s, frame ->
                cameraReady = true
                isTracking = frame.camera.trackingState == TrackingState.TRACKING
                latestFrame = frame
                planeDetectionManager.onFrameUpdated(s)
            },
            onTrackingFailureChanged = { trackingFailure = it },
            onTouchEvent = { event, _ ->
                val frame = latestFrame
                val currentSession = session
                if (!hosting && event.actionMasked == MotionEvent.ACTION_UP && frame != null && currentSession != null) {
                    val hit = planeDetectionManager.hitTestPlane(frame, event.x, event.y)
                    if (hit != null) {
                        hosting = true
                        error = null
                        scope.launch {
                            val result = anchorManager.hostAnchor(engine, currentSession, hit.createAnchor())
                            val cloudAnchorId = result.getOrNull()
                            if (cloudAnchorId != null) {
                                onHosted(cloudAnchorId)
                            } else {
                                hosting = false
                                error = "Couldn't place hint here, try another spot"
                            }
                        }
                    } else if (planes.isNotEmpty()) {
                        error = "No surface there, try a spot on the highlighted area"
                    }
                }
                false
            }
        )

        PlaneDiscoveryGuide(
            cameraReady = cameraReady,
            isTracking = isTracking,
            anyPlaneTracked = planes.isNotEmpty(),
            trackingFailureReason = trackingFailure
        )

        IconButton(
            onClick = onCancel,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel", tint = Color.White)
        }

        if (hosting || error != null || planes.isNotEmpty()) {
            Text(
                text = error ?: if (hosting) "Placing hint..." else "Tap a surface to place the hint",
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 96.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (hosting) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
        }
    }
}
