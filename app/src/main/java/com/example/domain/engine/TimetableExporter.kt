package com.example.domain.engine

import com.example.domain.model.*

object TimetableExporter {

    fun toPlainText(timetable: GeneratedTimetable, isSwahili: Boolean = true): String {
        val sb = StringBuilder()
        sb.appendLine("========================================")
        sb.appendLine("EMA USST — RATIBA YA MTIHANI (NECTA)")
        sb.appendLine(timetable.title.uppercase())
        sb.appendLine("========================================")
        sb.appendLine(
            if (isSwahili) {
                "Ngazi: ${timetable.examScope.labelSw} (${timetable.oLevelType.code})"
            } else {
                "Level: ${timetable.examScope.labelEn} (${timetable.oLevelType.code})"
            }
        )
        sb.appendLine(
            if (isSwahili) {
                "Muda: ${timetable.startDate.formatSwahiliFull()} — ${timetable.endDate.formatSwahiliFull()}"
            } else {
                "Period: ${timetable.startDate.isoString()} — ${timetable.endDate.isoString()}"
            }
        )
        sb.appendLine(
            if (isSwahili) {
                "Siku za Kazi: ${timetable.workingDaysCount} | Vipindi: ${timetable.totalSlotsCount} | Karatasi: ${timetable.totalScheduledPapers}"
            } else {
                "Working Days: ${timetable.workingDaysCount} | Slots: ${timetable.totalSlotsCount} | Papers: ${timetable.totalScheduledPapers}"
            }
        )
        if (timetable.compressedMode) {
            sb.appendLine("Compressed Mode: IMEWASHWA (ON)")
        }
        sb.appendLine()

        for (day in timetable.days) {
            sb.appendLine("----------------------------------------")
            sb.appendLine("SIKU ${day.dayIndex}: ${day.date.formatSwahiliFull()}")
            if (day.advanceInstructionsDue.isNotEmpty()) {
                sb.appendLine("  [!] ADVANCE INSTRUCTIONS (SAA 24 KABLA):")
                day.advanceInstructionsDue.forEach { adv ->
                    sb.appendLine("      • ${adv.subjectName} (${adv.level.shortLabel}) — ${adv.labRequired} | ${adv.shiftsSummary}")
                }
            }
            sb.appendLine("  ASUBUHI (08:00):")
            if (day.morningExams.isEmpty()) {
                sb.appendLine("    — Hakuna mtihani")
            } else {
                day.morningExams.forEach { appendExam(sb, it) }
            }
            sb.appendLine("  MCHANA (14:00):")
            if (day.afternoonExams.isEmpty()) {
                sb.appendLine("    — Hakuna mtihani")
            } else {
                day.afternoonExams.forEach { appendExam(sb, it) }
            }
            sb.appendLine()
        }

        if (timetable.skippedDays.isNotEmpty()) {
            sb.appendLine("SIKU ZILIZORUKWA (WIKENDI & SIKUKUU):")
            timetable.skippedDays.forEach {
                sb.appendLine("  • ${it.date.formatShortWithYear()} — ${it.reasonSw}")
            }
        }
        return sb.toString()
    }

    private fun appendExam(sb: StringBuilder, item: ScheduledExamItem) {
        sb.appendLine(
            "    • [${item.paper.level.shortLabel}] ${item.paper.subjectName} (${item.paper.subjectCode}) | ${item.timeRange} | Watahiniwa: ${item.paper.candidateCount}"
        )
        if (item.practicalShifts.isNotEmpty()) {
            val shiftsText = item.practicalShifts.joinToString(" | ") { "${it.labelSw}: ${it.candidateCount} (${it.timeRange})" }
            sb.appendLine("      Mikondo: $shiftsText")
        }
        item.roomAllocations.forEach { room ->
            sb.appendLine("      Chumba: ${room.roomName} (${room.allocatedCandidates}/${room.capacity}) — Msimamizi: ${room.invigilatorName}")
        }
    }

    fun schoolTimetableToText(
        timetable: GeneratedSchoolTimetable,
        filterTitle: String,
        cards: List<PlacedLessonCard>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("========================================")
        sb.appendLine("EMA USST — SCHOOL TIMETABLES (aSc Mode)")
        sb.appendLine("${timetable.title} • $filterTitle")
        sb.appendLine("========================================")
        val days = timetable.bell.activeDays()
        for (day in days) {
            sb.appendLine()
            sb.appendLine("${day.fullSw.uppercase()}:")
            for (p in 0 until timetable.bell.periodsPerDay) {
                val (start, end) = timetable.bell.periodTimeRange(p)
                val slotCards = cards.filter { it.dayIndex == day.index && it.periodIndex == p }
                if (slotCards.isEmpty()) {
                    sb.appendLine("  P${p + 1} ($start–$end): —")
                } else {
                    slotCards.forEach { c ->
                        val dbl = if (c.isDoublePeriod) " [2x]" else ""
                        sb.appendLine("  P${p + 1} ($start–$end): ${c.subjectName} (${c.className}) — ${c.teacherName} | ${c.roomName}$dbl")
                    }
                }
            }
        }
        return sb.toString()
    }
}
