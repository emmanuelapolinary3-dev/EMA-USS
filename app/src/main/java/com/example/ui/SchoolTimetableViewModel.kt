package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.repository.SchedulerRepository
import com.example.domain.engine.SwapValidationResult
import com.example.domain.engine.TimetableExporter
import com.example.domain.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SchoolSubTab(val titleSw: String) {
    GRID("Jedwali"),
    LESSONS("Masomo"),
    TEACHERS("Walimu"),
    SETTINGS("Mpangilio")
}

enum class SchoolGridViewMode(val labelSw: String) {
    BY_CLASS("Darasa"),
    BY_TEACHER("Mwalimu"),
    BY_ROOM("Chumba"),
    MASTER("Zote")
}

data class SchoolTimetableUiState(
    val subTab: SchoolSubTab = SchoolSubTab.GRID,
    val viewMode: SchoolGridViewMode = SchoolGridViewMode.BY_CLASS,
    val input: SchoolTimetableInput = DefaultSchoolTimetableData.defaultInput(),
    val timetable: GeneratedSchoolTimetable? = null,
    val selectedClassId: String = "cls_1a",
    val selectedTeacherId: String = "tch_juma",
    val selectedRoomId: String = "lab_phy",
    val timeOffTeacherId: String = "tch_juma",
    val selectedCard: PlacedLessonCard? = null,
    val movingCard: PlacedLessonCard? = null,
    val isGenerating: Boolean = false,
    val statusMessage: String? = null
)

class SchoolTimetableViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SchedulerRepository(AppDatabase.getInstance(application).timetableDao())

    private val _uiState = MutableStateFlow(SchoolTimetableUiState())
    val uiState: StateFlow<SchoolTimetableUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val (savedInput, savedGenerated) = repository.schoolTimetableState.first()
            if (savedGenerated != null) {
                _uiState.update {
                    it.copy(
                        input = savedInput,
                        timetable = savedGenerated,
                        selectedClassId = savedInput.classes.firstOrNull()?.id ?: "cls_1a",
                        selectedTeacherId = savedInput.teachers.firstOrNull()?.id ?: "tch_juma",
                        selectedRoomId = savedInput.rooms.firstOrNull()?.id ?: "lab_phy",
                        timeOffTeacherId = savedInput.teachers.firstOrNull()?.id ?: "tch_juma"
                    )
                }
            } else {
                val initialGen = repository.generateSchoolTimetable(savedInput)
                repository.saveSchoolTimetableState(savedInput, initialGen)
                _uiState.update {
                    it.copy(
                        input = savedInput,
                        timetable = initialGen
                    )
                }
            }
        }
    }

    fun selectSubTab(tab: SchoolSubTab) {
        _uiState.update { it.copy(subTab = tab, movingCard = null) }
    }

    fun selectViewMode(mode: SchoolGridViewMode) {
        _uiState.update { it.copy(viewMode = mode, movingCard = null) }
    }

    fun selectClass(id: String) {
        _uiState.update { it.copy(selectedClassId = id, movingCard = null) }
    }

    fun selectTeacher(id: String) {
        _uiState.update { it.copy(selectedTeacherId = id, movingCard = null) }
    }

    fun selectRoom(id: String) {
        _uiState.update { it.copy(selectedRoomId = id, movingCard = null) }
    }

    fun selectTimeOffTeacher(id: String) {
        _uiState.update { it.copy(timeOffTeacherId = id) }
    }

    fun openCardDetail(card: PlacedLessonCard?) {
        _uiState.update { it.copy(selectedCard = card) }
    }

    fun startMoveMode(card: PlacedLessonCard) {
        _uiState.update {
            it.copy(
                selectedCard = null,
                movingCard = card,
                viewMode = SchoolGridViewMode.BY_CLASS,
                selectedClassId = card.classId,
                statusMessage = "Gusa kipindi unachotaka kuhamishia '${card.subjectShort}'."
            )
        }
    }

    fun cancelMoveMode() {
        _uiState.update { it.copy(movingCard = null) }
    }

    fun validateMoveTarget(card: PlacedLessonCard, targetDay: Int, targetPeriod: Int): SwapValidationResult {
        val tt = _uiState.value.timetable ?: return SwapValidationResult(false, "Hakuna ratiba")
        return repository.validateSchoolMove(tt, card, targetDay, targetPeriod, _uiState.value.input.teachers)
    }

    fun executeMoveOrSwap(targetDay: Int, targetPeriod: Int) {
        val state = _uiState.value
        val tt = state.timetable ?: return
        val card = state.movingCard ?: return
        val check = repository.validateSchoolMove(tt, card, targetDay, targetPeriod, state.input.teachers)
        if (!check.isSafe) {
            _uiState.update { it.copy(statusMessage = check.conflictMessageSw ?: "Kuna mgongano katika kipindi hicho.") }
            return
        }
        val updated = repository.applySchoolMove(tt, card, targetDay, targetPeriod)
        _uiState.update {
            it.copy(
                timetable = updated,
                movingCard = null,
                statusMessage = "${card.subjectShort} imehamishwa bila mgongano."
            )
        }
        persistCurrent()
    }

    fun regenerateTimetable() {
        val currentInput = _uiState.value.input
        _uiState.update { it.copy(isGenerating = true, movingCard = null) }
        viewModelScope.launch {
            val generated = repository.generateSchoolTimetable(currentInput)
            repository.saveSchoolTimetableState(currentInput, generated)
            _uiState.update {
                it.copy(
                    isGenerating = false,
                    timetable = generated,
                    subTab = SchoolSubTab.GRID,
                    statusMessage = "Ratiba ya Shule imepangwa: vipindi ${generated.totalPlacedPeriods}/${generated.totalRequestedPeriods}."
                )
            }
        }
    }

    fun toggleTeacherTimeOff(teacherId: String, dayIndex: Int, periodIndex: Int) {
        val key = "${dayIndex}_$periodIndex"
        updateInput { input ->
            input.copy(
                teachers = input.teachers.map { tch ->
                    if (tch.id == teacherId) {
                        val updated = if (key in tch.unavailableSlots) {
                            tch.unavailableSlots - key
                        } else {
                            tch.unavailableSlots + key
                        }
                        tch.copy(unavailableSlots = updated)
                    } else tch
                }
            )
        }
    }

    fun toggleTeacherDayOff(teacherId: String, dayIndex: Int) {
        val periods = _uiState.value.input.bell.periodsPerDay
        updateInput { input ->
            input.copy(
                teachers = input.teachers.map { tch ->
                    if (tch.id == teacherId) {
                        val dayKeys = (0 until periods).map { p -> "${dayIndex}_$p" }.toSet()
                        val allOff = dayKeys.all { it in tch.unavailableSlots }
                        val updated = if (allOff) tch.unavailableSlots - dayKeys else tch.unavailableSlots + dayKeys
                        tch.copy(unavailableSlots = updated)
                    } else tch
                }
            )
        }
    }

    fun updateTeacherMaxPerDay(teacherId: String, maxPeriods: Int) {
        updateInput { input ->
            input.copy(
                teachers = input.teachers.map {
                    if (it.id == teacherId) it.copy(maxPeriodsPerDay = maxPeriods.coerceIn(1, 10)) else it
                }
            )
        }
    }

    fun updateSubjectColor(subjectId: String, colorArgb: Long) {
        updateInput { input ->
            val updatedSubjects = input.subjects.map {
                if (it.id == subjectId) it.copy(colorArgb = colorArgb) else it
            }
            input.copy(subjects = updatedSubjects)
        }
        // Reflect color update immediately on active timetable cards too
        _uiState.update { st ->
            val tt = st.timetable?.let { cur ->
                cur.copy(cards = cur.cards.map { c -> if (c.subjectId == subjectId) c.copy(colorArgb = colorArgb) else c })
            }
            st.copy(timetable = tt)
        }
    }

    fun addOrUpdateLesson(
        lessonId: String?,
        classId: String,
        subjectId: String,
        teacherId: String,
        periodsPerWeek: Int,
        doublePeriodsCount: Int
    ) {
        updateInput { input ->
            val cleanPeriods = periodsPerWeek.coerceIn(1, 15)
            val cleanDoubles = doublePeriodsCount.coerceIn(0, cleanPeriods / 2)
            val updatedLessons = if (lessonId != null) {
                input.lessons.map {
                    if (it.id == lessonId) {
                        it.copy(
                            classId = classId,
                            subjectId = subjectId,
                            teacherId = teacherId,
                            periodsPerWeek = cleanPeriods,
                            doublePeriodsCount = cleanDoubles
                        )
                    } else it
                }
            } else {
                input.lessons + SchoolLessonSpec(
                    id = "lsn_${System.currentTimeMillis()}",
                    classId = classId,
                    subjectId = subjectId,
                    teacherId = teacherId,
                    periodsPerWeek = cleanPeriods,
                    doublePeriodsCount = cleanDoubles
                )
            }
            input.copy(lessons = updatedLessons)
        }
    }

    fun deleteLesson(lessonId: String) {
        updateInput { input ->
            input.copy(lessons = input.lessons.filterNot { it.id == lessonId })
        }
    }

    fun addClass(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val roomId = "room_${System.currentTimeMillis()}"
        val classId = "cls_${System.currentTimeMillis()}"
        updateInput { input ->
            input.copy(
                rooms = input.rooms + ExamRoom(roomId, "Darasa $clean", 45, isLab = false),
                classes = input.classes + SchoolClassDef(classId, clean, roomId)
            )
        }
    }

    fun addTeacher(name: String, maxPerDay: Int) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val parts = clean.replace("Mwl.", "").trim().split(" ").filter { it.isNotBlank() }
        val initials = parts.take(2).joinToString("") { "${it.first().uppercaseChar()}." }.ifEmpty { "M." }
        updateInput { input ->
            input.copy(
                teachers = input.teachers + SchoolTeacherDef(
                    id = "tch_${System.currentTimeMillis()}",
                    name = clean,
                    initials = initials,
                    maxPeriodsPerDay = maxPerDay.coerceIn(1, 10)
                )
            )
        }
    }

    fun updateBellConfig(transform: (SchoolBellConfig) -> SchoolBellConfig) {
        updateInput { it.copy(bell = transform(it.bell)) }
    }

    fun updateConstraints(transform: (SchoolConstraintsConfig) -> SchoolConstraintsConfig) {
        updateInput { it.copy(constraints = transform(it.constraints)) }
    }

    fun resetToDefault() {
        val def = DefaultSchoolTimetableData.defaultInput()
        _uiState.update {
            it.copy(
                input = def,
                selectedClassId = def.classes.first().id,
                selectedTeacherId = def.teachers.first().id,
                timeOffTeacherId = def.teachers.first().id,
                movingCard = null
            )
        }
        regenerateTimetable()
    }

    fun exportVisibleTimetableText(): String {
        val state = _uiState.value
        val tt = state.timetable ?: return ""
        val (title, cards) = when (state.viewMode) {
            SchoolGridViewMode.BY_CLASS -> {
                val cls = state.input.classes.firstOrNull { it.id == state.selectedClassId }
                (cls?.name ?: "Darasa") to tt.cards.filter { it.classId == state.selectedClassId }
            }
            SchoolGridViewMode.BY_TEACHER -> {
                val tch = state.input.teachers.firstOrNull { it.id == state.selectedTeacherId }
                (tch?.name ?: "Mwalimu") to tt.cards.filter { it.teacherId == state.selectedTeacherId }
            }
            SchoolGridViewMode.BY_ROOM -> {
                val rm = state.input.rooms.firstOrNull { it.id == state.selectedRoomId }
                (rm?.name ?: "Chumba") to tt.cards.filter { it.roomId == state.selectedRoomId }
            }
            SchoolGridViewMode.MASTER -> "Ratiba Kuu (Madarasa Yote)" to tt.cards
        }
        return TimetableExporter.schoolTimetableToText(tt, title, cards)
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun updateInput(transform: (SchoolTimetableInput) -> SchoolTimetableInput) {
        val updated = transform(_uiState.value.input)
        _uiState.update { it.copy(input = updated) }
        persistCurrent()
    }

    private fun persistCurrent() {
        val st = _uiState.value
        viewModelScope.launch {
            repository.saveSchoolTimetableState(st.input, st.timetable)
        }
    }
}
