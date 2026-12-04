package ro.kooshmeen.questar.ui.screens.hunt.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import ro.kooshmeen.questar.data.model.TreasureHunt
import ro.kooshmeen.questar.data.repository.HuntRepository

class HuntListViewModel(
    private val repository: HuntRepository = HuntRepository()
) : ViewModel() {

    private val _hunts = MutableStateFlow<List<TreasureHunt>>(emptyList())
    val hunts: StateFlow<List<TreasureHunt>> = _hunts.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        viewModelScope.launch {
            // uncaught, a rejected listener (like permission denied) kills the app
            repository.observeHunts()
                .catch { _error.value = it.message ?: "Could not load hunts" }
                .collect { _hunts.value = it }
        }
    }
}
