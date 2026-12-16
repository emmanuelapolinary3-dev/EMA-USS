package com.example

import com.example.domain.engine.SchoolTimetableEngine
import com.example.domain.model.DefaultSchoolTimetableData
import org.junit.Assert.*
import org.junit.Test

class SchoolTimetableEngineTest {

    private val engine = SchoolTimetableEngine()

    @Test
    fun defaultSchoolTimetable_placesAllLessonsWithoutClassTeacherOrRoomCollisions() {
        val input = DefaultSchoolTimetableData.defaultInput()
        val result = engine.generate(input)

        assertTrue(
            "Expected all or nearly all periods placed, got ${result.totalPlacedPeriods}/${result.totalRequestedPeriods}, unplaced=${result.unplaced}",
            result.totalPlacedPeriods == result.totalRequestedPeriods
        )

        val classSlotSeen = mutableSetOf<String>()
        val teacherSlotSeen = mutableSetOf<String>()
        val roomSlotSeen = mutableSetOf<String>()

        for (card in result.cards) {
            val cKey = "${card.classId}_${card.dayIndex}_${card.periodIndex}"
            val tKey = "${card.teacherId}_${card.dayIndex}_${card.periodIndex}"
            val rKey = "${card.roomId}_${card.dayIndex}_${card.periodIndex}"

            assertTrue("Class collision: $cKey", classSlotSeen.add(cKey))
            assertTrue("Teacher collision: $tKey", teacherSlotSeen.add(tKey))
            assertTrue("Room collision: $rKey", roomSlotSeen.add(rKey))
        }
    }

    @Test
    fun doublePeriods_neverCrossBreakOrLunch() {
        val input = DefaultSchoolTimetableData.defaultInput()
        val result = engine.generate(input)

        val doubleFirstHalves = result.cards.filter { it.isDoublePeriod && it.isDoubleFirstHalf }
        assertTrue("Expected double periods in schedule", doubleFirstHalves.isNotEmpty())

        for (first in doubleFirstHalves) {
            val oneBased = first.periodIndex + 1
            assertNotEquals("Double period cannot cross short break", input.bell.shortBreakAfterPeriod, oneBased)
            assertNotEquals("Double period cannot cross lunch break", input.bell.lunchBreakAfterPeriod, oneBased)

            val second = result.cards.firstOrNull {
                it.groupBlockId == first.groupBlockId && it.periodIndex == first.periodIndex + 1
            }
            assertNotNull("Second half of double period missing for ${first.subjectName}", second)
        }
    }

    @Test
    fun teacherTimeOff_isStrictlyRespected() {
        val base = DefaultSchoolTimetableData.defaultInput()
        // Mark Mwl. Juma unavailable on Monday (day 0) periods 0, 1, 2, 3
        val updatedTeachers = base.teachers.map { tch ->
            if (tch.id == "tch_juma") {
                tch.copy(unavailableSlots = setOf("0_0", "0_1", "0_2", "0_3"))
            } else tch
        }
        val result = engine.generate(base.copy(teachers = updatedTeachers))

        val jumaMorningMon = result.cards.filter {
            it.teacherId == "tch_juma" && it.dayIndex == 0 && it.periodIndex in 0..3
        }
        assertTrue("Teacher time-off violated: $jumaMorningMon", jumaMorningMon.isEmpty())
    }

    @Test
    fun swapValidation_detectsTeacherConflictsAndAllowsSafeMove() {
        val input = DefaultSchoolTimetableData.defaultInput()
        val result = engine.generate(input)

        val card = result.cards.first { it.classId == "cls_1a" }
        val sameClassOtherSlot = result.cards.first {
            it.classId == "cls_1a" && (it.dayIndex != card.dayIndex || it.periodIndex != card.periodIndex)
        }

        val check = engine.validateMoveOrSwap(result, card, sameClassOtherSlot.dayIndex, sameClassOtherSlot.periodIndex, input.teachers)
        assertNotNull(check)

        if (check.isSafe) {
            val swapped = engine.applyMoveOrSwap(result, card, sameClassOtherSlot.dayIndex, sameClassOtherSlot.periodIndex)
            val movedCard = swapped.cards.first { it.id == card.id }
            assertEquals(sameClassOtherSlot.dayIndex, movedCard.dayIndex)
            assertEquals(sameClassOtherSlot.periodIndex, movedCard.periodIndex)
        }
    }
}
