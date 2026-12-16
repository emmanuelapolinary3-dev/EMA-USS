package com.example.domain.engine

import com.example.domain.model.*
import java.util.UUID
import kotlin.math.ceil

class NectaSchedulerEngine {

    fun generate(input: SchedulerInput): GeneratedTimetable {
        val warnings = mutableListOf<SchedulerWarning>()

        if (input.endDate < input.startDate) {
            return GeneratedTimetable(
                id = UUID.randomUUID().toString(),
                title = input.title.ifBlank { "Ratiba ya NECTA" },
                examScope = input.examScope,
                oLevelType = input.oLevelType,
                startDate = input.startDate,
                endDate = input.endDate,
                compressedMode = input.compressedMode,
                workingDaysCount = 0,
                totalSlotsCount = 0,
                totalScheduledPapers = 0,
                days = emptyList(),
                skippedDays = emptyList(),
                warnings = listOf(
                    SchedulerWarning(
                        severity = WarningSeverity.CRITICAL,
                        title = "Tarehe Hazipo Sahihi",
                        message = "Tarehe ya mwisho (${input.endDate.formatShortWithYear()}) haiwezi kuwa kabla ya tarehe ya mwanzo (${input.startDate.formatShortWithYear()})."
                    )
                ),
                unscheduledPapers = emptyList(),
                createdAtMillis = System.currentTimeMillis()
            )
        }

        // 1. Build Working Calendar (Mon - Fri, skipping weekends & Tanzania holidays)
        val workingDays = mutableListOf<ExamDate>()
        val skippedDays = mutableListOf<SkippedDay>()

        var cursor = input.startDate
        var safetyCounter = 0
        while (cursor <= input.endDate && safetyCounter < 365) {
            val holiday = if (input.skipHolidays) {
                TanzaniaHolidays.findHoliday(cursor, input.customHolidays)
            } else {
                null
            }
            when {
                cursor.isWeekend() -> {
                    skippedDays.add(
                        SkippedDay(
                            date = cursor,
                            reasonSw = "${cursor.dayNameSwahili()} (Wikendi)",
                            reasonEn = "${cursor.dayNameEnglish()} (Weekend)",
                            isHoliday = false
                        )
                    )
                }
                holiday != null -> {
                    skippedDays.add(
                        SkippedDay(
                            date = cursor,
                            reasonSw = "Sikukuu: ${holiday.nameSw}",
                            reasonEn = "Holiday: ${holiday.nameEn}",
                            isHoliday = true
                        )
                    )
                }
                else -> workingDays.add(cursor)
            }
            cursor = cursor.plusDays(1)
            safetyCounter++
        }

        if (workingDays.isEmpty()) {
            return GeneratedTimetable(
                id = UUID.randomUUID().toString(),
                title = input.title.ifBlank { "Ratiba ya NECTA" },
                examScope = input.examScope,
                oLevelType = input.oLevelType,
                startDate = input.startDate,
                endDate = input.endDate,
                compressedMode = input.compressedMode,
                workingDaysCount = 0,
                totalSlotsCount = 0,
                totalScheduledPapers = 0,
                days = emptyList(),
                skippedDays = skippedDays,
                warnings = listOf(
                    SchedulerWarning(
                        severity = WarningSeverity.CRITICAL,
                        title = "Hakuna Siku za Kazi",
                        message = "Kipindi ulichochagua hakina siku za kazi (Jumatatu–Ijumaa) zisizo na sikukuu."
                    )
                ),
                unscheduledPapers = emptyList(),
                createdAtMillis = System.currentTimeMillis()
            )
        }

        val totalSlots = workingDays.size * 2

        // 2. Build Paper Catalogs & Conflict Metadata
        val aLevelResult = if (input.examScope == ExamScope.A_LEVEL_ONLY || input.examScope == ExamScope.BOTH) {
            buildALevelPapers(input)
        } else {
            emptyList()
        }

        val oLevelResult = if (input.examScope == ExamScope.O_LEVEL_ONLY || input.examScope == ExamScope.BOTH) {
            buildOLevelPapers(input)
        } else {
            emptyList()
        }

        val activeCombinations = input.combinations.filter { it.enabled && it.candidateCount > 0 }
        val activeElectivesMap = input.oLevelElectives.filter { it.enabled }.associateBy { it.subjectKey }

        // Slot storage: slotIndex -> MutableList<PlacedPaper>
        val aLevelSlots = Array(totalSlots) { mutableListOf<PlacedPaper>() }
        val oLevelSlots = Array(totalSlots) { mutableListOf<PlacedPaper>() }
        val usedLabTypesPerSlot = Array(totalSlots) { mutableMapOf<String, Int>() }
        val labCountByType = input.rooms.filter { it.isLab && !it.labType.isNullOrBlank() }
            .groupingBy { it.labType!! }.eachCount()

        val unscheduled = mutableListOf<ExamPaperSpec>()

        // 3. Schedule A-Level Papers
        if (aLevelResult.isNotEmpty()) {
            val placedByPaperId = mutableMapOf<String, Int>()
            val aLevelOrdered = aLevelResult.sortedWith(
                compareBy<ExamPaperSpec> { it.priorityOrder }.thenBy { it.paperNumber }.thenBy { it.subjectName }
            )

            for (paper in aLevelOrdered) {
                val prevPaperSlot = findPreviousPaperSlot(paper, placedByPaperId)
                val minAllowedSlot = computeMinAllowedSlot(
                    paper = paper,
                    prevPaperSlot = prevPaperSlot,
                    compressedMode = input.compressedMode,
                    totalSlots = totalSlots
                )

                var chosenSlot: Int? = null
                for (slotIdx in minAllowedSlot until totalSlots) {
                    if (canPlaceALevelPaper(
                            paper = paper,
                            slotIdx = slotIdx,
                            aLevelSlots = aLevelSlots,
                            activeCombinations = activeCombinations,
                            usedLabTypes = usedLabTypesPerSlot[slotIdx],
                            labCountByType = labCountByType,
                            compressedMode = input.compressedMode,
                            placedByPaperId = placedByPaperId
                        )
                    ) {
                        chosenSlot = slotIdx
                        break
                    }
                }

                if (chosenSlot != null) {
                    val notes = buildRuleNotes(
                        paper = paper,
                        slotIdx = chosenSlot,
                        existingInSlot = aLevelSlots[chosenSlot],
                        prevPaperSlot = prevPaperSlot,
                        compressedMode = input.compressedMode,
                        activeCombinations = activeCombinations
                    )
                    aLevelSlots[chosenSlot].add(PlacedPaper(paper, notes))
                    placedByPaperId[paper.id] = chosenSlot
                    if (paper.isPractical && paper.requiredLabType != null) {
                        usedLabTypesPerSlot[chosenSlot][paper.requiredLabType] =
                            (usedLabTypesPerSlot[chosenSlot][paper.requiredLabType] ?: 0) + 1
                    }
                } else {
                    unscheduled.add(paper)
                }
            }
        }

        // 4. Schedule O-Level Papers
        if (oLevelResult.isNotEmpty()) {
            val placedByPaperId = mutableMapOf<String, Int>()
            val oLevelOrdered = oLevelResult.sortedWith(
                compareBy<ExamPaperSpec> { it.priorityOrder }.thenBy { it.paperNumber }.thenBy { it.subjectName }
            )

            for (paper in oLevelOrdered) {
                val prevPaperSlot = findPreviousPaperSlot(paper, placedByPaperId)
                val minAllowedSlot = computeMinAllowedSlot(
                    paper = paper,
                    prevPaperSlot = prevPaperSlot,
                    compressedMode = input.compressedMode,
                    totalSlots = totalSlots
                )

                var chosenSlot: Int? = null
                for (slotIdx in minAllowedSlot until totalSlots) {
                    if (canPlaceOLevelPaper(
                            paper = paper,
                            slotIdx = slotIdx,
                            oLevelSlots = oLevelSlots,
                            electivesMap = activeElectivesMap,
                            usedLabTypes = usedLabTypesPerSlot[slotIdx],
                            labCountByType = labCountByType,
                            compressedMode = input.compressedMode,
                            placedByPaperId = placedByPaperId
                        )
                    ) {
                        chosenSlot = slotIdx
                        break
                    }
                }

                if (chosenSlot != null) {
                    val notes = buildOLevelRuleNotes(
                        paper = paper,
                        slotIdx = chosenSlot,
                        existingInSlot = oLevelSlots[chosenSlot],
                        prevPaperSlot = prevPaperSlot,
                        compressedMode = input.compressedMode
                    )
                    oLevelSlots[chosenSlot].add(PlacedPaper(paper, notes))
                    placedByPaperId[paper.id] = chosenSlot
                    if (paper.isPractical && paper.requiredLabType != null) {
                        usedLabTypesPerSlot[chosenSlot][paper.requiredLabType] =
                            (usedLabTypesPerSlot[chosenSlot][paper.requiredLabType] ?: 0) + 1
                    }
                } else {
                    unscheduled.add(paper)
                }
            }
        }

        // 5. Resource Allocation (Rooms, Lab Shifts A/B/C, Non-teaching Invigilators) & Advance Instructions
        val invigilatorDutyCounts = mutableMapOf<String, Int>()
        val scheduledSlotsMorning = Array(workingDays.size) { mutableListOf<ScheduledExamItem>() }
        val scheduledSlotsAfternoon = Array(workingDays.size) { mutableListOf<ScheduledExamItem>() }
        val advanceAlertsByDay = Array(workingDays.size) { mutableListOf<AdvanceInstructionAlert>() }

        var roomShortageCount = 0
        var invigilatorShortageCount = 0
        var compressedOverlapCount = 0

        for (slotIdx in 0 until totalSlots) {
            val dayIdx = slotIdx / 2
            val session = if (slotIdx % 2 == 0) SessionPeriod.MORNING else SessionPeriod.AFTERNOON
            val date = workingDays[dayIdx]

            val combinedPlaced = aLevelSlots[slotIdx] + oLevelSlots[slotIdx]
            if (combinedPlaced.isEmpty()) continue

            val usedRoomIds = mutableSetOf<String>()
            val usedInvigilatorIds = mutableSetOf<String>()

            // Allocate practicals first so they claim their designated labs
            val sortedForAllocation = combinedPlaced.sortedByDescending { it.paper.isPractical }

            for (placed in sortedForAllocation) {
                val paper = placed.paper
                val notes = placed.ruleNotes.toMutableList()
                if (notes.any { it.contains("Compressed", ignoreCase = true) }) {
                    compressedOverlapCount++
                }

                val shifts = mutableListOf<PracticalShift>()
                val allocations = mutableListOf<RoomAllocation>()
                var advDate: ExamDate? = null

                if (paper.isPractical) {
                    val lab = input.rooms.firstOrNull {
                        it.isLab && it.labType == paper.requiredLabType && it.id !in usedRoomIds
                    } ?: input.rooms.firstOrNull { it.isLab && it.id !in usedRoomIds }

                    val labName = lab?.name ?: "Maabara (${paper.requiredLabType ?: "Sayansi"})"
                    val benchCapacity = (lab?.capacity ?: 24).coerceAtLeast(1)
                    if (lab != null) {
                        usedRoomIds.add(lab.id)
                    } else {
                        roomShortageCount++
                        notes.add("Tahadhari: Maabara maalum haijapatikana kwenye orodha")
                    }

                    val totalShifts = ceil(paper.candidateCount.toDouble() / benchCapacity).toInt().coerceAtLeast(1)
                    var remaining = paper.candidateCount
                    for (shiftIdx in 0 until totalShifts) {
                        val letter = ('A' + shiftIdx).toString()
                        val count = minOf(benchCapacity, remaining)
                        remaining -= count
                        val shiftStart = computePracticalShiftStart(session, shiftIdx)
                        val shiftEnd = addMinutesToTime(shiftStart, paper.durationMinutes)
                        shifts.add(
                            PracticalShift(
                                shiftCode = letter,
                                labelSw = "Mkondo $letter (${paper.paperNumber}$letter)",
                                candidateCount = count,
                                timeRange = "$shiftStart – $shiftEnd",
                                labName = labName
                            )
                        )
                    }

                    val invigilator = pickInvigilator(
                        paper = paper,
                        invigilators = input.invigilators,
                        usedInvigilatorIds = usedInvigilatorIds,
                        dutyCounts = invigilatorDutyCounts
                    )
                    if (invigilator != null) {
                        usedInvigilatorIds.add(invigilator.id)
                        invigilatorDutyCounts[invigilator.id] = (invigilatorDutyCounts[invigilator.id] ?: 0) + 1
                    } else {
                        invigilatorShortageCount++
                    }

                    allocations.add(
                        RoomAllocation(
                            roomName = labName,
                            isLab = true,
                            allocatedCandidates = paper.candidateCount,
                            capacity = benchCapacity,
                            invigilatorName = invigilator?.name ?: "Msimamizi wa Ziada (Hayupo)",
                            invigilatorDepartment = invigilator?.department ?: "—"
                        )
                    )

                    // 24 hours Advance Instructions on previous working day (or date - 1 if Day 1)
                    val prepDayIdx = dayIdx - 1
                    val prepDate = if (prepDayIdx >= 0) workingDays[prepDayIdx] else date.minusDays(1)
                    advDate = prepDate
                    if (prepDayIdx >= 0) {
                        advanceAlertsByDay[prepDayIdx].add(
                            AdvanceInstructionAlert(
                                prepDate = prepDate,
                                practicalDate = date,
                                subjectName = paper.subjectName,
                                level = paper.level,
                                labRequired = labName,
                                shiftsSummary = "${shifts.size} Mikondo (${shifts.joinToString { "${it.shiftCode}: ${it.candidateCount}" }})"
                            )
                        )
                    }
                    notes.add("Advance Instructions: ${prepDate.formatShort()} (Saa 24 kabla)")
                } else {
                    // Theory room allocation: Idadi ya Watahiniwa ÷ Uwezo wa Chumba
                    val availableTheoryRooms = input.rooms
                        .filter { !it.isLab && it.id !in usedRoomIds }
                        .sortedByDescending { it.capacity }

                    var remainingCandidates = paper.candidateCount
                    for (room in availableTheoryRooms) {
                        if (remainingCandidates <= 0) break
                        val assignedCount = minOf(room.capacity, remainingCandidates)
                        usedRoomIds.add(room.id)
                        remainingCandidates -= assignedCount

                        val invigilator = pickInvigilator(
                            paper = paper,
                            invigilators = input.invigilators,
                            usedInvigilatorIds = usedInvigilatorIds,
                            dutyCounts = invigilatorDutyCounts
                        )
                        if (invigilator != null) {
                            usedInvigilatorIds.add(invigilator.id)
                            invigilatorDutyCounts[invigilator.id] = (invigilatorDutyCounts[invigilator.id] ?: 0) + 1
                        } else {
                            invigilatorShortageCount++
                        }

                        allocations.add(
                            RoomAllocation(
                                roomName = room.name,
                                isLab = false,
                                allocatedCandidates = assignedCount,
                                capacity = room.capacity,
                                invigilatorName = invigilator?.name ?: "Msimamizi wa Ziada (Hayupo)",
                                invigilatorDepartment = invigilator?.department ?: "—"
                            )
                        )
                    }

                    if (remainingCandidates > 0) {
                        roomShortageCount++
                        notes.add("Upungufu wa nafasi: Watahiniwa $remainingCandidates hawakupata chumba")
                    }
                }

                val endTime = addMinutesToTime(session.startTime, paper.durationMinutes)
                val scheduledItem = ScheduledExamItem(
                    id = "${paper.id}_$slotIdx",
                    paper = paper,
                    date = date,
                    session = session,
                    timeRange = "${session.startTime} – $endTime",
                    roomAllocations = allocations,
                    practicalShifts = shifts,
                    advanceInstructionsDate = advDate,
                    ruleNotes = notes
                )

                if (session == SessionPeriod.MORNING) {
                    scheduledSlotsMorning[dayIdx].add(scheduledItem)
                } else {
                    scheduledSlotsAfternoon[dayIdx].add(scheduledItem)
                }
            }
        }

        // 6. Compile Warnings & Summary
        if (unscheduled.isNotEmpty()) {
            warnings.add(
                SchedulerWarning(
                    severity = WarningSeverity.CRITICAL,
                    title = "Karatasi ${unscheduled.size} Hazikuingia Kwenye Muda",
                    message = if (input.compressedMode) {
                        "Hata baada ya kuwasha Compressed Mode, dirisha la siku ${workingDays.size} halitoshi. Ongeza tarehe ya mwisho."
                    } else {
                        "Karatasi ${unscheduled.size} zimekosa nafasi bila kugonganisha siku moja. Washa Compressed Mode au ongeza siku za mtihani."
                    }
                )
            )
        }

        if (compressedOverlapCount > 0) {
            warnings.add(
                SchedulerWarning(
                    severity = WarningSeverity.WARNING,
                    title = "Compressed Mode Imetumika",
                    message = "Karatasi $compressedOverlapCount zimeruhusiwa kufanyika siku moja (Asubuhi & Mchana) ili kutoshea dirisha fupi la tarehe."
                )
            )
        }

        if (roomShortageCount > 0) {
            warnings.add(
                SchedulerWarning(
                    severity = WarningSeverity.WARNING,
                    title = "Uwezo wa Vyumba Umefikiwa",
                    message = "Baadhi ya vipindi vimezidi uwezo wa vyumba vilivyopo. Ongeza vyumba kwenye kichupo cha Rasilimali."
                )
            )
        }

        if (invigilatorShortageCount > 0) {
            warnings.add(
                SchedulerWarning(
                    severity = WarningSeverity.WARNING,
                    title = "Upungufu wa Wasimamizi",
                    message = "Katika baadhi ya vyumba, wasimamizi wasiofundisha somo husika hawakutosha. Ongeza walimu kwenye Rasilimali."
                )
            )
        }

        if (warnings.isEmpty()) {
            warnings.add(
                SchedulerWarning(
                    severity = WarningSeverity.INFO,
                    title = "Ratiba Imekidhi Vigezo Vyote vya NECTA",
                    message = "Hakuna mgongano wa tahasusi, masomo ya lazima, vyumba wala wasimamizi katika siku ${workingDays.size} za kazi ($totalSlots slots)."
                )
            )
        }

        val timetableDays = workingDays.mapIndexed { index, date ->
            TimetableDay(
                dayIndex = index + 1,
                date = date,
                morningExams = scheduledSlotsMorning[index],
                afternoonExams = scheduledSlotsAfternoon[index],
                advanceInstructionsDue = advanceAlertsByDay[index]
            )
        }

        val totalScheduled = timetableDays.sumOf { it.morningExams.size + it.afternoonExams.size }

        return GeneratedTimetable(
            id = UUID.randomUUID().toString(),
            title = input.title.ifBlank { "Ratiba ya NECTA" },
            examScope = input.examScope,
            oLevelType = input.oLevelType,
            startDate = input.startDate,
            endDate = input.endDate,
            compressedMode = input.compressedMode,
            workingDaysCount = workingDays.size,
            totalSlotsCount = totalSlots,
            totalScheduledPapers = totalScheduled,
            days = timetableDays,
            skippedDays = skippedDays,
            warnings = warnings,
            unscheduledPapers = unscheduled,
            createdAtMillis = System.currentTimeMillis()
        )
    }

