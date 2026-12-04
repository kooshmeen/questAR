package ro.kooshmeen.questar.ui.screens.hunt.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ro.kooshmeen.questar.GpsConstants
import ro.kooshmeen.questar.data.model.Hint
import ro.kooshmeen.questar.data.model.TreasureHunt
import ro.kooshmeen.questar.data.repository.HuntRepository
import ro.kooshmeen.questar.domain.BearingCalculator
import ro.kooshmeen.questar.domain.LocationService
import ro.kooshmeen.questar.domain.WearSyncService

class HuntPlayerViewModel(
    application: Application,
    private val huntId: String,
    private val repository: HuntRepository = HuntRepository()
) : AndroidViewModel(application), DataClient.OnDataChangedListener {

    private val locationService = LocationService(application)
    private val wearSyncService = WearSyncService(application)

    private val _hunt = MutableStateFlow<TreasureHunt?>(null)
    val hunt: StateFlow<TreasureHunt?> = _hunt.asStateFlow()

    private val _currentHint = MutableStateFlow<Hint?>(null)
    val currentHint: StateFlow<Hint?> = _currentHint.asStateFlow()

    private val _hasMoreHints = MutableStateFlow(false)
    val hasMoreHints: StateFlow<Boolean> = _hasMoreHints.asStateFlow()

    private val _arrivedAtCurrentHint = MutableStateFlow(false)
    val arrivedAtCurrentHint: StateFlow<Boolean> = _arrivedAtCurrentHint.asStateFlow()

    // unordered hunts have no index => visited hints are excluded by id
    private val visitedHintIds = mutableSetOf<String>()
    private var lastKnownLat: Double? = null
    private var lastKnownLng: Double? = null

    init {
        Wearable.getDataClient(application).addListener(this)
        viewModelScope.launch {
            _hunt.value = repository.getHunt(huntId)
            targetNextHint()
        }
    }

    fun startLocationUpdates() {
        viewModelScope.launch {
            locationService.locationUpdates().collect { fix ->
                lastKnownLat = fix.latitude
                lastKnownLng = fix.longitude
                wearSyncService.sendLocation(fix.latitude, fix.longitude)
                // don't yank the target away once the player has already arrived
                if (_hunt.value?.isOrdered == false && !_arrivedAtCurrentHint.value) {
                    retargetToNearestUnvisited()
                }
            }
        }
    }

    override fun onDataChanged(events: DataEventBuffer) {
        for (event in events) {
            if (event.dataItem.uri.path == GpsConstants.ARRIVED_PATH) {
                _arrivedAtCurrentHint.value = true
            }
        }
    }

    fun advanceToNextHint() {
        val current = _currentHint.value ?: return
        visitedHintIds += current.id
        targetNextHint()
    }

    private fun remainingHints(): List<Hint> {
        val remaining = mutableListOf<Hint>()
        val hunt = _hunt.value
        if (hunt != null) {
            for (hint in hunt.hints) {
                if (hint.id !in visitedHintIds) remaining.add(hint)
            }
        }
        return remaining
    }

    private fun targetNextHint() {
        val hunt = _hunt.value ?: return
        val remaining = remainingHints()
        val next = when {
            remaining.isEmpty() -> null
            hunt.isOrdered -> remaining.first()
            else -> nearestTo(remaining) ?: remaining.first()
        }
        if (next == null) {
            // nothing left: current hint stays => "Hunt complete!" remains visible
            _hasMoreHints.value = false
            return
        }
        _currentHint.value = next
        _hasMoreHints.value = remaining.size > 1
        _arrivedAtCurrentHint.value = false
        sendCurrentHintToWatch(next)
    }

    private fun retargetToNearestUnvisited() {
        val remaining = remainingHints()
        val nearest = nearestTo(remaining) ?: return
        if (nearest.id == _currentHint.value?.id) return
        _currentHint.value = nearest
        _hasMoreHints.value = remaining.size > 1
        sendCurrentHintToWatch(nearest)
    }

    private fun nearestTo(hints: List<Hint>): Hint? {
        val lat = lastKnownLat ?: return null
        val lng = lastKnownLng ?: return null
        var nearest: Hint? = null
        var nearestDistance = 0.0
        for (hint in hints) {
            val distance = BearingCalculator.distanceMeters(lat, lng, hint.lat, hint.lng)
            if (nearest == null || distance < nearestDistance) {
                nearest = hint
                nearestDistance = distance
            }
        }
        return nearest
    }

    private fun sendCurrentHintToWatch(hint: Hint) {
        wearSyncService.sendHuntStart(huntId, hint.lat, hint.lng, hint.text)
    }

    override fun onCleared() {
        super.onCleared()
        // leaving the player screen ends the hunt on the watch too => drops its Ongoing Activity
        wearSyncService.sendHuntEnd()
        Wearable.getDataClient(getApplication<Application>()).removeListener(this)
    }
}
