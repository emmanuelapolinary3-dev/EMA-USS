package com.example.domain.model

enum class ExamScope(val labelSw: String, val labelEn: String) {
    O_LEVEL_ONLY("O-Level Pekee", "O-Level Only"),
    A_LEVEL_ONLY("A-Level Pekee", "A-Level Only"),
    BOTH("O-Level & A-Level", "O-Level & A-Level")
}

enum class OLevelExamType(val code: String, val labelSw: String, val theoryMinutes: Int) {
    CSEE("CSEE", "Kidato cha 4 (CSEE)", 180),
    FTNA("FTNA", "Kidato cha 2 (FTNA)", 150)
}

enum class EducationLevel(val shortLabel: String) {
    O_LEVEL("O-Level"),
    A_LEVEL("A-Level")
}

enum class SessionPeriod(
    val startTime: String,
    val labelSw: String,
    val labelEn: String
) {
    MORNING("08:00", "Asubuhi", "Morning"),
    AFTERNOON("14:00", "Mchana", "Afternoon")
}

enum class SubjectCategory {
    O_CORE,
    O_ELECTIVE,
    A_GENERAL,
    A_COMBINATION
}

enum class WarningSeverity {
    INFO,
    WARNING,
    CRITICAL
}

data class ExamPaperSpec(
    val id: String,
    val subjectCode: String,
    val subjectName: String,
    val baseSubjectKey: String,
    val paperNumber: Int,
    val isPractical: Boolean,
    val durationMinutes: Int,
    val level: EducationLevel,
    val category: SubjectCategory,
    val candidateCount: Int,
    val priorityOrder: Int,
    val requiredLabType: String? = null
)

data class CombinationDefinition(
    val code: String,
    val nameSw: String,
    val subjectKeys: Set<String>,
    val candidateCount: Int,
    val enabled: Boolean = true
)

data class OLevelElectiveConfig(
    val subjectKey: String,
    val subjectCode: String,
    val subjectName: String,
    val candidateCount: Int,
    val hasPracticalInCsee: Boolean,
    val practicalLabType: String?,
    val enabled: Boolean = true,
    /**
     * Stream/group tags (e.g., "SCIENCE", "BUSINESS", "ARTS").
     * Electives sharing a stream tag cannot run in parallel because the same students take them.
     */
    val studentStreams: Set<String>
)

data class ExamRoom(
    val id: String,
    val name: String,
    val capacity: Int,
    val isLab: Boolean = false,
    val labType: String? = null // e.g., "PHYSICS", "CHEMISTRY", "BIOLOGY", "COMPUTER"
)

data class Invigilator(
    val id: String,
    val name: String,
    val department: String,
    val taughtSubjectKeys: Set<String>
)

data class RoomAllocation(
    val roomName: String,
    val isLab: Boolean,
    val allocatedCandidates: Int,
    val capacity: Int,
    val invigilatorName: String,
    val invigilatorDepartment: String
)

data class PracticalShift(
    val shiftCode: String,
    val labelSw: String,
    val candidateCount: Int,
    val timeRange: String,
    val labName: String
)

data class ScheduledExamItem(
    val id: String,
    val paper: ExamPaperSpec,
    val date: ExamDate,
    val session: SessionPeriod,
    val timeRange: String,
    val roomAllocations: List<RoomAllocation>,
    val practicalShifts: List<PracticalShift>,
    val advanceInstructionsDate: ExamDate?,
    val ruleNotes: List<String>
)

data class AdvanceInstructionAlert(
    val prepDate: ExamDate,
    val practicalDate: ExamDate,
    val subjectName: String,
    val level: EducationLevel,
    val labRequired: String,
    val shiftsSummary: String
)

data class TimetableDay(
    val dayIndex: Int,
    val date: ExamDate,
    val morningExams: List<ScheduledExamItem>,
    val afternoonExams: List<ScheduledExamItem>,
    val advanceInstructionsDue: List<AdvanceInstructionAlert>
)

data class SchedulerWarning(
    val severity: WarningSeverity,
    val title: String,
    val message: String
)

data class SchedulerInput(
    val title: String,
    val examScope: ExamScope,
    val oLevelType: OLevelExamType,
    val startDate: ExamDate,
    val endDate: ExamDate,
    val compressedMode: Boolean,
    val skipHolidays: Boolean,
    val oLevelCoreCandidates: Int,
    val includeOLevelSciencePracticals: Boolean,
    val combinations: List<CombinationDefinition>,
    val oLevelElectives: List<OLevelElectiveConfig>,
    val rooms: List<ExamRoom>,
    val invigilators: List<Invigilator>,
    val customHolidays: Set<ExamDate> = emptySet()
)

data class GeneratedTimetable(
    val id: String,
    val title: String,
    val examScope: ExamScope,
    val oLevelType: OLevelExamType,
    val startDate: ExamDate,
    val endDate: ExamDate,
    val compressedMode: Boolean,
    val workingDaysCount: Int,
    val totalSlotsCount: Int,
    val totalScheduledPapers: Int,
    val days: List<TimetableDay>,
    val skippedDays: List<SkippedDay>,
    val warnings: List<SchedulerWarning>,
    val unscheduledPapers: List<ExamPaperSpec>,
    val createdAtMillis: Long
)