    private fun buildALevelPapers(input: SchedulerInput): List<ExamPaperSpec> {
        val activeCombos = input.combinations.filter { it.enabled && it.candidateCount > 0 }
        if (activeCombos.isEmpty()) return emptyList()

        val totalALevelCandidates = activeCombos.sumOf { it.candidateCount }
        val subjectCandidateCount = mutableMapOf<String, Int>()
        for (combo in activeCombos) {
            for (subj in combo.subjectKeys) {
                subjectCandidateCount[subj] = (subjectCandidateCount[subj] ?: 0) + combo.candidateCount
            }
        }

        val papers = mutableListOf<ExamPaperSpec>()

        // 1. General Studies (All A-Level)
        papers.add(
            ExamPaperSpec(
                id = "AL_GS_1",
                subjectCode = "111",
                subjectName = "General Studies",
                baseSubjectKey = "AL_GS",
                paperNumber = 1,
                isPractical = false,
                durationMinutes = 180,
                level = EducationLevel.A_LEVEL,
                category = SubjectCategory.A_GENERAL,
                candidateCount = totalALevelCandidates,
                priorityOrder = 1
            )
        )

        // 2. BAM (if any active combo includes it)
        val bamCount = subjectCandidateCount["AL_BAM"] ?: 0
        if (bamCount > 0) {
            papers.add(
                ExamPaperSpec(
                    id = "AL_BAM_1",
                    subjectCode = "141",
                    subjectName = "Basic Applied Mathematics (BAM)",
                    baseSubjectKey = "AL_BAM",
                    paperNumber = 1,
                    isPractical = false,
                    durationMinutes = 180,
                    level = EducationLevel.A_LEVEL,
                    category = SubjectCategory.A_GENERAL,
                    candidateCount = bamCount,
                    priorityOrder = 2
                )
            )
        }

        val subjectMeta = mapOf(
            "AL_PHYSICS" to Triple("131", "Physics", "PHYSICS"),
            "AL_CHEMISTRY" to Triple("132", "Chemistry", "CHEMISTRY"),
            "AL_BIOLOGY" to Triple("133", "Biology", "BIOLOGY"),
            "AL_ADV_MATH" to Triple("142", "Advanced Mathematics", null),
            "AL_GEOGRAPHY" to Triple("113", "Geography", null),
            "AL_HISTORY" to Triple("112", "History", null),
            "AL_ECONOMICS" to Triple("151", "Economics", null),
            "AL_KISWAHILI" to Triple("121", "Kiswahili", null),
            "AL_ENGLISH" to Triple("122", "English Language", null),
            "AL_COMMERCE" to Triple("152", "Commerce", null),
            "AL_ACCOUNTANCY" to Triple("153", "Accountancy", null)
        )

        val orderedKeys = listOf(
            "AL_PHYSICS", "AL_HISTORY", "AL_ECONOMICS", "AL_GEOGRAPHY",
            "AL_CHEMISTRY", "AL_ADV_MATH", "AL_BIOLOGY",
            "AL_ENGLISH", "AL_KISWAHILI", "AL_COMMERCE", "AL_ACCOUNTANCY"
        )

        orderedKeys.forEachIndexed { idx, key ->
            val count = subjectCandidateCount[key] ?: 0
            if (count > 0) {
                val (code, name, labType) = subjectMeta[key] ?: return@forEachIndexed
                papers.add(
                    ExamPaperSpec(
                        id = "${key}_1",
                        subjectCode = "$code/1",
                        subjectName = "$name 1",
                        baseSubjectKey = key,
                        paperNumber = 1,
                        isPractical = false,
                        durationMinutes = 180,
                        level = EducationLevel.A_LEVEL,
                        category = SubjectCategory.A_COMBINATION,
                        candidateCount = count,
                        priorityOrder = 10 + idx
                    )
                )
                papers.add(
                    ExamPaperSpec(
                        id = "${key}_2",
                        subjectCode = "$code/2",
                        subjectName = "$name 2",
                        baseSubjectKey = key,
                        paperNumber = 2,
                        isPractical = false,
                        durationMinutes = 180,
                        level = EducationLevel.A_LEVEL,
                        category = SubjectCategory.A_COMBINATION,
                        candidateCount = count,
                        priorityOrder = 40 + idx
                    )
                )
                if (labType != null) {
                    papers.add(
                        ExamPaperSpec(
                            id = "${key}_3",
                            subjectCode = "$code/3A",
                            subjectName = "$name 3A (Practical)",
                            baseSubjectKey = key,
                            paperNumber = 3,
                            isPractical = true,
                            durationMinutes = 195,
                            level = EducationLevel.A_LEVEL,
                            category = SubjectCategory.A_COMBINATION,
                            candidateCount = count,
                            priorityOrder = 70 + idx,
                            requiredLabType = labType
                        )
                    )
                }
            }
        }

        return papers
    }

