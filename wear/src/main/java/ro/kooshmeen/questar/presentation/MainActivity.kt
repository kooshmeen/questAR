package ro.kooshmeen.questar.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.wear.compose.material3.AppScaffold
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import ro.kooshmeen.questar.GpsConstants
import ro.kooshmeen.questar.RoomConstants
import ro.kooshmeen.questar.presentation.theme.QuestARTheme
import ro.kooshmeen.questar.service.CompassService
import ro.kooshmeen.questar.service.OngoingNotification
import ro.kooshmeen.questar.service.RoomState
import ro.kooshmeen.questar.service.RoomTrackingService
import ro.kooshmeen.questar.ui.ArrivedScreen
import ro.kooshmeen.questar.ui.NavigationScreen
import ro.kooshmeen.questar.ui.RoomTrackingScreen
import ro.kooshmeen.questar.ui.WaitingScreen
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class MainActivity : ComponentActivity(), DataClient.OnDataChangedListener {

    private var currentLat = 0.0
    private var currentLng = 0.0
    private var hintLat = 0.0
    private var hintLng = 0.0
    private var proximityTriggered = false
    private var huntStateTimestamp = 0L

    private var huntStarted by mutableStateOf(false)
    private var hintText by mutableStateOf("")
    private var arrowAngle by mutableStateOf(0f)
    private var distanceMeters by mutableStateOf(0.0)
    private var arrived by mutableStateOf(false)

    private lateinit var compassService: CompassService

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // TODO: FLAG_KEEP_SCREEN_ON while a run is active => ambient doesn't send the user back to the watch face
        //  (alternative is relying on the Ongoing Activity tap-back; decide after testing on device)
        compassService = CompassService(this) { heading ->
            arrowAngle = relativeBearing(currentLat, currentLng, hintLat, hintLng, heading)
        }
        requestMissingPermissions()
        setContent {
            val room by RoomTrackingService.state.collectAsState()
            WearApp(
                huntStarted = huntStarted,
                arrived = arrived,
                arrowAngle = arrowAngle,
                distanceMeters = distanceMeters,
                hintText = hintText,
                room = room
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // hunt state lives in this activity => a notification outliving it would reopen on WaitingScreen
        OngoingNotification.cancel(this, OngoingNotification.HUNT_ID)
    }

    override fun onResume() {
        super.onResume()
        val dataClient = Wearable.getDataClient(this)
        dataClient.addListener(this)
        // no listener while paused (ambient) => catch up on Next hint / hunt end
        if (huntStarted) {
            dataClient.getDataItems(HUNT_STATE_URI).addOnSuccessListener { items ->
                for (item in items) {
                    onHuntState(DataMapItem.fromDataItem(item).dataMap)
                }
                items.release()
            }
        }
        compassService.start()
    }

    override fun onPause() {
        super.onPause()
        Wearable.getDataClient(this).removeListener(this)
        compassService.stop()
    }

    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val map = DataMapItem.fromDataItem(event.dataItem).dataMap
            when (event.dataItem.uri.path) {
                GpsConstants.GPS_DATA_PATH -> {
                    currentLat = map.getDouble(GpsConstants.KEY_LATITUDE, 0.0)
                    currentLng = map.getDouble(GpsConstants.KEY_LONGITUDE, 0.0)
                    updateNavigation()
                }
                GpsConstants.HUNT_STATE_PATH -> onHuntState(map)
                // only Start: the service hears Stop itself, even with this activity paused
                RoomConstants.ROOM_STATE_PATH -> if (map.getBoolean(RoomConstants.KEY_ACTIVE)) {
                    RoomTrackingService.start(
                        this,
                        map.getDouble(RoomConstants.KEY_STEP_LENGTH, RoomConstants.DEFAULT_STEP_LENGTH_M)
                    )
                }
            }
        }
    }

    private fun onHuntState(map: DataMap) {
        // onResume re-reads items already seen => re-applying one would undo an arrival
        val timestamp = map.getLong("timestamp")
        if (timestamp == huntStateTimestamp) return
        huntStateTimestamp = timestamp
        if (!map.getBoolean(GpsConstants.KEY_ACTIVE)) {
            huntStarted = false
            arrived = false
            OngoingNotification.cancel(this, OngoingNotification.HUNT_ID)
            return
        }
        // no foreground service: navigation is recomputed from the next GPS fix and compass reading after wake
        if (!huntStarted) OngoingNotification.show(this, OngoingNotification.HUNT_ID, "Treasure hunt")
        hintLat = map.getDouble(GpsConstants.KEY_LATITUDE, 0.0)
        hintLng = map.getDouble(GpsConstants.KEY_LONGITUDE, 0.0)
        hintText = map.getString("hintText", "")
        huntStarted = true
        proximityTriggered = false
        arrived = false
        updateNavigation()
    }

    private fun requestMissingPermissions() {
        val missing = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) {
            missing.add(Manifest.permission.ACTIVITY_RECOGNITION)
        }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 0)
    }

    private fun updateNavigation() {
        if (!huntStarted) return
        val distance = haversineDistance(currentLat, currentLng, hintLat, hintLng)
        distanceMeters = distance
        checkProximity(distance)
    }

    private fun checkProximity(distance: Double) {
        if (distance < GpsConstants.PROXIMITY_THRESHOLD_METERS && !proximityTriggered) {
            proximityTriggered = true
            arrived = true
            notifyPhoneArrived()
        }
    }

    private fun notifyPhoneArrived() {
        val mapRequest = PutDataMapRequest.create(GpsConstants.ARRIVED_PATH)
        mapRequest.dataMap.putLong("timestamp", System.currentTimeMillis())
        val request = mapRequest.asPutDataRequest().setUrgent()
        Wearable.getDataClient(this).putDataItem(request)
    }

    private fun relativeBearing(lat: Double, lng: Double, targetLat: Double, targetLng: Double, heading: Float): Float {
        val bearing = bearingTo(lat, lng, targetLat, targetLng)
        return (bearing - heading + 360f) % 360f
    }

    private fun haversineDistance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    private fun bearingTo(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val dLng = Math.toRadians(lng2 - lng1)
        val y = sin(dLng) * cos(Math.toRadians(lat2))
        val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
                sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(dLng)
        return ((Math.toDegrees(atan2(y, x)) + 360) % 360).toFloat()
    }

    private companion object {
        // no host => the item from whichever node (the phone) wrote it
        val HUNT_STATE_URI: Uri = Uri.Builder()
            .scheme(PutDataRequest.WEAR_URI_SCHEME)
            .path(GpsConstants.HUNT_STATE_PATH)
            .build()
    }
}

@Composable
fun WearApp(
    huntStarted: Boolean,
    arrived: Boolean,
    arrowAngle: Float,
    distanceMeters: Double,
    hintText: String,
    room: RoomState
) {
    QuestARTheme {
        AppScaffold {
            when {
                room.active -> RoomTrackingScreen(
                    steps = room.steps,
                    x = room.x,
                    y = room.y,
                    inertialXCm = room.inertialXCm,
                    inertialYCm = room.inertialYCm
                )
                !huntStarted -> WaitingScreen()
                arrived -> ArrivedScreen(hintText = hintText)
                else -> NavigationScreen(arrowAngle = arrowAngle, distanceMeters = distanceMeters)
            }
        }
    }
}
