package ro.kooshmeen.questar.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ro.kooshmeen.questar.RoomConstants
import ro.kooshmeen.questar.pdr.InertialTracker
import ro.kooshmeen.questar.pdr.PdrTracker

data class RoomState(
    val active: Boolean = false,
    val steps: Int = 0,
    val x: Double = 0.0,
    val y: Double = 0.0,
    val inertialXCm: Int = 0,
    val inertialYCm: Int = 0
)

/**
 * Runs the room trackers as a foreground service with an Ongoing Activity => sensors keep reporting with the
 * screen off, and the watch comes back to the app instead of the watch face.
 * MainActivity starts it; it stops itself when the phone sets /room_state inactive.
 */
class RoomTrackingService : Service(), DataClient.OnDataChangedListener {

    private lateinit var pdrTracker: PdrTracker
    private lateinit var inertialTracker: InertialTracker
    private lateinit var wakeLock: PowerManager.WakeLock

    override fun onCreate() {
        super.onCreate()
        pdrTracker = PdrTracker(this) { step ->
            _state.value = _state.value.copy(steps = step.index, x = step.x, y = step.y)
            sendToPhone(RoomConstants.ROOM_STEP_PATH, step.toPayload())
        }
        inertialTracker = InertialTracker(this) { fix ->
            _state.value = _state.value.copy(inertialXCm = fix.xCm, inertialYCm = fix.yCm)
            sendToPhone(RoomConstants.ROOM_INERTIAL_PATH, fix.toPayload())
        }
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "questar:room")
        wakeLock.setReferenceCounted(false)
        // MainActivity drops its listener once paused (ambient too) => Stop has to be heard here
        Wearable.getDataClient(this).addListener(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startInForeground()
        // screen off => the CPU sleeps and sensor events stop coming
        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS)
        _state.value = RoomState(active = true)
        val stepLength = intent?.getDoubleExtra(EXTRA_STEP_LENGTH, RoomConstants.DEFAULT_STEP_LENGTH_M)
            ?: RoomConstants.DEFAULT_STEP_LENGTH_M
        pdrTracker.start(stepLength)
        inertialTracker.start()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        Wearable.getDataClient(this).removeListener(this)
        pdrTracker.stop()
        inertialTracker.stop()
        wakeLock.release()
        _state.value = RoomState()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.type != DataEvent.TYPE_CHANGED || event.dataItem.uri.path != RoomConstants.ROOM_STATE_PATH) continue
            if (!DataMapItem.fromDataItem(event.dataItem).dataMap.getBoolean(RoomConstants.KEY_ACTIVE)) stopSelf()
        }
    }

    private fun startInForeground() {
        val notification = OngoingNotification.build(this, OngoingNotification.ROOM_ID, "Room tracking")
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(OngoingNotification.ROOM_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH)
            } else {
                startForeground(OngoingNotification.ROOM_ID, notification)
            }
        } catch (e: RuntimeException) {
            // health type refused (ACTIVITY_RECOGNITION denied) => still tracks, but only while the app is on screen
            Log.w(TAG, "Not running as a foreground service", e)
        }
    }

    private fun sendToPhone(path: String, payload: ByteArray) {
        Wearable.getNodeClient(this).connectedNodes.addOnSuccessListener { nodes ->
            for (node in nodes) {
                Wearable.getMessageClient(this).sendMessage(node.id, path, payload)
            }
        }
    }

    companion object {
        private const val TAG = "RoomTrackingService"
        private const val EXTRA_STEP_LENGTH = "stepLength"
        // a forgotten Stop can't keep the CPU awake for the rest of the day
        private const val WAKE_LOCK_TIMEOUT_MS = 60 * 60 * 1000L

        // process-wide => any MainActivity instance shows the current run
        private val _state = MutableStateFlow(RoomState())
        val state: StateFlow<RoomState> = _state.asStateFlow()

        /**
         * Starts or restarts a run. Only while MainActivity is resumed: a background app can't start services.
         * startService, not startForegroundService => a refused foreground type isn't a crash.
         */
        fun start(context: Context, stepLengthMeters: Double) {
            context.startService(
                Intent(context, RoomTrackingService::class.java).putExtra(EXTRA_STEP_LENGTH, stepLengthMeters)
            )
        }
    }
}