    private fun buildOLevelPapers(input: SchedulerInput): List<ExamPaperSpec> {
        val candidates = input.oLevelCoreCandidates.coerceAtLeast(1)
        val theoryDuration = input.oLevelType.theoryMinutes
        val papers = mutableListOf<ExamPaperSpec>()

        val coreSubjects = listOf(
            Triple("OL_CIVICS", "011", "Civics"),
            Triple("OL_KISWAHILI", "021", "Kiswahili"),
            Triple("OL_ENGLISH", "022", "English Language"),
            Triple("OL_GEOGRAPHY", "013", "Geography"),
            Triple("OL_HISTORY", "012", "History"),
            Triple("OL_MATH", "041", "Basic Mathematics"),
            Triple("OL_BIOLOGY", "033", "Biology")
        )

        coreSubjects.forEachIndexed { idx, (key, code, name) ->
            papers.add(
                ExamPaperSpec(
                    id = "${key}_1",
                    subjectCode = code,
                    subjectName = name,
                    baseSubjectKey = key,
                    paperNumber = 1,
                    isPractical = false,
                    durationMinutes = theoryDuration,
                    level = EducationLevel.O_LEVEL,
                    category = SubjectCategory.O_CORE,
                    candidateCount = candidates,
                    priorityOrder = 1 + idx
                )
            )
        }

        if (input.oLevelType == OLevelExamType.CSEE && input.includeOLevelSciencePracticals) {
            papers.add(
                ExamPaperSpec(
                    id = "OL_BIOLOGY_2",
                    subjectCode = "033/2A",
                    subjectName = "Biology 2A (Practical)",
                    baseSubjectKey = "OL_BIOLOGY",
                    paperNumber = 2,
                    isPractical = true,
                    durationMinutes = 150,
                    level = EducationLevel.O_LEVEL,
                    category = SubjectCategory.O_CORE,
                    candidateCount = candidates,
                    priorityOrder = 85,
                    requiredLabType = "BIOLOGY"
                )
            )
        }

        input.oLevelElectives.filter { it.enabled && it.candidateCount > 0 }.forEachIndexed { idx, elec ->
            papers.add(
                ExamPaperSpec(
                    id = "${elec.subjectKey}_1",
                    subjectCode = elec.subjectCode,
                    subjectName = elec.subjectName,
                    baseSubjectKey = elec.subjectKey,
                    paperNumber = 1,
                    isPractical = false,
                    durationMinutes = theoryDuration,
                    level = EducationLevel.O_LEVEL,
                    category = SubjectCategory.O_ELECTIVE,
                    candidateCount = elec.candidateCount,
                    priorityOrder = 20 + idx
                )
            )
            if (input.oLevelType == OLevelExamType.CSEE &&
                input.includeOLevelSciencePracticals &&
                elec.hasPracticalInCsee &&
                elec.practicalLabType != null
            ) {
                papers.add(
                    ExamPaperSpec(
                        id = "${elec.subjectKey}_2",
                        subjectCode = "${elec.subjectCode}/2A",
                        subjectName = "${elec.subjectName} 2A (Practical)",
                        baseSubjectKey = elec.subjectKey,
                        paperNumber = 2,
                        isPractical = true,
                        durationMinutes = 150,
                        level = EducationLevel.O_LEVEL,
                        category = SubjectCategory.O_ELECTIVE,
                        candidateCount = elec.candidateCount,
                        priorityOrder = 80 + idx,
                        requiredLabType = elec.practicalLabType
                    )
                )
            }
        }

        return papers
    }

