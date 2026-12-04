package ro.kooshmeen.questar.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppViewModel : ViewModel() {

    private val _isCreatorMode = MutableStateFlow(false)
    val isCreatorMode: StateFlow<Boolean> = _isCreatorMode.asStateFlow()

    fun toggleCreatorMode() {
        _isCreatorMode.value = !_isCreatorMode.value
    }
}
