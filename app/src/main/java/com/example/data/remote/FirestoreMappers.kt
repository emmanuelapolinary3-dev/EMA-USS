package com.example.data.remote

import com.example.domain.model.*
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

internal object FirestoreMappers {

    private fun Map<String, Any?>.compact(): Map<String, Any> =
        buildMap {
            for ((k, v) in this@compact) {
                if (v != null) put(k, v)
            }
        }

    // ---- ExamDate ----
    private fun ExamDate.toMap(): Map<String, Any> = mapOf(
        "year" to year.toLong(),
        "month" to month.toLong(),
        "dayOfMonth" to dayOfMonth.toLong()
    )

    private fun Map<*, *>.toExamDate(): ExamDate? {
        val y = (this["year"] as? Number)?.toInt() ?: return null
        val m = (this["month"] as? Number)?.toInt() ?: return null
        val d = (this["dayOfMonth"] as? Number)?.toInt() ?: return null
        return ExamDate(y, m, d)
    }

    // ---- ExamRoom ----
    private fun ExamRoom.toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "capacity" to capacity.toLong(),
        "isLab" to isLab,
        "labType" to labType
    ).compact()

    private fun Map<*, *>.toExamRoom(): ExamRoom? {
        val id = this["id"] as? String ?: return null
        val name = this["name"] as? String ?: return null
        return ExamRoom(
            id = id,
            name = name,
            capacity = (this["capacity"] as? Number)?.toInt() ?: 40,
            isLab = this["isLab"] as? Boolean ?: false,
            labType = this["labType"] as? String
        )
    }

    // ---- SchedulerInput ----
    fun SchedulerInput.toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "examScope" to examScope.name,
        "oLevelType" to oLevelType.name,
        "startDate" to startDate.toMap(),
        "endDate" to endDate.toMap(),
        "compressedMode" to compressedMode,
        "skipHolidays" to skipHolidays,
        "oLevelCoreCandidates" to oLevelCoreCandidates.toLong(),
        "includeOLevelSciencePracticals" to includeOLevelSciencePracticals,
        "combinations" to combinations.map {
            mapOf(
                "code" to it.code,
                "nameSw" to it.nameSw,
                "subjectKeys" to it.subjectKeys.toList(),
                "candidateCount" to it.candidateCount.toLong(),
                "enabled" to it.enabled
            )
        },
        "oLevelElectives" to oLevelElectives.map {
            mapOf(
                "subjectKey" to it.subjectKey,
                "subjectCode" to it.subjectCode,
                "subjectName" to it.subjectName,
                "candidateCount" to it.candidateCount.toLong(),
                "hasPracticalInCsee" to it.hasPracticalInCsee,
                "practicalLabType" to it.practicalLabType,
                "enabled" to it.enabled,
                "studentStreams" to it.studentStreams.toList()
            ).compact()
        },
        "rooms" to rooms.map { it.toMap() },
        "invigilators" to invigilators.map {
            mapOf(
                "id" to it.id,
                "name" to it.name,
                "department" to it.department,
                "taughtSubjectKeys" to it.taughtSubjectKeys.toList()
            )
        },
        "customHolidays" to customHolidays.map { it.toMap() }
    )

    fun mapToSchedulerInput(map: Map<*, *>): SchedulerInput? {
        val def = DefaultSchoolData.defaultInput()
        val title = map["title"] as? String ?: return null
        val examScope = enumValues<ExamScope>().firstOrNull { it.name == map["examScope"] as? String } ?: def.examScope
        val oLevelType = enumValues<OLevelExamType>().firstOrNull { it.name == map["oLevelType"] as? String } ?: def.oLevelType
        val startDate = (map["startDate"] as? Map<*, *>)?.toExamDate() ?: def.startDate
        val endDate = (map["endDate"] as? Map<*, *>)?.toExamDate() ?: def.endDate
        val compressedMode = map["compressedMode"] as? Boolean ?: def.compressedMode
        val skipHolidays = map["skipHolidays"] as? Boolean ?: def.skipHolidays
        val oLevelCoreCandidates = (map["oLevelCoreCandidates"] as? Number)?.toInt() ?: def.oLevelCoreCandidates
        val includePracticals = map["includeOLevelSciencePracticals"] as? Boolean ?: def.includeOLevelSciencePracticals

        val combinations = (map["combinations"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            CombinationDefinition(
                code = m["code"] as? String ?: return@mapNotNull null,
                nameSw = m["nameSw"] as? String ?: "",
                subjectKeys = (m["subjectKeys"] as? List<*>)?.mapNotNull { it as? String }?.toSet() ?: emptySet(),
                candidateCount = (m["candidateCount"] as? Number)?.toInt() ?: 0,
                enabled = m["enabled"] as? Boolean ?: true
            )
        } ?: def.combinations

        val electives = (map["oLevelElectives"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            OLevelElectiveConfig(
                subjectKey = m["subjectKey"] as? String ?: return@mapNotNull null,
                subjectCode = m["subjectCode"] as? String ?: "",
                subjectName = m["subjectName"] as? String ?: "",
                candidateCount = (m["candidateCount"] as? Number)?.toInt() ?: 0,
                hasPracticalInCsee = m["hasPracticalInCsee"] as? Boolean ?: false,
                practicalLabType = m["practicalLabType"] as? String,
                enabled = m["enabled"] as? Boolean ?: true,
                studentStreams = (m["studentStreams"] as? List<*>)?.mapNotNull { it as? String }?.toSet() ?: emptySet()
            )
        } ?: def.oLevelElectives

        val rooms = (map["rooms"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toExamRoom() } ?: def.rooms

        val invigilators = (map["invigilators"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            Invigilator(
                id = m["id"] as? String ?: return@mapNotNull null,
                name = m["name"] as? String ?: return@mapNotNull null,
                department = m["department"] as? String ?: "",
                taughtSubjectKeys = (m["taughtSubjectKeys"] as? List<*>)?.mapNotNull { it as? String }?.toSet() ?: emptySet()
            )
        } ?: def.invigilators

        val customHolidays = (map["customHolidays"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.toExamDate()
        }?.toSet() ?: emptySet()

        return SchedulerInput(
            title = title,
            examScope = examScope,
            oLevelType = oLevelType,
            startDate = startDate,
            endDate = endDate,
            compressedMode = compressedMode,
            skipHolidays = skipHolidays,
            oLevelCoreCandidates = oLevelCoreCandidates,
            includeOLevelSciencePracticals = includePracticals,
            combinations = combinations,
            oLevelElectives = electives,
            rooms = rooms,
            invigilators = invigilators,
            customHolidays = customHolidays
        )
    }

    // ---- GeneratedTimetable (NECTA Saved Timetable) ----
    private fun ExamPaperSpec.toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "subjectCode" to subjectCode,
        "subjectName" to subjectName,
        "baseSubjectKey" to baseSubjectKey,
        "paperNumber" to paperNumber.toLong(),
        "isPractical" to isPractical,
        "durationMinutes" to durationMinutes.toLong(),
        "level" to level.name,
        "category" to category.name,
        "candidateCount" to candidateCount.toLong(),
        "priorityOrder" to priorityOrder.toLong(),
        "requiredLabType" to requiredLabType
    ).compact()

    private fun Map<*, *>.toExamPaperSpec(): ExamPaperSpec? {
        return ExamPaperSpec(
            id = this["id"] as? String ?: return null,
            subjectCode = this["subjectCode"] as? String ?: "",
            subjectName = this["subjectName"] as? String ?: "",
            baseSubjectKey = this["baseSubjectKey"] as? String ?: "",
            paperNumber = (this["paperNumber"] as? Number)?.toInt() ?: 1,
            isPractical = this["isPractical"] as? Boolean ?: false,
            durationMinutes = (this["durationMinutes"] as? Number)?.toInt() ?: 180,
            level = enumValues<EducationLevel>().firstOrNull { it.name == this["level"] as? String } ?: EducationLevel.O_LEVEL,
            category = enumValues<SubjectCategory>().firstOrNull { it.name == this["category"] as? String } ?: SubjectCategory.O_CORE,
            candidateCount = (this["candidateCount"] as? Number)?.toInt() ?: 0,
            priorityOrder = (this["priorityOrder"] as? Number)?.toInt() ?: 0,
            requiredLabType = this["requiredLabType"] as? String
        )
    }

    private fun ScheduledExamItem.toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "paper" to paper.toMap(),
        "date" to date.toMap(),
        "session" to session.name,
        "timeRange" to timeRange,
        "roomAllocations" to roomAllocations.map {
            mapOf(
                "roomName" to it.roomName,
                "isLab" to it.isLab,
                "allocatedCandidates" to it.allocatedCandidates.toLong(),
                "capacity" to it.capacity.toLong(),
                "invigilatorName" to it.invigilatorName,
                "invigilatorDepartment" to it.invigilatorDepartment
            )
        },
        "practicalShifts" to practicalShifts.map {
            mapOf(
                "shiftCode" to it.shiftCode,
                "labelSw" to it.labelSw,
                "candidateCount" to it.candidateCount.toLong(),
                "timeRange" to it.timeRange,
                "labName" to it.labName
            )
        },
        "advanceInstructionsDate" to advanceInstructionsDate?.toMap(),
        "ruleNotes" to ruleNotes
    ).compact()

    private fun Map<*, *>.toScheduledExamItem(): ScheduledExamItem? {
        val paper = (this["paper"] as? Map<*, *>)?.toExamPaperSpec() ?: return null
        val date = (this["date"] as? Map<*, *>)?.toExamDate() ?: return null
        val session = enumValues<SessionPeriod>().firstOrNull { it.name == this["session"] as? String } ?: SessionPeriod.MORNING
        val allocations = (this["roomAllocations"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            RoomAllocation(
                roomName = m["roomName"] as? String ?: "",
                isLab = m["isLab"] as? Boolean ?: false,
                allocatedCandidates = (m["allocatedCandidates"] as? Number)?.toInt() ?: 0,
                capacity = (m["capacity"] as? Number)?.toInt() ?: 0,
                invigilatorName = m["invigilatorName"] as? String ?: "",
                invigilatorDepartment = m["invigilatorDepartment"] as? String ?: ""
            )
        } ?: emptyList()
        val shifts = (this["practicalShifts"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            PracticalShift(
                shiftCode = m["shiftCode"] as? String ?: "",
                labelSw = m["labelSw"] as? String ?: "",
                candidateCount = (m["candidateCount"] as? Number)?.toInt() ?: 0,
                timeRange = m["timeRange"] as? String ?: "",
                labName = m["labName"] as? String ?: ""
            )
        } ?: emptyList()
        return ScheduledExamItem(
            id = this["id"] as? String ?: paper.id,
            paper = paper,
            date = date,
            session = session,
            timeRange = this["timeRange"] as? String ?: "",
            roomAllocations = allocations,
            practicalShifts = shifts,
            advanceInstructionsDate = (this["advanceInstructionsDate"] as? Map<*, *>)?.toExamDate(),
            ruleNotes = (this["ruleNotes"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        )
    }

    fun GeneratedTimetable.toFirestoreCreateMap(userId: String): Map<String, Any> {
        val safeTitle = title.trim().ifBlank { "Ratiba ya NECTA" }.take(150)
        return mapOf(
            "userId" to userId,
            "title" to safeTitle,
            "examScopeName" to examScope.name,
            "oLevelTypeCode" to oLevelType.code,
            "startDateIso" to startDate.isoString(),
            "endDateIso" to endDate.isoString(),
            "workingDaysCount" to workingDaysCount.toLong(),
            "totalScheduledPapers" to totalScheduledPapers.toLong(),
            "compressedMode" to compressedMode,
            "clientCreatedAtMillis" to createdAtMillis.coerceAtLeast(0L),
            "payload" to toPayloadMap(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun GeneratedTimetable.toFirestoreUpdateMap(): Map<String, Any> {
        val safeTitle = title.trim().ifBlank { "Ratiba ya NECTA" }.take(150)
        return mapOf(
            "title" to safeTitle,
            "examScopeName" to examScope.name,
            "oLevelTypeCode" to oLevelType.code,
            "startDateIso" to startDate.isoString(),
            "endDateIso" to endDate.isoString(),
            "workingDaysCount" to workingDaysCount.toLong(),
            "totalScheduledPapers" to totalScheduledPapers.toLong(),
            "compressedMode" to compressedMode,
            "payload" to toPayloadMap(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private fun GeneratedTimetable.toPayloadMap(): Map<String, Any> = mapOf(
        "totalSlotsCount" to totalSlotsCount.toLong(),
        "days" to days.map { day ->
            mapOf(
                "dayIndex" to day.dayIndex.toLong(),
                "date" to day.date.toMap(),
                "morningExams" to day.morningExams.map { it.toMap() },
                "afternoonExams" to day.afternoonExams.map { it.toMap() },
                "advanceInstructionsDue" to day.advanceInstructionsDue.map { alert ->
                    mapOf(
                        "prepDate" to alert.prepDate.toMap(),
                        "practicalDate" to alert.practicalDate.toMap(),
                        "subjectName" to alert.subjectName,
                        "level" to alert.level.name,
                        "labRequired" to alert.labRequired,
                        "shiftsSummary" to alert.shiftsSummary
                    )
                }
            )
        },
        "skippedDays" to skippedDays.map {
            mapOf(
                "date" to it.date.toMap(),
                "reasonSw" to it.reasonSw,
                "reasonEn" to it.reasonEn,
                "isHoliday" to it.isHoliday
            )
        },
        "warnings" to warnings.map {
            mapOf(
                "severity" to it.severity.name,
                "title" to it.title,
                "message" to it.message
            )
        },
        "unscheduledPapers" to unscheduledPapers.map { it.toMap() }
    )

    fun documentToGeneratedTimetable(doc: DocumentSnapshot): GeneratedTimetable? {
        if (!doc.exists()) return null
        val payload = doc.get("payload") as? Map<*, *> ?: return null
        val title = doc.getString("title") ?: return null
        val examScope = enumValues<ExamScope>().firstOrNull {
            it.name == doc.getString("examScopeName")
        } ?: ExamScope.BOTH
        val oLevelType = enumValues<OLevelExamType>().firstOrNull {
            it.code == doc.getString("oLevelTypeCode")
        } ?: OLevelExamType.CSEE
        val startDate = ExamDate.parseIso(doc.getString("startDateIso") ?: "") ?: ExamDate(2026, 8, 10)
        val endDate = ExamDate.parseIso(doc.getString("endDateIso") ?: "") ?: ExamDate(2026, 8, 21)

        val days = (payload["days"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val date = (m["date"] as? Map<*, *>)?.toExamDate() ?: return@mapNotNull null
            val morning = (m["morningExams"] as? List<*>)?.mapNotNull {
                (it as? Map<*, *>)?.toScheduledExamItem()
            } ?: emptyList()
            val afternoon = (m["afternoonExams"] as? List<*>)?.mapNotNull {
                (it as? Map<*, *>)?.toScheduledExamItem()
            } ?: emptyList()
            val alerts = (m["advanceInstructionsDue"] as? List<*>)?.mapNotNull { a ->
                val am = a as? Map<*, *> ?: return@mapNotNull null
                val prep = (am["prepDate"] as? Map<*, *>)?.toExamDate() ?: return@mapNotNull null
                val prac = (am["practicalDate"] as? Map<*, *>)?.toExamDate() ?: return@mapNotNull null
                AdvanceInstructionAlert(
                    prepDate = prep,
                    practicalDate = prac,
                    subjectName = am["subjectName"] as? String ?: "",
                    level = enumValues<EducationLevel>().firstOrNull { it.name == am["level"] as? String } ?: EducationLevel.O_LEVEL,
                    labRequired = am["labRequired"] as? String ?: "",
                    shiftsSummary = am["shiftsSummary"] as? String ?: ""
                )
            } ?: emptyList()

            TimetableDay(
                dayIndex = (m["dayIndex"] as? Number)?.toInt() ?: 0,
                date = date,
                morningExams = morning,
                afternoonExams = afternoon,
                advanceInstructionsDue = alerts
            )
        } ?: emptyList()

        val skippedDays = (payload["skippedDays"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val date = (m["date"] as? Map<*, *>)?.toExamDate() ?: return@mapNotNull null
            SkippedDay(
                date = date,
                reasonSw = m["reasonSw"] as? String ?: "",
                reasonEn = m["reasonEn"] as? String ?: "",
                isHoliday = m["isHoliday"] as? Boolean ?: false
            )
        } ?: emptyList()

        val warnings = (payload["warnings"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchedulerWarning(
                severity = enumValues<WarningSeverity>().firstOrNull { it.name == m["severity"] as? String } ?: WarningSeverity.INFO,
                title = m["title"] as? String ?: "",
                message = m["message"] as? String ?: ""
            )
        } ?: emptyList()

        val unscheduled = (payload["unscheduledPapers"] as? List<*>)?.mapNotNull {
            (it as? Map<*, *>)?.toExamPaperSpec()
        } ?: emptyList()

        return GeneratedTimetable(
            id = doc.id,
            title = title,
            examScope = examScope,
            oLevelType = oLevelType,
            startDate = startDate,
            endDate = endDate,
            compressedMode = doc.getBoolean("compressedMode") ?: false,
            workingDaysCount = (doc.getLong("workingDaysCount") ?: 0L).toInt(),
            totalSlotsCount = (payload["totalSlotsCount"] as? Number)?.toInt() ?: 0,
            totalScheduledPapers = (doc.getLong("totalScheduledPapers") ?: 0L).toInt(),
            days = days,
            skippedDays = skippedDays,
            warnings = warnings,
            unscheduledPapers = unscheduled,
            createdAtMillis = doc.getLong("clientCreatedAtMillis") ?: 0L
        )
    }

    // ---- SchoolTimetableInput & GeneratedSchoolTimetable ----
    private fun SchoolBellConfig.toMap(): Map<String, Any> = mapOf(
        "daysCount" to daysCount.toLong(),
        "periodsPerDay" to periodsPerDay.toLong(),
        "startHour" to startHour.toLong(),
        "startMinute" to startMinute.toLong(),
        "periodDurationMinutes" to periodDurationMinutes.toLong(),
        "shortBreakAfterPeriod" to shortBreakAfterPeriod.toLong(),
        "shortBreakMinutes" to shortBreakMinutes.toLong(),
        "lunchBreakAfterPeriod" to lunchBreakAfterPeriod.toLong(),
        "lunchBreakMinutes" to lunchBreakMinutes.toLong()
    )

    private fun Map<*, *>.toSchoolBellConfig(): SchoolBellConfig {
        val def = SchoolBellConfig()
        return SchoolBellConfig(
            daysCount = (this["daysCount"] as? Number)?.toInt() ?: def.daysCount,
            periodsPerDay = (this["periodsPerDay"] as? Number)?.toInt() ?: def.periodsPerDay,
            startHour = (this["startHour"] as? Number)?.toInt() ?: def.startHour,
            startMinute = (this["startMinute"] as? Number)?.toInt() ?: def.startMinute,
            periodDurationMinutes = (this["periodDurationMinutes"] as? Number)?.toInt() ?: def.periodDurationMinutes,
            shortBreakAfterPeriod = (this["shortBreakAfterPeriod"] as? Number)?.toInt() ?: def.shortBreakAfterPeriod,
            shortBreakMinutes = (this["shortBreakMinutes"] as? Number)?.toInt() ?: def.shortBreakMinutes,
            lunchBreakAfterPeriod = (this["lunchBreakAfterPeriod"] as? Number)?.toInt() ?: def.lunchBreakAfterPeriod,
            lunchBreakMinutes = (this["lunchBreakMinutes"] as? Number)?.toInt() ?: def.lunchBreakMinutes
        )
    }

    fun SchoolTimetableInput.toMap(): Map<String, Any> = mapOf(
        "title" to title,
        "bell" to bell.toMap(),
        "classes" to classes.map {
            mapOf("id" to it.id, "name" to it.name, "homeRoomId" to it.homeRoomId)
        },
        "subjects" to subjects.map {
            mapOf(
                "id" to it.id,
                "shortCode" to it.shortCode,
                "name" to it.name,
                "colorArgb" to it.colorArgb,
                "isHeavyMorningPreferred" to it.isHeavyMorningPreferred,
                "requiresLabType" to it.requiresLabType
            ).compact()
        },
        "teachers" to teachers.map {
            mapOf(
                "id" to it.id,
                "name" to it.name,
                "initials" to it.initials,
                "maxPeriodsPerDay" to it.maxPeriodsPerDay.toLong(),
                "unavailableSlots" to it.unavailableSlots.toList()
            )
        },
        "rooms" to rooms.map { it.toMap() },
        "lessons" to lessons.map {
            mapOf(
                "id" to it.id,
                "classId" to it.classId,
                "subjectId" to it.subjectId,
                "teacherId" to it.teacherId,
                "periodsPerWeek" to it.periodsPerWeek.toLong(),
                "doublePeriodsCount" to it.doublePeriodsCount.toLong(),
                "roomIdOverride" to it.roomIdOverride
            ).compact()
        },
        "constraints" to mapOf(
            "avoidSameSubjectTwicePerDay" to constraints.avoidSameSubjectTwicePerDay,
            "distributeEvenlyAcrossWeek" to constraints.distributeEvenlyAcrossWeek,
            "heavySubjectsInMorning" to constraints.heavySubjectsInMorning,
            "respectTeacherTimeOff" to constraints.respectTeacherTimeOff,
            "respectTeacherMaxPerDay" to constraints.respectTeacherMaxPerDay
        )
    )

    fun mapToSchoolTimetableInput(map: Map<*, *>): SchoolTimetableInput? {
        val def = DefaultSchoolTimetableData.defaultInput()
        val title = map["title"] as? String ?: return null
        val bell = (map["bell"] as? Map<*, *>)?.toSchoolBellConfig() ?: def.bell
        val classes = (map["classes"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolClassDef(
                id = m["id"] as? String ?: return@mapNotNull null,
                name = m["name"] as? String ?: return@mapNotNull null,
                homeRoomId = m["homeRoomId"] as? String ?: ""
            )
        } ?: def.classes

        val subjects = (map["subjects"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolSubjectDef(
                id = m["id"] as? String ?: return@mapNotNull null,
                shortCode = m["shortCode"] as? String ?: "",
                name = m["name"] as? String ?: "",
                colorArgb = (m["colorArgb"] as? Number)?.toLong() ?: 0xFF2563EB,
                isHeavyMorningPreferred = m["isHeavyMorningPreferred"] as? Boolean ?: false,
                requiresLabType = m["requiresLabType"] as? String
            )
        } ?: def.subjects

        val teachers = (map["teachers"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolTeacherDef(
                id = m["id"] as? String ?: return@mapNotNull null,
                name = m["name"] as? String ?: return@mapNotNull null,
                initials = m["initials"] as? String ?: "",
                maxPeriodsPerDay = (m["maxPeriodsPerDay"] as? Number)?.toInt() ?: 6,
                unavailableSlots = (m["unavailableSlots"] as? List<*>)?.mapNotNull { it as? String }?.toSet() ?: emptySet()
            )
        } ?: def.teachers

        val rooms = (map["rooms"] as? List<*>)?.mapNotNull { (it as? Map<*, *>)?.toExamRoom() } ?: def.rooms

        val lessons = (map["lessons"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            SchoolLessonSpec(
                id = m["id"] as? String ?: return@mapNotNull null,
                classId = m["classId"] as? String ?: return@mapNotNull null,
                subjectId = m["subjectId"] as? String ?: return@mapNotNull null,
                teacherId = m["teacherId"] as? String ?: return@mapNotNull null,
                periodsPerWeek = (m["periodsPerWeek"] as? Number)?.toInt() ?: 1,
                doublePeriodsCount = (m["doublePeriodsCount"] as? Number)?.toInt() ?: 0,
                roomIdOverride = m["roomIdOverride"] as? String
            )
        } ?: def.lessons

        val cMap = map["constraints"] as? Map<*, *>
        val constraints = if (cMap != null) {
            SchoolConstraintsConfig(
                avoidSameSubjectTwicePerDay = cMap["avoidSameSubjectTwicePerDay"] as? Boolean ?: true,
                distributeEvenlyAcrossWeek = cMap["distributeEvenlyAcrossWeek"] as? Boolean ?: true,
                heavySubjectsInMorning = cMap["heavySubjectsInMorning"] as? Boolean ?: true,
                respectTeacherTimeOff = cMap["respectTeacherTimeOff"] as? Boolean ?: true,
                respectTeacherMaxPerDay = cMap["respectTeacherMaxPerDay"] as? Boolean ?: true
            )
        } else def.constraints

        return SchoolTimetableInput(
            title = title,
            bell = bell,
            classes = classes,
            subjects = subjects,
            teachers = teachers,
            rooms = rooms,
            lessons = lessons,
            constraints = constraints
        )
    }

    fun GeneratedSchoolTimetable.toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title,
        "bell" to bell.toMap(),
        "cards" to cards.map {
            mapOf(
                "id" to it.id,
                "lessonId" to it.lessonId,
                "classId" to it.classId,
                "className" to it.className,
                "subjectId" to it.subjectId,
                "subjectShort" to it.subjectShort,
                "subjectName" to it.subjectName,
                "colorArgb" to it.colorArgb,
                "teacherId" to it.teacherId,
                "teacherName" to it.teacherName,
                "teacherInitials" to it.teacherInitials,
                "roomId" to it.roomId,
                "roomName" to it.roomName,
                "dayIndex" to it.dayIndex.toLong(),
                "periodIndex" to it.periodIndex.toLong(),
                "isDoublePeriod" to it.isDoublePeriod,
                "isDoubleFirstHalf" to it.isDoubleFirstHalf,
                "groupBlockId" to it.groupBlockId
            )
        },
        "totalRequestedPeriods" to totalRequestedPeriods.toLong(),
        "totalPlacedPeriods" to totalPlacedPeriods.toLong(),
        "unplaced" to unplaced.map {
            mapOf(
                "className" to it.className,
                "subjectName" to it.subjectName,
                "teacherName" to it.teacherName,
                "remainingPeriods" to it.remainingPeriods.toLong(),
                "reasonSw" to it.reasonSw
            )
        },
        "createdAtMillis" to createdAtMillis
    )

    fun mapToGeneratedSchoolTimetable(map: Map<*, *>): GeneratedSchoolTimetable? {
        val id = map["id"] as? String ?: return null
        val title = map["title"] as? String ?: "Ratiba ya Shule"
        val bell = (map["bell"] as? Map<*, *>)?.toSchoolBellConfig() ?: SchoolBellConfig()
        val cards = (map["cards"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            PlacedLessonCard(
                id = m["id"] as? String ?: return@mapNotNull null,
                lessonId = m["lessonId"] as? String ?: "",
                classId = m["classId"] as? String ?: "",
                className = m["className"] as? String ?: "",
                subjectId = m["subjectId"] as? String ?: "",
                subjectShort = m["subjectShort"] as? String ?: "",
                subjectName = m["subjectName"] as? String ?: "",
                colorArgb = (m["colorArgb"] as? Number)?.toLong() ?: 0xFF2563EB,
                teacherId = m["teacherId"] as? String ?: "",
                teacherName = m["teacherName"] as? String ?: "",
                teacherInitials = m["teacherInitials"] as? String ?: "",
                roomId = m["roomId"] as? String ?: "",
                roomName = m["roomName"] as? String ?: "",
                dayIndex = (m["dayIndex"] as? Number)?.toInt() ?: 0,
                periodIndex = (m["periodIndex"] as? Number)?.toInt() ?: 0,
                isDoublePeriod = m["isDoublePeriod"] as? Boolean ?: false,
                isDoubleFirstHalf = m["isDoubleFirstHalf"] as? Boolean ?: false,
                groupBlockId = m["groupBlockId"] as? String ?: ""
            )
        } ?: emptyList()
        val unplaced = (map["unplaced"] as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            UnplacedLessonSummary(
                className = m["className"] as? String ?: "",
                subjectName = m["subjectName"] as? String ?: "",
                teacherName = m["teacherName"] as? String ?: "",
                remainingPeriods = (m["remainingPeriods"] as? Number)?.toInt() ?: 0,
                reasonSw = m["reasonSw"] as? String ?: ""
            )
        } ?: emptyList()

        return GeneratedSchoolTimetable(
            id = id,
            title = title,
            bell = bell,
            cards = cards,
            totalRequestedPeriods = (map["totalRequestedPeriods"] as? Number)?.toInt() ?: 0,
            totalPlacedPeriods = (map["totalPlacedPeriods"] as? Number)?.toInt() ?: 0,
            unplaced = unplaced,
            createdAtMillis = (map["createdAtMillis"] as? Number)?.toLong() ?: 0L
        )
    }
}