    private fun findPreviousPaperSlot(
        paper: ExamPaperSpec,
        placedByPaperId: Map<String, Int>
    ): Int? {
        if (paper.paperNumber <= 1) return null
        val prevId = "${paper.baseSubjectKey}_${paper.paperNumber - 1}"
        return placedByPaperId[prevId]
    }

    private fun computeMinAllowedSlot(
        paper: ExamPaperSpec,
        prevPaperSlot: Int?,
        compressedMode: Boolean,
        totalSlots: Int
    ): Int {
        var minSlot = 0
        if (prevPaperSlot != null) {
            minSlot = if (compressedMode) {
                prevPaperSlot + 1
            } else {
                val prevDay = prevPaperSlot / 2
                (prevDay + 1) * 2
            }
        }
        // Practicals need 24h Advance Instructions prior, so prefer Day 2+ unless compressed & tiny window
        if (paper.isPractical && !compressedMode && totalSlots > 2) {
            minSlot = maxOf(minSlot, 2)
        }
        return minSlot
    }

    private fun canPlaceALevelPaper(
        paper: ExamPaperSpec,
        slotIdx: Int,
        aLevelSlots: Array<MutableList<PlacedPaper>>,
        activeCombinations: List<CombinationDefinition>,
        usedLabTypes: Map<String, Int>,
        labCountByType: Map<String, Int>,
        compressedMode: Boolean,
        placedByPaperId: Map<String, Int>
    ): Boolean {
        val currentDay = slotIdx / 2

        // Check same-day rule for same subject if not compressed
        if (!compressedMode) {
            val siblingPaperNums = listOf(1, 2, 3).filter { it != paper.paperNumber }
            for (num in siblingPaperNums) {
                val siblingSlot = placedByPaperId["${paper.baseSubjectKey}_$num"]
                if (siblingSlot != null && siblingSlot / 2 == currentDay) {
                    return false
                }
            }
        }

        // Check lab availability across BOTH levels
        if (paper.isPractical && paper.requiredLabType != null) {
            val availableLabs = (labCountByType[paper.requiredLabType] ?: 1).coerceAtLeast(1)
            val alreadyUsed = usedLabTypes[paper.requiredLabType] ?: 0
            if (alreadyUsed >= availableLabs) return false
        }

        val existing = aLevelSlots[slotIdx]
        for (other in existing) {
            if (other.paper.baseSubjectKey == paper.baseSubjectKey) return false
            if (paper.category == SubjectCategory.A_GENERAL || other.paper.category == SubjectCategory.A_GENERAL) {
                // GS conflicts with all; in standard mode BAM also gets its dedicated opening slot
                if (paper.baseSubjectKey == "AL_GS" || other.paper.baseSubjectKey == "AL_GS") return false
                if (!compressedMode) return false
                val bamSubject = if (paper.baseSubjectKey == "AL_BAM") other.paper.baseSubjectKey else paper.baseSubjectKey
                val sharesBamCombo = activeCombinations.any {
                    "AL_BAM" in it.subjectKeys && bamSubject in it.subjectKeys
                }
                if (sharesBamCombo) return false
            }
            val sharesCombination = activeCombinations.any { combo ->
                paper.baseSubjectKey in combo.subjectKeys && other.paper.baseSubjectKey in combo.subjectKeys
            }
            if (sharesCombination) return false
        }
        return true
    }

