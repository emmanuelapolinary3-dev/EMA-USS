package com.example.domain.engine

import com.example.domain.model.*
import java.util.UUID

data class SwapValidationResult(
    val isSafe: Boolean,
    val conflictMessageSw: String? = null
)

class SchoolTimetableEngine {

    private data class LessonBlock(
        val lesson: SchoolLessonSpec,
        val subject: SchoolSubjectDef,
        val teacher: SchoolTeacherDef,
        val clazz: SchoolClassDef,
        val targetRoom: ExamRoom,
        val length: Int // 1 or 2
    )

    fun generate(input: SchoolTimetableInput): GeneratedSchoolTimetable {
        val bell = input.bell
        val daysCount = bell.daysCount.coerceIn(5, 6)
        val periodsPerDay = bell.periodsPerDay.coerceIn(6, 10)

        val classMap = input.classes.associateBy { it.id }
        val subjectMap = input.subjects.associateBy { it.id }
        val teacherMap = input.teachers.associateBy { it.id }
        val roomMap = input.rooms.associateBy { it.id }

        val blocks = mutableListOf<LessonBlock>()
        var totalRequestedPeriods = 0

        for (lesson in input.lessons) {
            if (lesson.periodsPerWeek <= 0) continue
            val clazz = classMap[lesson.classId] ?: continue
            val subject = subjectMap[lesson.subjectId] ?: continue
            val teacher = teacherMap[lesson.teacherId] ?: continue

            val resolvedRoom = resolveRoomForLesson(lesson, subject, clazz, input.rooms, roomMap)
            totalRequestedPeriods += lesson.periodsPerWeek

            val maxDoubles = (lesson.periodsPerWeek / 2).coerceAtMost(lesson.doublePeriodsCount.coerceAtLeast(0))
            val singles = lesson.periodsPerWeek - (maxDoubles * 2)

            repeat(maxDoubles) {
                blocks.add(LessonBlock(lesson, subject, teacher, clazz, resolvedRoom, length = 2))
            }
            repeat(singles) {
                blocks.add(LessonBlock(lesson, subject, teacher, clazz, resolvedRoom, length = 1))
            }
        }

        // Order hardest blocks first (aSc TimeTables heuristic: Double periods, Labs, Heavy/High-count subjects)
        val teacherLoad = blocks.groupingBy { it.teacher.id }.fold(0) { acc, b -> acc + b.length }
        val orderedBlocks = blocks.sortedWith(
            compareByDescending<LessonBlock> { it.length }
                .thenByDescending { it.subject.requiresLabType != null }
                .thenByDescending { teacherLoad[it.teacher.id] ?: 0 }
                .thenByDescending { it.lesson.periodsPerWeek }
                .thenBy { it.clazz.name }
        )

        // Occupancy tables
        val classBusy = mutableMapOf<String, MutableSet<String>>() // classId -> "d_p"
        val teacherBusy = mutableMapOf<String, MutableSet<String>>() // teacherId -> "d_p"
        val roomBusy = mutableMapOf<String, MutableSet<String>>() // roomId -> "d_p"
        val teacherDailyCount = mutableMapOf<String, IntArray>() // teacherId -> counts per day
        val classSubjectDays = mutableMapOf<String, MutableSet<Int>>() // "classId|subjectId" -> set of days

        val placedCards = mutableListOf<PlacedLessonCard>()
        val unplacedList = mutableListOf<UnplacedLessonSummary>()

        // Day rotation counter to spread lessons evenly across Mon-Fri
        var dayRotateCursor = 0

        for (block in orderedBlocks) {
            val candidateSlots = buildCandidateSlots(
                block = block,
                daysCount = daysCount,
                periodsPerDay = periodsPerDay,
                bell = bell,
                constraints = input.constraints,
                dayOffset = dayRotateCursor,
                classBusy = classBusy,
                teacherBusy = teacherBusy,
                roomBusy = roomBusy,
                teacherDailyCount = teacherDailyCount,
                classSubjectDays = classSubjectDays
            )

            // Pick best slot (strictly valid first; if distribute/same-day blocked it, relax soft constraint only)
            val chosen = candidateSlots.firstOrNull()

            if (chosen != null) {
                val (dayIdx, startPeriod) = chosen
                val groupId = UUID.randomUUID().toString()
                for (offset in 0 until block.length) {
                    val p = startPeriod + offset
                    val slotKey = "${dayIdx}_$p"
                    classBusy.getOrPut(block.clazz.id) { mutableSetOf() }.add(slotKey)
                    teacherBusy.getOrPut(block.teacher.id) { mutableSetOf() }.add(slotKey)
                    roomBusy.getOrPut(block.targetRoom.id) { mutableSetOf() }.add(slotKey)

                    placedCards.add(
                        PlacedLessonCard(
                            id = "${block.lesson.id}_${dayIdx}_$p",
                            lessonId = block.lesson.id,
                            classId = block.clazz.id,
                            className = block.clazz.name,
                            subjectId = block.subject.id,
                            subjectShort = block.subject.shortCode,
                            subjectName = block.subject.name,
                            colorArgb = block.subject.colorArgb,
                            teacherId = block.teacher.id,
                            teacherName = block.teacher.name,
                            teacherInitials = block.teacher.initials,
                            roomId = block.targetRoom.id,
                            roomName = block.targetRoom.name,
                            dayIndex = dayIdx,
                            periodIndex = p,
                            isDoublePeriod = block.length == 2,
                            isDoubleFirstHalf = block.length == 2 && offset == 0,
                            groupBlockId = groupId
                        )
                    )
                }

                val counts = teacherDailyCount.getOrPut(block.teacher.id) { IntArray(daysCount) }
                counts[dayIdx] += block.length
                classSubjectDays.getOrPut("${block.clazz.id}|${block.subject.id}") { mutableSetOf() }.add(dayIdx)
                dayRotateCursor = (dayRotateCursor + 1) % daysCount
            } else {
                unplacedList.add(
                    UnplacedLessonSummary(
                        className = block.clazz.name,
                        subjectName = block.subject.name,
                        teacherName = block.teacher.name,
                        remainingPeriods = block.length,
                        reasonSw = if (block.length == 2) {
                            "Hakuna vipindi 2 mfululizo visivyo na mgongano wa mwalimu/maabara."
                        } else {
                            "Mwalimu, darasa au chumba kimejaa kwenye vipindi vyote."
                        }
                    )
                )
            }
        }

        val totalPlaced = placedCards.size

        return GeneratedSchoolTimetable(
            id = UUID.randomUUID().toString(),
            title = input.title,
            bell = bell,
            cards = placedCards.sortedWith(compareBy({ it.dayIndex }, { it.periodIndex }, { it.className })),
            totalRequestedPeriods = totalRequestedPeriods,
            totalPlacedPeriods = totalPlaced,
            unplaced = unplacedList,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Validates whether moving/swapping a card to (targetDay, targetPeriod) is conflict-free.
     */
    fun validateMoveOrSwap(
        timetable: GeneratedSchoolTimetable,
        card: PlacedLessonCard,
        targetDay: Int,
        targetPeriod: Int,
        teachers: List<SchoolTeacherDef>
    ): SwapValidationResult {
        if (card.dayIndex == targetDay && card.periodIndex == targetPeriod) {
            return SwapValidationResult(true)
        }
        val teacher = teachers.firstOrNull { it.id == card.teacherId }
        val targetSlotKey = "${targetDay}_$targetPeriod"
        if (teacher != null && targetSlotKey in teacher.unavailableSlots) {
            return SwapValidationResult(
                isSafe = false,
                conflictMessageSw = "${teacher.name} amewekwa Hayupo (Time-Off) katika kipindi hicho."
            )
        }

        val targetClassCard = timetable.cards.firstOrNull {
            it.classId == card.classId && it.dayIndex == targetDay && it.periodIndex == targetPeriod
        }

        // Check if moving card into (targetDay, targetPeriod) clashes with another class taught by same teacher or using same room
        val teacherConflictAtTarget = timetable.cards.firstOrNull {
            it.teacherId == card.teacherId &&
                it.dayIndex == targetDay &&
                it.periodIndex == targetPeriod &&
                it.id != targetClassCard?.id
        }
        if (teacherConflictAtTarget != null) {
            return SwapValidationResult(
                isSafe = false,
                conflictMessageSw = "Mgongano: ${card.teacherName} anafundisha ${teacherConflictAtTarget.className} muda huo."
            )
        }

        val roomConflictAtTarget = timetable.cards.firstOrNull {
            it.roomId == card.roomId &&
                it.dayIndex == targetDay &&
                it.periodIndex == targetPeriod &&
                it.id != targetClassCard?.id
        }
        if (roomConflictAtTarget != null) {
            return SwapValidationResult(
                isSafe = false,
                conflictMessageSw = "Mgongano: ${card.roomName} inatumiwa na ${roomConflictAtTarget.className} muda huo."
            )
        }

        // If swapping with targetClassCard, also check targetClassCard moved to card's original slot
        if (targetClassCard != null) {
            val origSlotKey = "${card.dayIndex}_${card.periodIndex}"
            val swapTeacher = teachers.firstOrNull { it.id == targetClassCard.teacherId }
            if (swapTeacher != null && origSlotKey in swapTeacher.unavailableSlots) {
                return SwapValidationResult(
                    isSafe = false,
                    conflictMessageSw = "Kubadilisha kutagongana na Time-Off ya ${swapTeacher.name}."
                )
            }
            val swapTeacherClash = timetable.cards.firstOrNull {
                it.teacherId == targetClassCard.teacherId &&
                    it.dayIndex == card.dayIndex &&
                    it.periodIndex == card.periodIndex &&
                    it.id != card.id
            }
            if (swapTeacherClash != null) {
                return SwapValidationResult(
                    isSafe = false,
                    conflictMessageSw = "Mgongano wa kubadilisha: ${targetClassCard.teacherName} yuko ${swapTeacherClash.className}."
                )
            }
        }

        return SwapValidationResult(isSafe = true)
    }

    fun applyMoveOrSwap(
        timetable: GeneratedSchoolTimetable,
        card: PlacedLessonCard,
        targetDay: Int,
        targetPeriod: Int
    ): GeneratedSchoolTimetable {
        val targetClassCard = timetable.cards.firstOrNull {
            it.classId == card.classId && it.dayIndex == targetDay && it.periodIndex == targetPeriod
        }
        val updatedCards = timetable.cards.map { c ->
            when (c.id) {
                card.id -> c.copy(dayIndex = targetDay, periodIndex = targetPeriod, isDoublePeriod = false, isDoubleFirstHalf = false)
                targetClassCard?.id -> c.copy(dayIndex = card.dayIndex, periodIndex = card.periodIndex, isDoublePeriod = false, isDoubleFirstHalf = false)
                else -> c
            }
        }.sortedWith(compareBy({ it.dayIndex }, { it.periodIndex }, { it.className }))

        return timetable.copy(cards = updatedCards)
    }

    private fun resolveRoomForLesson(
        lesson: SchoolLessonSpec,
        subject: SchoolSubjectDef,
        clazz: SchoolClassDef,
        allRooms: List<ExamRoom>,
        roomMap: Map<String, ExamRoom>
    ): ExamRoom {
        lesson.roomIdOverride?.let { roomMap[it] }?.let { return it }
        // If double period & subject has a lab, prefer matching lab; otherwise home classroom
        if (lesson.doublePeriodsCount > 0 && subject.requiresLabType != null) {
            allRooms.firstOrNull { it.isLab && it.labType == subject.requiresLabType }?.let { return it }
        }
        roomMap[clazz.homeRoomId]?.let { return it }
        return allRooms.firstOrNull { !it.isLab } ?: ExamRoom("room_default", clazz.name, 45)
    }

    private fun buildCandidateSlots(
        block: LessonBlock,
        daysCount: Int,
        periodsPerDay: Int,
        bell: SchoolBellConfig,
        constraints: SchoolConstraintsConfig,
        dayOffset: Int,
        classBusy: Map<String, Set<String>>,
        teacherBusy: Map<String, Set<String>>,
        roomBusy: Map<String, Set<String>>,
        teacherDailyCount: Map<String, IntArray>,
        classSubjectDays: Map<String, Set<Int>>
    ): List<Pair<Int, Int>> {
        val scored = mutableListOf<Pair<Pair<Int, Int>, Int>>()
        val classKey = "${block.clazz.id}|${block.subject.id}"
        val usedDaysForSubject = classSubjectDays[classKey] ?: emptySet()

        for (dShift in 0 until daysCount) {
            val dayIdx = (dShift + dayOffset) % daysCount
            val teacherDayCount = teacherDailyCount[block.teacher.id]?.get(dayIdx) ?: 0
            if (constraints.respectTeacherMaxPerDay &&
                teacherDayCount + block.length > block.teacher.maxPeriodsPerDay
            ) {
                continue
            }

            val alreadyOnThisDay = dayIdx in usedDaysForSubject

            for (startP in 0..(periodsPerDay - block.length)) {
                // Double periods MUST NOT cross Short Break or Lunch Break
                if (block.length == 2) {
                    val firstOneBased = startP + 1
                    if (firstOneBased == bell.shortBreakAfterPeriod || firstOneBased == bell.lunchBreakAfterPeriod) {
                        continue
                    }
                }

                // Hard constraints across all periods in block
                var hardOk = true
                for (offset in 0 until block.length) {
                    val p = startP + offset
                    val slotKey = "${dayIdx}_$p"
                    if (slotKey in (classBusy[block.clazz.id] ?: emptySet()) ||
                        slotKey in (teacherBusy[block.teacher.id] ?: emptySet()) ||
                        slotKey in (roomBusy[block.targetRoom.id] ?: emptySet())
                    ) {
                        hardOk = false
                        break
                    }
                    if (constraints.respectTeacherTimeOff && slotKey in block.teacher.unavailableSlots) {
                        hardOk = false
                        break
                    }
                }
                if (!hardOk) continue

                // Score soft constraints (lower score = better placement)
                var penalty = 0
                if (constraints.avoidSameSubjectTwicePerDay && alreadyOnThisDay) {
                    penalty += 500
                }
                if (constraints.heavySubjectsInMorning && block.subject.isHeavyMorningPreferred && startP >= 4) {
                    penalty += 40 + (startP * 5)
                }
                if (!block.subject.isHeavyMorningPreferred && startP < 2) {
                    penalty += 15
                }
                if (constraints.distributeEvenlyAcrossWeek) {
                    penalty += teacherDayCount * 8
                    if (alreadyOnThisDay) penalty += 100
                }
                // Slight preference for compact morning filling
                penalty += startP * 2

                scored.add((dayIdx to startP) to penalty)
            }
        }

        return scored.sortedBy { it.second }.map { it.first }
    }
}
