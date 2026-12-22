package feature.ukpt.client.ui

import androidx.lifecycle.ViewModel
import dev.enro.complete
import dev.enro.navigationHandle
import dev.enro.requestClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ConfirmResetViewModel : ViewModel() {

    private val navigation by navigationHandle<ConfirmResetDestination>()

    private val _confirmed = MutableStateFlow(false)
    val confirmed: StateFlow<Boolean> get() = _confirmed

    fun onConfirm() {
        navigation.complete()
    }

    fun onDismiss() {
        navigation.requestClose()
    }
}