    private fun canPlaceOLevelPaper(
        paper: ExamPaperSpec,
        slotIdx: Int,
        oLevelSlots: Array<MutableList<PlacedPaper>>,
        electivesMap: Map<String, OLevelElectiveConfig>,
        usedLabTypes: Map<String, Int>,
        labCountByType: Map<String, Int>,
        compressedMode: Boolean,
        placedByPaperId: Map<String, Int>
    ): Boolean {
        val currentDay = slotIdx / 2

        if (!compressedMode) {
            val siblingPaperNums = listOf(1, 2).filter { it != paper.paperNumber }
            for (num in siblingPaperNums) {
                val siblingSlot = placedByPaperId["${paper.baseSubjectKey}_$num"]
                if (siblingSlot != null && siblingSlot / 2 == currentDay) {
                    return false
                }
            }
        }

        if (paper.isPractical && paper.requiredLabType != null) {
            val availableLabs = (labCountByType[paper.requiredLabType] ?: 1).coerceAtLeast(1)
            val alreadyUsed = usedLabTypes[paper.requiredLabType] ?: 0
            if (alreadyUsed >= availableLabs) return false
        }

        val existing = oLevelSlots[slotIdx]
        for (other in existing) {
            if (other.paper.baseSubjectKey == paper.baseSubjectKey) return false
            // Core subjects cannot overlap any other O-Level subject
            if (paper.category == SubjectCategory.O_CORE || other.paper.category == SubjectCategory.O_CORE) {
                return false
            }
            // Electives: check student stream overlap
            val myStreams = electivesMap[paper.baseSubjectKey]?.studentStreams ?: emptySet()
            val otherStreams = electivesMap[other.paper.baseSubjectKey]?.studentStreams ?: emptySet()
            if (myStreams.intersect(otherStreams).isNotEmpty()) {
                return false
            }
        }
        return true
    }

