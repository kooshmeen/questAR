package ro.kooshmeen.questar.ui.screens.escaperoom

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.wearable.MessageClient
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ro.kooshmeen.questar.RoomConstants
import ro.kooshmeen.questar.data.local.RoomLogWriter
import ro.kooshmeen.questar.data.model.InertialFix
import ro.kooshmeen.questar.data.model.PdrStep
import ro.kooshmeen.questar.domain.WearSyncService
import java.io.IOException

class EscapeRoomViewModel(application: Application) : AndroidViewModel(application),
    MessageClient.OnMessageReceivedListener {

    enum class Phase { IDLE, RECORDING, FINISHED }

    private val wearSyncService = WearSyncService(application)
    private val logWriter = RoomLogWriter(application)

    private val _phase = MutableStateFlow(Phase.IDLE)
    val phase: StateFlow<Phase> = _phase.asStateFlow()

    private val _steps = MutableStateFlow<List<PdrStep>>(emptyList())
    val steps: StateFlow<List<PdrStep>> = _steps.asStateFlow()

    private val _inertialFixes = MutableStateFlow<List<InertialFix>>(emptyList())
    val inertialFixes: StateFlow<List<InertialFix>> = _inertialFixes.asStateFlow()

    private val _stepLength = MutableStateFlow(RoomConstants.DEFAULT_STEP_LENGTH_M)
    val stepLength: StateFlow<Double> = _stepLength.asStateFlow()

    private val _logStatus = MutableStateFlow<String?>(null)
    val logStatus: StateFlow<String?> = _logStatus.asStateFlow()

    init {
        Wearable.getMessageClient(application).addListener(this)
    }

    fun setStepLength(meters: Double) {
        _stepLength.value = meters
    }

    fun startRoom() {
        _steps.value = emptyList()
        _inertialFixes.value = emptyList()
        _logStatus.value = null
        _phase.value = Phase.RECORDING
        wearSyncService.sendRoomState(active = true, stepLengthMeters = _stepLength.value)
    }

    fun stopRoom() {
        if (_phase.value != Phase.RECORDING) return
        wearSyncService.sendRoomState(active = false, stepLengthMeters = _stepLength.value)
        _phase.value = Phase.FINISHED
        val steps = _steps.value
        val stepLength = _stepLength.value
        val fixes = _inertialFixes.value
        viewModelScope.launch {
            _logStatus.value = try {
                val files = withContext(Dispatchers.IO) { logWriter.write(steps, stepLength, fixes) }
                "Saved in ${files.first().parent}: ${files.joinToString { it.name }}"
            } catch (e: IOException) {
                "Couldn't save log: ${e.message}"
            }
        }
    }

    fun newRun() {
        _phase.value = Phase.IDLE
    }

    override fun onMessageReceived(event: MessageEvent) {
        if (_phase.value != Phase.RECORDING) return
        // the watch looks up the phone node per message => sends can land out of order
        when (event.path) {
            RoomConstants.ROOM_STEP_PATH -> {
                val step = PdrStep.fromPayload(event.data)
                if (step != null) {
                    val steps = _steps.value + step
                    _steps.value = steps.sortedBy { it.index }
                }
            }
            RoomConstants.ROOM_INERTIAL_PATH -> {
                val fix = InertialFix.fromPayload(event.data)
                if (fix != null) {
                    val fixes = _inertialFixes.value + fix
                    _inertialFixes.value = fixes.sortedBy { it.index }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (_phase.value == Phase.RECORDING) {
            wearSyncService.sendRoomState(active = false, stepLengthMeters = _stepLength.value)
        }
        Wearable.getMessageClient(getApplication<Application>()).removeListener(this)
    }
}
