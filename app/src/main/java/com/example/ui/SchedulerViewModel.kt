package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SchedulerRepository
import com.example.domain.engine.TimetableExporter
import com.example.domain.model.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class AppTab(val titleSw: String) {
    GENERATOR("Panga"),
    TIMETABLE("Ratiba"),
    SCHOOL("School"),
    RESOURCES("Rasilimali"),
    SAVED("Maktaba")
}

enum class TimetableLevelFilter(val labelSw: String) {
    ALL("Zote"),
    O_LEVEL("O-Level"),
    A_LEVEL("A-Level"),
    PRACTICALS("Practicals")
}

data class SchedulerUiState(
    val activeTab: AppTab = AppTab.GENERATOR,
    val input: SchedulerInput = DefaultSchoolData.defaultInput(),
    val currentTimetable: GeneratedTimetable? = null,
    val savedTimetables: List<GeneratedTimetable> = emptyList(),
    val selectedExamDetail: ScheduledExamItem? = null,
    val levelFilter: TimetableLevelFilter = TimetableLevelFilter.ALL,
    val searchQuery: String = "",
    val isGenerating: Boolean = false,
    val statusMessage: String? = null
) {
    val previewWorkingDaysCount: Int
        get() {
            if (input.endDate < input.startDate) return 0
            var count = 0
            var cursor = input.startDate
            var guard = 0
            while (cursor <= input.endDate && guard < 365) {
                val holiday = if (input.skipHolidays) {
                    TanzaniaHolidays.findHoliday(cursor, input.customHolidays)
                } else null
                if (!cursor.isWeekend() && holiday == null) {
                    count++
                }
                cursor = cursor.plusDays(1)
                guard++
            }
            return count
        }

    val previewSkippedDaysCount: Int
        get() {
            if (input.endDate < input.startDate) return 0
            var count = 0
            var cursor = input.startDate
            var guard = 0
            while (cursor <= input.endDate && guard < 365) {
                val holiday = if (input.skipHolidays) {
                    TanzaniaHolidays.findHoliday(cursor, input.customHolidays)
                } else null
                if (cursor.isWeekend() || holiday != null) {
                    count++
                }
                cursor = cursor.plusDays(1)
                guard++
            }
            return count
        }
}