    private fun buildRuleNotes(
        paper: ExamPaperSpec,
        slotIdx: Int,
        existingInSlot: List<PlacedPaper>,
        prevPaperSlot: Int?,
        compressedMode: Boolean,
        activeCombinations: List<CombinationDefinition>
    ): List<String> {
        val notes = mutableListOf<String>()
        if (existingInSlot.isNotEmpty()) {
            val peers = existingInSlot.joinToString(", ") { it.paper.subjectName }
            notes.add("Sambamba na $peers (hakuna mgongano wa tahasusi)")
        }
        if (prevPaperSlot != null && compressedMode && (prevPaperSlot / 2) == (slotIdx / 2)) {
            notes.add("Compressed Mode: Karatasi 2 za somo moja siku moja")
        }
        val combos = activeCombinations.filter { paper.baseSubjectKey in it.subjectKeys }.map { it.code }
        if (combos.isNotEmpty() && paper.baseSubjectKey != "AL_GS") {
            notes.add("Tahasusi: ${combos.joinToString(", ")}")
        }
        return notes
    }

    private fun buildOLevelRuleNotes(
        paper: ExamPaperSpec,
        slotIdx: Int,
        existingInSlot: List<PlacedPaper>,
        prevPaperSlot: Int?,
        compressedMode: Boolean
    ): List<String> {
        val notes = mutableListOf<String>()
        if (paper.category == SubjectCategory.O_CORE && !paper.isPractical) {
            notes.add("Somo la Lazima (Core) — limepangwa pekee kwa O-Level")
        }
        if (existingInSlot.isNotEmpty()) {
            val peers = existingInSlot.joinToString(", ") { it.paper.subjectName }
            notes.add("Sambamba na $peers (usajili wa wanafunzi haugongani)")
        }
        if (prevPaperSlot != null && compressedMode && (prevPaperSlot / 2) == (slotIdx / 2)) {
            notes.add("Compressed Mode: Nadharia na Vitendo siku moja")
        }
        return notes
    }

