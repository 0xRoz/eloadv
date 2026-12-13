package br.com.eloadv.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.eloadv.app.data.CheckQuery
import br.com.eloadv.app.data.CheckResult
import br.com.eloadv.app.data.DemoAction
import br.com.eloadv.app.data.DemoProblem
import br.com.eloadv.app.data.EloAdvRepository
import br.com.eloadv.app.data.InMemoryDemoRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class UiControls(
    val busy: Boolean = false,
    val offline: Boolean = false,
    val dark: Boolean? = null,
    val message: String? = null,
)

class EloAdvViewModel(
    private val repository: EloAdvRepository = InMemoryDemoRepository(),
) : ViewModel() {
    val scenario = repository.state
    private val controls = MutableStateFlow(UiControls())
    val ui = controls.asStateFlow()

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                repository.refresh()
            }
        }
    }

    fun execute(action: DemoAction, onSuccess: () -> Unit = {}) {
        if (controls.value.offline && action != DemoAction.SignOut) {
            controls.update {
                it.copy(message = "Sem rede na simulação. Restaure a conexão e tente novamente.")
            }
            return
        }
        runOperation(simulateDelay = action != DemoAction.SignOut) {
            repository.execute(action)
            onSuccess()
        }
    }

    fun consult(query: CheckQuery, onResult: (CheckResult) -> Unit) {
        if (controls.value.offline) {
            onResult(CheckResult.UNAVAILABLE)
            return
        }
        runOperation { onResult(repository.check(query)) }
    }

    private fun runOperation(simulateDelay: Boolean = true, operation: suspend () -> Unit) {
        if (controls.value.busy) return
        controls.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try {
                if (simulateDelay) delay(250)
                operation()
            } catch (failure: DemoProblem) {
                repository.refresh()
                controls.update { it.copy(message = failure.message) }
            } finally {
                controls.update { it.copy(busy = false) }
            }
        }
    }

    fun setOffline(offline: Boolean) {
        controls.update { it.copy(offline = offline, message = null) }
    }

    fun setDark(dark: Boolean) {
        controls.update { it.copy(dark = dark) }
    }

    fun clearMessage() {
        controls.update { it.copy(message = null) }
    }
}
