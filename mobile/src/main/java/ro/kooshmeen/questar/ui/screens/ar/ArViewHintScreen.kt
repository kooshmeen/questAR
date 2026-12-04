package ro.kooshmeen.questar.ui.screens.ar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.ar.core.Anchor
import com.google.ar.core.Config
import com.google.ar.core.Session
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMaterialLoader
import kotlinx.coroutines.launch
import ro.kooshmeen.questar.ar.AnchorManager

@Composable
fun ArViewHintScreen(cloudAnchorId: String, hintText: String, onDone: () -> Unit) {
    val engine = rememberEngine()
    val materialLoader = rememberMaterialLoader(engine)
    val anchorManager = remember { AnchorManager() }
    val scope = rememberCoroutineScope()

    var session by remember { mutableStateOf<Session?>(null) }
    var resolving by remember { mutableStateOf(false) }
    var resolvedAnchor by remember { mutableStateOf<Anchor?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun resolve() {
        val currentSession = session ?: return
        resolving = true
        error = null
        scope.launch {
            val result = anchorManager.resolveAnchor(engine, currentSession, cloudAnchorId)
            val anchor = result.getOrNull()
            if (anchor != null) {
                resolvedAnchor = anchor
                resolving = false
            } else {
                resolving = false
                error = "Couldn't find this hint's marker here"
            }
        }
    }

    LaunchedEffect(session) {
        if (session != null && resolvedAnchor == null && !resolving) resolve()
    }

    Box(Modifier.fillMaxSize()) {
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            materialLoader = materialLoader,
            planeRenderer = false,
            cloudAnchorMode = Config.CloudAnchorMode.ENABLED,
            onSessionCreated = { session = it }
        ) {
            val anchor = resolvedAnchor
            if (anchor != null) {
                AnchorNode(anchor = anchor) {
                    SphereNode(
                        radius = 0.08f,
                        materialInstance = materialLoader.createUnlitColorInstance(Color(0xFFFFC107))
                    )
                }
            }
        }

        IconButton(
            onClick = onDone,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.4f), CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = Color.White)
        }

        if (resolving) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = Color.White)
        }

        val bottomCardModifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 48.dp)
            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(16.dp)

        if (error != null) {
            Column(modifier = bottomCardModifier) {
                Text(error ?: "", color = Color.White)
                Button(onClick = ::resolve, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text("Retry")
                }
            }
        } else if (resolvedAnchor != null) {
            Column(modifier = bottomCardModifier) {
                Text(hintText, color = Color.White)
            }
        }
    }
}