    private fun pickInvigilator(
        paper: ExamPaperSpec,
        invigilators: List<Invigilator>,
        usedInvigilatorIds: Set<String>,
        dutyCounts: Map<String, Int>
    ): Invigilator? {
        // Strictly prefer invigilators who are free in this slot AND do NOT teach this subject
        val eligible = invigilators
            .filter { it.id !in usedInvigilatorIds && paper.baseSubjectKey !in it.taughtSubjectKeys }
            .sortedBy { dutyCounts[it.id] ?: 0 }

        return eligible.firstOrNull()
    }

    private fun computePracticalShiftStart(session: SessionPeriod, shiftIdx: Int): String {
        if (shiftIdx == 0) return session.startTime
        // Stagger shifts by 3h 30m (210 mins) or 3h (180 mins) cleanly
        return addMinutesToTime(session.startTime, shiftIdx * 210)
    }

    private fun addMinutesToTime(startHhMm: String, minutesToAdd: Int): String {
        val parts = startHhMm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 8
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val totalMins = (h * 60 + m + minutesToAdd) % (24 * 60)
        val outH = totalMins / 60
        val outM = totalMins % 60
        return "%02d:%02d".format(outH, outM)
    }

    private data class PlacedPaper(
        val paper: ExamPaperSpec,
        val ruleNotes: List<String>
    )
}