class SchedulerViewModel(
    private val repository: SchedulerRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(SchedulerUiState())
    val uiState: StateFlow<SchedulerUiState> = _uiState.asStateFlow()

    init {
        repository.observeSchoolConfig(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing school config", rootError)
                _uiState.update {
                    it.copy(statusMessage = "Imeshindwa kupakia mipangilio ya wingu: ${rootError.localizedMessage ?: "Hitilafu"}")
                }
            }
            .onEach { savedConfig ->
                _uiState.update { it.copy(input = savedConfig) }
            }
            .launchIn(viewModelScope)

        repository.observeSavedTimetables(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved timetables", rootError)
                _uiState.update {
                    it.copy(statusMessage = "Imeshindwa kusawazisha Maktaba: ${rootError.localizedMessage ?: "Hitilafu"}")
                }
            }
            .onEach { list ->
                _uiState.update { it.copy(savedTimetables = list) }
            }
            .launchIn(viewModelScope)
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun updateTitle(title: String) {
        updateInput { it.copy(title = title) }
    }

    fun updateExamScope(scope: ExamScope) {
        updateInput { it.copy(examScope = scope) }
    }

    fun updateOLevelType(type: OLevelExamType) {
        updateInput { it.copy(oLevelType = type) }
    }

    fun updateStartDate(date: ExamDate) {
        updateInput { current ->
            val adjustedEnd = if (current.endDate < date) date.plusDays(11) else current.endDate
            current.copy(startDate = date, endDate = adjustedEnd)
        }
    }

    fun updateEndDate(date: ExamDate) {
        updateInput { it.copy(endDate = date) }
    }

    fun toggleCompressedMode(enabled: Boolean) {
        updateInput { it.copy(compressedMode = enabled) }
    }

    fun toggleSkipHolidays(enabled: Boolean) {
        updateInput { it.copy(skipHolidays = enabled) }
    }

    fun toggleOLevelPracticals(enabled: Boolean) {
        updateInput { it.copy(includeOLevelSciencePracticals = enabled) }
    }

    fun updateOLevelCoreCandidates(count: Int) {
        updateInput { it.copy(oLevelCoreCandidates = count.coerceIn(1, 2000)) }
    }

    fun applyAug2026Preset() {
        updateInput { current ->
            current.copy(
                title = "NECTA Mock O-Level & A-Level (Ago 2026)",
                examScope = ExamScope.BOTH,
                oLevelType = OLevelExamType.CSEE,
                startDate = ExamDate(2026, 8, 10),
                endDate = ExamDate(2026, 8, 21),
                compressedMode = false,
                skipHolidays = true,
                includeOLevelSciencePracticals = true
            )
        }
        _uiState.update { it.copy(statusMessage = "Mfano wa 10–21 Agosti 2026 umepakiwa.") }
    }

    fun toggleCombination(code: String, enabled: Boolean) {
        updateInput { current ->
            current.copy(
                combinations = current.combinations.map {
                    if (it.code == code) it.copy(enabled = enabled) else it
                }
            )
        }
    }

    fun updateCombinationCandidates(code: String, count: Int) {
        updateInput { current ->
            current.copy(
                combinations = current.combinations.map {
                    if (it.code == code) it.copy(candidateCount = count.coerceIn(0, 500)) else it
                }
            )
        }
    }

    fun toggleElective(subjectKey: String, enabled: Boolean) {
        updateInput { current ->
            current.copy(
                oLevelElectives = current.oLevelElectives.map {
                    if (it.subjectKey == subjectKey) it.copy(enabled = enabled) else it
                }
            )
        }
    }

    fun updateElectiveCandidates(subjectKey: String, count: Int) {
        updateInput { current ->
            current.copy(
                oLevelElectives = current.oLevelElectives.map {
                    if (it.subjectKey == subjectKey) it.copy(candidateCount = count.coerceIn(0, 1000)) else it
                }
            )
        }
    }

    fun addRoom(name: String, capacity: Int, isLab: Boolean, labType: String?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || capacity <= 0) return
        val newRoom = ExamRoom(
            id = "room_${System.currentTimeMillis()}",
            name = cleanName,
            capacity = capacity.coerceIn(5, 1000),
            isLab = isLab,
            labType = if (isLab) labType else null
        )
        updateInput { it.copy(rooms = it.rooms + newRoom) }
    }

    fun removeRoom(roomId: String) {
        updateInput { it.copy(rooms = it.rooms.filterNot { r -> r.id == roomId }) }
    }

    fun addInvigilator(name: String, department: String, taughtSubjectKeys: Set<String>) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return
        val newInv = Invigilator(
            id = "inv_${System.currentTimeMillis()}",
            name = cleanName,
            department = department.trim().ifEmpty { "Idara ya Taaluma" },
            taughtSubjectKeys = taughtSubjectKeys
        )
        updateInput { it.copy(invigilators = it.invigilators + newInv) }
    }

    fun removeInvigilator(id: String) {
        updateInput { it.copy(invigilators = it.invigilators.filterNot { inv -> inv.id == id }) }
    }

    fun addCustomHoliday(date: ExamDate) {
        updateInput { it.copy(customHolidays = it.customHolidays + date) }
    }

    fun removeCustomHoliday(date: ExamDate) {
        updateInput { it.copy(customHolidays = it.customHolidays - date) }
    }

    fun resetSchoolResourcesToDefault() {
        val defaults = DefaultSchoolData.defaultInput()
        updateInput {
            it.copy(
                combinations = defaults.combinations,
                oLevelElectives = defaults.oLevelElectives,
                rooms = defaults.rooms,
                invigilators = defaults.invigilators,
                customHolidays = emptySet()
            )
        }
        _uiState.update { it.copy(statusMessage = "Rasilimali zimerejeshwa kwenye mpangilio wa awali.") }
    }

    fun generateTimetable() {
        val currentInput = _uiState.value.input
        _uiState.update { it.copy(isGenerating = true) }
        viewModelScope.launch {
            val result = repository.generateTimetable(currentInput)
            _uiState.update {
                it.copy(
                    isGenerating = false,
                    currentTimetable = result,
                    activeTab = AppTab.TIMETABLE,
                    levelFilter = TimetableLevelFilter.ALL,
                    searchQuery = "",
                    statusMessage = "Ratiba imezalishwa: karatasi ${result.totalScheduledPapers} katika siku ${result.workingDaysCount} za kazi."
                )
            }
        }
    }

    fun saveCurrentTimetable() {
        val tt = _uiState.value.currentTimetable ?: return
        viewModelScope.launch {
            val result = repository.saveTimetable(tt)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(statusMessage = "Ratiba '${tt.title}' imehifadhiwa kwenye Maktaba (Wingu).") }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(statusMessage = "Imeshindwa kuhifadhi ratiba: ${e.localizedMessage ?: "Hitilafu"}") }
                }
            )
        }
    }

    fun openSavedTimetable(timetable: GeneratedTimetable) {
        _uiState.update {
            it.copy(
                currentTimetable = timetable,
                activeTab = AppTab.TIMETABLE,
                levelFilter = TimetableLevelFilter.ALL,
                searchQuery = ""
            )
        }
    }

    fun deleteSavedTimetable(id: String) {
        viewModelScope.launch {
            val result = repository.deleteTimetable(id)
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(statusMessage = "Ratiba imefutwa kwenye Maktaba.") }
                },
                onFailure = { e ->
                    _uiState.update { it.copy(statusMessage = "Imeshindwa kufuta ratiba: ${e.localizedMessage ?: "Hitilafu"}") }
                }
            )
        }
    }

    fun setLevelFilter(filter: TimetableLevelFilter) {
        _uiState.update { it.copy(levelFilter = filter) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openExamDetail(item: ScheduledExamItem?) {
        _uiState.update { it.copy(selectedExamDetail = item) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun exportTimetableText(timetable: GeneratedTimetable): String {
        return TimetableExporter.toPlainText(timetable, isSwahili = true)
    }

    private fun updateInput(transform: (SchedulerInput) -> SchedulerInput) {
        val updated = transform(_uiState.value.input)
        _uiState.update { it.copy(input = updated) }
        viewModelScope.launch {
            repository.saveSchoolConfig(updated).onFailure { e ->
                _uiState.update {
                    it.copy(statusMessage = "Imeshindwa kuhifadhi mipangilio: ${e.localizedMessage ?: "Hitilafu"}")
                }
            }
        }
    }

    private companion object {
        const val TAG = "SchedulerVM"
    }
}
