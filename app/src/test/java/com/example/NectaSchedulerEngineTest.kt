package com.example

import com.example.domain.engine.NectaSchedulerEngine
import com.example.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class NectaSchedulerEngineTest {

    private val engine = NectaSchedulerEngine()

    @Test
    fun aug2026Preset_produces10WorkingDaysAnd20SlotsAndZeroUnscheduled() {
        val input = DefaultSchoolData.defaultInput()
        val result = engine.generate(input)

        assertEquals(10, result.workingDaysCount)
        assertEquals(20, result.totalSlotsCount)
        assertTrue("Expected no unscheduled papers, got ${result.unscheduledPapers.map { it.id }}", result.unscheduledPapers.isEmpty())
        assertEquals(2, result.skippedDays.size) // 15 Aug Sat, 16 Aug Sun

        // Day 1 Morning: General Studies (A-Level) & Civics (O-Level)
        val day1MorningKeys = result.days[0].morningExams.map { it.paper.baseSubjectKey }.toSet()
        assertTrue("AL_GS" in day1MorningKeys)
        assertTrue("OL_CIVICS" in day1MorningKeys)

        // Day 1 Afternoon: BAM (A-Level) & Kiswahili (O-Level)
        val day1AfternoonKeys = result.days[0].afternoonExams.map { it.paper.baseSubjectKey }.toSet()
        assertTrue("AL_BAM" in day1AfternoonKeys)
        assertTrue("OL_KISWAHILI" in day1AfternoonKeys)

        // Day 2 Morning: Physics 1, History 1, Economics 1 (A-Level parallel) & English Language (O-Level)
        val day2MorningIds = result.days[1].morningExams.map { it.paper.id }.toSet()
        assertTrue("AL_PHYSICS_1" in day2MorningIds)
        assertTrue("AL_HISTORY_1" in day2MorningIds)
        assertTrue("AL_ECONOMICS_1" in day2MorningIds)
        assertTrue("OL_ENGLISH_1" in day2MorningIds)
    }

    @Test
    fun paperSequenceAndSameDayRule_enforcedWhenCompressedOff() {
        val input = DefaultSchoolData.defaultInput().copy(compressedMode = false)
        val result = engine.generate(input)

        val paperLocations = mutableMapOf<String, Pair<Int, Int>>() // id -> (dayIdx, slotIdx)
        result.days.forEachIndexed { dayIdx, day ->
            day.morningExams.forEach { paperLocations[it.paper.id] = dayIdx to (dayIdx * 2) }
            day.afternoonExams.forEach { paperLocations[it.paper.id] = dayIdx to (dayIdx * 2 + 1) }
        }

        val subjects = listOf("AL_PHYSICS", "AL_CHEMISTRY", "AL_BIOLOGY", "AL_ADV_MATH", "AL_HISTORY", "AL_GEOGRAPHY")
        for (subj in subjects) {
            val p1 = paperLocations["${subj}_1"]
            val p2 = paperLocations["${subj}_2"]
            if (p1 != null && p2 != null) {
                assertTrue("$subj Paper 1 must precede Paper 2", p1.second < p2.second)
                assertTrue("$subj Paper 1 & 2 must not be on same day", p1.first < p2.first)
            }
            val p3 = paperLocations["${subj}_3"]
            if (p2 != null && p3 != null) {
                assertTrue("$subj Paper 2 must precede Paper 3", p2.second < p3.second)
                assertTrue("$subj Paper 2 & 3 must not be on same day", p2.first < p3.first)
            }
        }
    }

    @Test
    fun combinationConflicts_andInvigilatorNonTeachingRule_strictlyEnforced() {
        val base = DefaultSchoolData.defaultInput()
        // Enable HGE so History and Economics MUST NOT share a slot
        val combosWithHge = base.combinations.map {
            if (it.code == "HGE") it.copy(enabled = true) else it
        }
        val result = engine.generate(base.copy(combinations = combosWithHge))

        val invigilatorMap = base.invigilators.associateBy { it.name }

        for (day in result.days) {
            for (slotExams in listOf(day.morningExams, day.afternoonExams)) {
                val aLevelSubjects = slotExams
                    .filter { it.paper.level == EducationLevel.A_LEVEL }
                    .map { it.paper.baseSubjectKey }

                // Check no two subjects in this slot share any enabled combination
                for (combo in combosWithHge.filter { it.enabled }) {
                    val overlap = aLevelSubjects.filter { it in combo.subjectKeys && it != "AL_GS" }
                    assertTrue(
                        "Combination ${combo.code} conflict on Day ${day.dayIndex}: $overlap",
                        overlap.size <= 1
                    )
                }

                // Check invigilators never teach the subject they invigilate & are not double-booked
                val seenInvigilators = mutableSetOf<String>()
                for (exam in slotExams) {
                    for (alloc in exam.roomAllocations) {
                        val inv = invigilatorMap[alloc.invigilatorName]
                        if (inv != null) {
                            assertFalse(
                                "Invigilator ${inv.name} teaches ${exam.paper.baseSubjectKey}!",
                                exam.paper.baseSubjectKey in inv.taughtSubjectKeys
                            )
                            assertTrue(
                                "Invigilator ${inv.name} double-booked in same slot!",
                                seenInvigilators.add(inv.name)
                            )
                        }
                    }
                }
            }
        }
    }

    @Test
    fun publicHolidays_areSkippedAutomatically() {
        // Oct 12 - Oct 16, 2026 includes Oct 14 (Nyerere Day)
        val input = DefaultSchoolData.defaultInput().copy(
            startDate = ExamDate(2026, 10, 12),
            endDate = ExamDate(2026, 10, 16),
            skipHolidays = true
        )
        val result = engine.generate(input)

        assertEquals(4, result.workingDaysCount)
        assertTrue(result.skippedDays.any { it.isHoliday && it.date == ExamDate(2026, 10, 14) })
        assertFalse(result.days.any { it.date == ExamDate(2026, 10, 14) })
    }

    @Test
    fun practicalShifts_andAdvanceInstructions_calculatedCorrectly() {
        val input = DefaultSchoolData.defaultInput()
        val result = engine.generate(input)

        val aLevelBioPrac = result.days
            .flatMap { it.morningExams + it.afternoonExams }
            .firstOrNull { it.paper.id == "AL_BIOLOGY_3" }

        assertNotNull(aLevelBioPrac)
        // PCB has 42 candidates and Biology Lab capacity is 24 -> 2 shifts (A: 24, B: 18)
        assertEquals(2, aLevelBioPrac!!.practicalShifts.size)
        assertEquals(24, aLevelBioPrac.practicalShifts[0].candidateCount)
        assertEquals(18, aLevelBioPrac.practicalShifts[1].candidateCount)
        assertNotNull(aLevelBioPrac.advanceInstructionsDate)
    }
}
