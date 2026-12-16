package com.example.domain.model

enum class SchoolDay(val index: Int, val shortSw: String, val fullSw: String) {
    MONDAY(0, "JUM", "Jumatatu"),
    TUESDAY(1, "JNN", "Jumanne"),
    WEDNESDAY(2, "JTN", "Jumatano"),
    THURSDAY(3, "ALH", "Alhamisi"),
    FRIDAY(4, "IJM", "Ijumaa"),
    SATURDAY(5, "JMO", "Jumamosi")
}

data class SchoolBellConfig(
    val daysCount: Int = 5, // 5 = Mon-Fri, 6 = Mon-Sat
    val periodsPerDay: Int = 8,
    val startHour: Int = 8,
    val startMinute: Int = 0,
    val periodDurationMinutes: Int = 40,
    val shortBreakAfterPeriod: Int = 3, // after P3 (1-indexed)
    val shortBreakMinutes: Int = 20,
    val lunchBreakAfterPeriod: Int = 6, // after P6 (1-indexed)
    val lunchBreakMinutes: Int = 50
) {
    fun activeDays(): List<SchoolDay> = SchoolDay.entries.take(daysCount.coerceIn(5, 6))

    fun periodTimeRange(periodIndex: Int): Pair<String, String> {
        var currentMins = startHour * 60 + startMinute
        for (p in 0..periodIndex) {
            val start = currentMins
            val end = start + periodDurationMinutes
            if (p == periodIndex) {
                return formatMins(start) to formatMins(end)
            }
            currentMins = end
            val oneBased = p + 1
            if (oneBased == shortBreakAfterPeriod) currentMins += shortBreakMinutes
            if (oneBased == lunchBreakAfterPeriod) currentMins += lunchBreakMinutes
        }
        return "08:00" to "08:40"
    }

    fun shortBreakTimeRange(): String? {
        if (shortBreakAfterPeriod !in 1 until periodsPerDay) return null
        val prevEnd = periodTimeRange(shortBreakAfterPeriod - 1).second
        val parts = prevEnd.split(":")
        val endMins = (parts[0].toInt() * 60 + parts[1].toInt()) + shortBreakMinutes
        return "$prevEnd – ${formatMins(endMins)}"
    }

    fun lunchBreakTimeRange(): String? {
        if (lunchBreakAfterPeriod !in 1 until periodsPerDay) return null
        val prevEnd = periodTimeRange(lunchBreakAfterPeriod - 1).second
        val parts = prevEnd.split(":")
        val endMins = (parts[0].toInt() * 60 + parts[1].toInt()) + lunchBreakMinutes
        return "$prevEnd – ${formatMins(endMins)}"
    }

    private fun formatMins(total: Int): String = "%02d:%02d".format(total / 60, total % 60)
}

data class SchoolSubjectDef(
    val id: String,
    val shortCode: String,
    val name: String,
    val colorArgb: Long,
    val isHeavyMorningPreferred: Boolean = false,
    val requiresLabType: String? = null
)

data class SchoolClassDef(
    val id: String,
    val name: String,
    val homeRoomId: String
)

data class SchoolTeacherDef(
    val id: String,
    val name: String,
    val initials: String,
    val maxPeriodsPerDay: Int = 6,
    /**
     * Keys encoded as "${dayIndex}_${periodIndex}" representing periods when teacher is UNAVAILABLE (Red Time-Off).
     */
    val unavailableSlots: Set<String> = emptySet()
)

data class SchoolLessonSpec(
    val id: String,
    val classId: String,
    val subjectId: String,
    val teacherId: String,
    val periodsPerWeek: Int,
    val doublePeriodsCount: Int = 0, // Each double period consumes 2 periodsPerWeek
    val roomIdOverride: String? = null
)

data class SchoolConstraintsConfig(
    val avoidSameSubjectTwicePerDay: Boolean = true,
    val distributeEvenlyAcrossWeek: Boolean = true,
    val heavySubjectsInMorning: Boolean = true,
    val respectTeacherTimeOff: Boolean = true,
    val respectTeacherMaxPerDay: Boolean = true
)

data class SchoolTimetableInput(
    val title: String = "Ratiba Kuu ya Vipindi (aSc Mode)",
    val bell: SchoolBellConfig = SchoolBellConfig(),
    val classes: List<SchoolClassDef>,
    val subjects: List<SchoolSubjectDef>,
    val teachers: List<SchoolTeacherDef>,
    val rooms: List<ExamRoom>,
    val lessons: List<SchoolLessonSpec>,
    val constraints: SchoolConstraintsConfig = SchoolConstraintsConfig()
)

data class PlacedLessonCard(
    val id: String,
    val lessonId: String,
    val classId: String,
    val className: String,
    val subjectId: String,
    val subjectShort: String,
    val subjectName: String,
    val colorArgb: Long,
    val teacherId: String,
    val teacherName: String,
    val teacherInitials: String,
    val roomId: String,
    val roomName: String,
    val dayIndex: Int,
    val periodIndex: Int,
    val isDoublePeriod: Boolean,
    val isDoubleFirstHalf: Boolean = false,
    val groupBlockId: String
)

data class UnplacedLessonSummary(
    val className: String,
    val subjectName: String,
    val teacherName: String,
    val remainingPeriods: Int,
    val reasonSw: String
)

data class GeneratedSchoolTimetable(
    val id: String,
    val title: String,
    val bell: SchoolBellConfig,
    val cards: List<PlacedLessonCard>,
    val totalRequestedPeriods: Int,
    val totalPlacedPeriods: Int,
    val unplaced: List<UnplacedLessonSummary>,
    val createdAtMillis: Long
)

object SubjectColorPalette {
    val curatedColors: List<Long> = listOf(
        0xFF2563EB, // Cobalt Blue
        0xFF7C3AED, // Royal Violet
        0xFF059669, // Emerald
        0xFF16A34A, // Leaf Green
        0xFFEA580C, // Warm Tangerine
        0xFFD97706, // Amber Gold
        0xFFDB2777, // Rose Pink
        0xFF0D9488, // Teal
        0xFF4F46E5, // Indigo
        0xFF0284C7, // Sky Blue
        0xFFB45309, // Terracotta
        0xFFDC2626  // Crimson
    )
}
