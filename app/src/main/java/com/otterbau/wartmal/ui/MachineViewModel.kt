package com.otterbau.wartmal.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.otterbau.wartmal.domain.AppError
import com.otterbau.wartmal.domain.AppResult
import com.otterbau.wartmal.domain.CheckStatus
import com.otterbau.wartmal.domain.GeoPoint
import com.otterbau.wartmal.domain.Machine
import com.otterbau.wartmal.domain.MachineRepository
import com.otterbau.wartmal.domain.RecurrenceInterval
import com.otterbau.wartmal.domain.UpcomingCheck
import com.otterbau.wartmal.domain.WartMalException
import com.otterbau.wartmal.domain.upcomingChecks
import com.otterbau.wartmal.location.DevicePosition
import com.otterbau.wartmal.location.LocationTracker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class RootTab {
    MyDay,
    Machines
}

sealed class Screen {
    data class MachineDetail(val machineId: String) : Screen()
    data object AddMachine : Screen()
    data class EditMachine(val machineId: String) : Screen()
    data class FindMachine(val machineId: String) : Screen()
}

sealed class UiMessage {
    abstract val text: String
    data class Success(override val text: String) : UiMessage()
    data class Error(override val text: String) : UiMessage()
}

@HiltViewModel
class MachineViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val repository: MachineRepository
) : ViewModel() {

    private val locationTracker = LocationTracker(context)

    val devicePosition: StateFlow<DevicePosition?> = locationTracker.position
    val deviceAzimuth: StateFlow<Float> = locationTracker.deviceAzimuth

    private val _locationPermissionGranted = MutableStateFlow(locationTracker.hasLocationPermission)
    val locationPermissionGranted: StateFlow<Boolean> = _locationPermissionGranted.asStateFlow()

    fun refreshLocationPermission() {
        _locationPermissionGranted.value = locationTracker.hasLocationPermission
        if (locationTracker.hasLocationPermission) {
            locationTracker.start()
        }
    }

    private val _machines = MutableStateFlow<List<Machine>>(emptyList())
    val machines: StateFlow<List<Machine>> = _machines.asStateFlow()

    private val _machinesLoaded = MutableStateFlow(false)
    val machinesLoaded: StateFlow<Boolean> = _machinesLoaded.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeMachines().collect { machines ->
                _machines.value = machines
                _machinesLoaded.value = true
            }
        }
    }

    val upcomingChecks: StateFlow<List<UpcomingCheck>> = _machines
        .map { it.upcomingChecks() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _screen = MutableStateFlow<Screen?>(null)
    val screen: StateFlow<Screen?> = _screen.asStateFlow()

    private val _selectedTab = MutableStateFlow(RootTab.MyDay)
    val selectedTab: StateFlow<RootTab> = _selectedTab.asStateFlow()

    private val _uiMessages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 1)
    val uiMessages: SharedFlow<UiMessage> = _uiMessages.asSharedFlow()

    private fun <T> runAction(
        successMessage: (T) -> String? = { null },
        onSuccess: (T) -> Unit = {},
        block: suspend () -> T
    ) {
        viewModelScope.launch {
            val result: AppResult<T> = try {
                AppResult.Success(block())
            } catch (e: WartMalException) {
                AppResult.Failure(AppError.Validation(e.message ?: "Invalid input"))
            } catch (e: IllegalArgumentException) {
                AppResult.Failure(AppError.Validation(e.message ?: "Invalid input"))
            } catch (e: Exception) {
                AppResult.Failure(AppError.Unknown(e.message ?: "An unexpected error occurred"))
            }
            when (result) {
                is AppResult.Success -> {
                    onSuccess(result.value)
                    successMessage(result.value)?.let { emit(UiMessage.Success(it)) }
                }

                is AppResult.Failure -> emit(UiMessage.Error(result.error.message))
            }
        }
    }

    private fun emit(message: UiMessage) {
        _uiMessages.tryEmit(message)
    }

    fun navigateToTab(tab: RootTab) {
        _selectedTab.value = tab
        _screen.value = null
    }

    fun navigateToDetail(machineId: String) {
        _screen.value = Screen.MachineDetail(machineId)
    }

    fun navigateToAddMachine() {
        _screen.value = Screen.AddMachine
    }

    fun navigateToEditMachine(machineId: String) {
        _screen.value = Screen.EditMachine(machineId)
    }

    fun navigateToFindMachine(machineId: String) {
        _screen.value = Screen.FindMachine(machineId)
        startLocationTracking()
    }

    fun startLocationTracking() {
        if (locationTracker.hasLocationPermission) {
            locationTracker.start()
        }
    }

    fun stopLocationTracking() {
        locationTracker.stop()
    }

    fun navigateBack() {
        _screen.value = null
    }

    fun getMachine(id: String): Machine? = _machines.value.find { it.id == id }

    fun addMachine(
        name: String,
        serialNumber: String,
        location: String,
        locationPoint: GeoPoint? = null
    ) {
        runAction(
            successMessage = { "Machine \"${it.name}\" added" },
            onSuccess = { _screen.value = null }
        ) {
            repository.addMachine(name, serialNumber, location, locationPoint)
        }
    }

    fun updateMachine(
        machine: Machine,
        name: String,
        serialNumber: String,
        location: String,
        locationPoint: GeoPoint? = null
    ) {
        runAction(
            successMessage = { "Machine \"${name.trim()}\" saved" },
            onSuccess = { _screen.value = Screen.MachineDetail(machine.id) }
        ) {
            repository.updateMachine(
                machine.copy(
                    name = name,
                    serialNumber = serialNumber,
                    location = location,
                    locationPoint = locationPoint
                )
            )
        }
    }

    fun deleteMachine(id: String) {
        val name = getMachine(id)?.name
        runAction(
            successMessage = {
                if (name != null) "Machine \"$name\" deleted" else "Machine deleted"
            },
            onSuccess = { _screen.value = null }
        ) {
            repository.deleteMachine(id)
        }
    }

    fun addCheck(
        machineId: String,
        title: String,
        description: String,
        recurrence: RecurrenceInterval = RecurrenceInterval.NONE
    ) {
        runAction(
            successMessage = { "Check \"${it.title}\" added" }
        ) {
            repository.addCheck(machineId, title, description, recurrence)
        }
    }

    fun updateCheck(
        machineId: String,
        checkId: String,
        title: String,
        description: String,
        recurrence: RecurrenceInterval = RecurrenceInterval.NONE
    ) {
        runAction(
            onSuccess = { saved ->
                if (saved) {
                    emit(UiMessage.Success("Check \"${title.trim()}\" saved"))
                } else {
                    emit(UiMessage.Error("Check could not be saved"))
                }
            }
        ) {
            repository.updateCheck(machineId, checkId, title, description, recurrence)
        }
    }

    fun updateCheckStatus(
        machineId: String,
        checkId: String,
        status: CheckStatus,
        note: String = ""
    ) {
        val checkTitle = getMachine(machineId)?.checks?.find { it.id == checkId }?.title
        runAction(
            onSuccess = { updated ->
                if (updated) {
                    emit(
                        if (status == CheckStatus.PENDING) {
                            UiMessage.Success("Check \"${checkTitle ?: ""}\" reset")
                        } else {
                            UiMessage.Success(
                                "Check \"${checkTitle ?: ""}\" marked as ${status.label.lowercase()}"
                            )
                        }
                    )
                } else {
                    emit(UiMessage.Error("Check could not be updated"))
                }
            }
        ) {
            repository.updateCheckStatus(machineId, checkId, status, note)
        }
    }

    fun deleteCheck(machineId: String, checkId: String) {
        val title = getMachine(machineId)?.checks?.find { it.id == checkId }?.title
        runAction(
            successMessage = {
                if (title != null) "Check \"$title\" deleted" else "Check deleted"
            }
        ) {
            repository.deleteCheck(machineId, checkId)
        }
    }

    override fun onCleared() {
        locationTracker.stop()
        super.onCleared()
    }
}
