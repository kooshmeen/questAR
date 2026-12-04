package ro.kooshmeen.questar.ar

import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlaneDetectionManager {

    private val _detectedPlanes = MutableStateFlow<List<Plane>>(emptyList())
    val detectedPlanes: StateFlow<List<Plane>> = _detectedPlanes.asStateFlow()

    // call from ARSceneView's onSessionUpdated
    fun onFrameUpdated(session: Session) {
        val planes = mutableListOf<Plane>()
        for (plane in session.getAllTrackables(Plane::class.java)) {
            if (plane.trackingState == TrackingState.TRACKING && plane.subsumedBy == null) {
                planes.add(plane)
            }
        }
        _detectedPlanes.value = planes
    }

    fun hitTestPlane(frame: Frame, xPx: Float, yPx: Float): HitResult? {
        for (hit in frame.hitTest(xPx, yPx)) {
            val trackable = hit.trackable
            if (trackable is Plane &&
                trackable.trackingState == TrackingState.TRACKING &&
                trackable.isPoseInPolygon(hit.hitPose)
            ) {
                return hit
            }
        }
        return null
    }

    fun reset() {
        _detectedPlanes.value = emptyList()
    }
}
