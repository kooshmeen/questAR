package ro.kooshmeen.questar.ui.screens.hunt.creator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ro.kooshmeen.questar.data.model.Hint
import ro.kooshmeen.questar.data.model.TreasureHunt
import ro.kooshmeen.questar.data.repository.HuntRepository
import java.util.UUID

class HuntCreatorViewModel(
    private val huntId: String?,
    private val repository: HuntRepository = HuntRepository()
) : ViewModel() {

    private val _hunt = MutableStateFlow(TreasureHunt())
    val hunt: StateFlow<TreasureHunt> = _hunt.asStateFlow()

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        if (huntId != null) {
            viewModelScope.launch {
                val loaded = repository.getHunt(huntId)
                if (loaded != null) _hunt.value = loaded
            }
        }
    }

    fun setOrdered(isOrdered: Boolean) {
        _hunt.value = _hunt.value.copy(isOrdered = isOrdered)
    }

    fun addHint(lat: Double, lng: Double) {
        val newHint = Hint(id = UUID.randomUUID().toString(), lat = lat, lng = lng)
        val hunt = _hunt.value
        _hunt.value = hunt.copy(hints = hunt.hints + newHint)
    }

    fun updateHintText(hintId: String, text: String) {
        val hunt = _hunt.value
        val hints = mutableListOf<Hint>()
        for (hint in hunt.hints) {
            if (hint.id == hintId) {
                hints.add(hint.copy(text = text))
            } else {
                hints.add(hint)
            }
        }
        _hunt.value = hunt.copy(hints = hints)
    }

    fun attachArAnchor(hintId: String, cloudAnchorId: String) {
        val hunt = _hunt.value
        val hints = mutableListOf<Hint>()
        for (hint in hunt.hints) {
            if (hint.id == hintId) {
                hints.add(hint.copy(arAnchorId = cloudAnchorId))
            } else {
                hints.add(hint)
            }
        }
        _hunt.value = hunt.copy(hints = hints)
    }

    fun removeHint(hintId: String) {
        val hunt = _hunt.value
        val hints = mutableListOf<Hint>()
        for (hint in hunt.hints) {
            if (hint.id != hintId) hints.add(hint)
        }
        _hunt.value = hunt.copy(hints = hints)
    }

    fun moveHint(fromIndex: Int, toIndex: Int) {
        val hunt = _hunt.value
        val hints = hunt.hints.toMutableList()
        if (fromIndex !in hints.indices || toIndex !in hints.indices) return
        val item = hints.removeAt(fromIndex)
        hints.add(toIndex, item)
        _hunt.value = hunt.copy(hints = hints)
    }

    fun save(name: String) {
        viewModelScope.launch {
            val toSave = _hunt.value.copy(id = huntId ?: "", name = name)
            repository.saveHunt(toSave)
            _saved.value = true
        }
    }
}
