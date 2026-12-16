package com.example.domain.model

object DefaultSchoolData {

    fun defaultCombinations(): List<CombinationDefinition> = listOf(
        CombinationDefinition(
            code = "PCM",
            nameSw = "Physics, Chemistry, Adv. Mathematics",
            subjectKeys = setOf("AL_GS", "AL_PHYSICS", "AL_CHEMISTRY", "AL_ADV_MATH"),
            candidateCount = 34,
            enabled = true
        ),
        CombinationDefinition(
            code = "PCB",
            nameSw = "Physics, Chemistry, Biology",
            subjectKeys = setOf("AL_GS", "AL_BAM", "AL_PHYSICS", "AL_CHEMISTRY", "AL_BIOLOGY"),
            candidateCount = 42,
            enabled = true
        ),
        CombinationDefinition(
            code = "PGM",
            nameSw = "Physics, Geography, Adv. Mathematics",
            subjectKeys = setOf("AL_GS", "AL_PHYSICS", "AL_GEOGRAPHY", "AL_ADV_MATH"),
            candidateCount = 18,
            enabled = true
        ),
        CombinationDefinition(
            code = "EGM",
            nameSw = "Economics, Geography, Adv. Mathematics",
            subjectKeys = setOf("AL_GS", "AL_ECONOMICS", "AL_GEOGRAPHY", "AL_ADV_MATH"),
            candidateCount = 26,
            enabled = true
        ),
        CombinationDefinition(
            code = "HGL",
            nameSw = "History, Geography, English Language",
            subjectKeys = setOf("AL_GS", "AL_HISTORY", "AL_GEOGRAPHY", "AL_ENGLISH"),
            candidateCount = 30,
            enabled = true
        ),
        CombinationDefinition(
            code = "HKL",
            nameSw = "History, Kiswahili, English Language",
            subjectKeys = setOf("AL_GS", "AL_HISTORY", "AL_KISWAHILI", "AL_ENGLISH"),
            candidateCount = 28,
            enabled = true
        ),
        CombinationDefinition(
            code = "HGE",
            nameSw = "History, Geography, Economics",
            subjectKeys = setOf("AL_GS", "AL_BAM", "AL_HISTORY", "AL_GEOGRAPHY", "AL_ECONOMICS"),
            candidateCount = 24,
            enabled = false
        ),
        CombinationDefinition(
            code = "ECA",
            nameSw = "Economics, Commerce, Accountancy",
            subjectKeys = setOf("AL_GS", "AL_BAM", "AL_ECONOMICS", "AL_COMMERCE", "AL_ACCOUNTANCY"),
            candidateCount = 22,
            enabled = true
        )
    )

    fun defaultOLevelElectives(): List<OLevelElectiveConfig> = listOf(
        OLevelElectiveConfig(
            subjectKey = "OL_PHYSICS",
            subjectCode = "031",
            subjectName = "Physics",
            candidateCount = 96,
            hasPracticalInCsee = true,
            practicalLabType = "PHYSICS",
            enabled = true,
            studentStreams = setOf("SCIENCE")
        ),
        OLevelElectiveConfig(
            subjectKey = "OL_CHEMISTRY",
            subjectCode = "032",
            subjectName = "Chemistry",
            candidateCount = 104,
            hasPracticalInCsee = true,
            practicalLabType = "CHEMISTRY",
            enabled = true,
            studentStreams = setOf("SCIENCE")
        ),
        OLevelElectiveConfig(
            subjectKey = "OL_BOOKKEEPING",
            subjectCode = "062",
            subjectName = "Book-Keeping",
            candidateCount = 48,
            hasPracticalInCsee = false,
            practicalLabType = null,
            enabled = true,
            studentStreams = setOf("BUSINESS")
        ),
        OLevelElectiveConfig(
            subjectKey = "OL_COMMERCE",
            subjectCode = "061",
            subjectName = "Commerce",
            candidateCount = 48,
            hasPracticalInCsee = false,
            practicalLabType = null,
            enabled = true,
            studentStreams = setOf("BUSINESS")
        ),
        OLevelElectiveConfig(
            subjectKey = "OL_AGRICULTURE",
            subjectCode = "034",
            subjectName = "Agriculture",
            candidateCount = 36,
            hasPracticalInCsee = false,
            practicalLabType = null,
            enabled = true,
            studentStreams = setOf("VOCATIONAL")
        ),
        OLevelElectiveConfig(
            subjectKey = "OL_ICS",
            subjectCode = "036",
            subjectName = "Computer / ICS",
            candidateCount = 32,
            hasPracticalInCsee = true,
            practicalLabType = "COMPUTER",
            enabled = true,
            studentStreams = setOf("TECH")
        ),
        OLevelElectiveConfig(
            subjectKey = "OL_LITERATURE",
            subjectCode = "024",
            subjectName = "Literature in English",
            candidateCount = 40,
            hasPracticalInCsee = false,
            practicalLabType = null,
            enabled = true,
            studentStreams = setOf("ARTS_LANG")
        )
    )

    fun defaultRooms(): List<ExamRoom> = listOf(
        ExamRoom("room_hall", "Ukumbi Mkuu (Main Hall)", 90, isLab = false),
        ExamRoom("room_4a", "Darasa la Kidato 4A", 45, isLab = false),
        ExamRoom("room_4b", "Darasa la Kidato 4B", 45, isLab = false),
        ExamRoom("room_6a", "Darasa la Kidato 6A", 40, isLab = false),
        ExamRoom("room_6b", "Darasa la Kidato 6B", 40, isLab = false),
        ExamRoom("lab_phy", "Maabara ya Fizikia", 24, isLab = true, labType = "PHYSICS"),
        ExamRoom("lab_chem", "Maabara ya Kemia", 24, isLab = true, labType = "CHEMISTRY"),
        ExamRoom("lab_bio", "Maabara ya Baiolojia", 24, isLab = true, labType = "BIOLOGY"),
        ExamRoom("lab_ics", "Maabara ya Kompyuta (ICS)", 20, isLab = true, labType = "COMPUTER")
    )

    fun defaultInvigilators(): List<Invigilator> = listOf(
        Invigilator("inv_1", "Mwl. Juma Mwakyusa", "Hisabati", setOf("OL_MATH", "AL_ADV_MATH", "AL_BAM")),
        Invigilator("inv_2", "Mwl. Neema Mushi", "Fizikia", setOf("OL_PHYSICS", "AL_PHYSICS")),
        Invigilator("inv_3", "Mwl. Hassan Kibwana", "Kemia", setOf("OL_CHEMISTRY", "AL_CHEMISTRY")),
        Invigilator("inv_4", "Mwl. Grace Shayo", "Baiolojia", setOf("OL_BIOLOGY", "AL_BIOLOGY")),
        Invigilator("inv_5", "Mwl. Petro Nchimbi", "Jiografia", setOf("OL_GEOGRAPHY", "AL_GEOGRAPHY")),
        Invigilator("inv_6", "Mwl. Amina Said", "Historia & Uraia", setOf("OL_HISTORY", "AL_HISTORY", "OL_CIVICS", "AL_GS")),
        Invigilator("inv_7", "Mwl. Daniel Lyimo", "Kiswahili", setOf("OL_KISWAHILI", "AL_KISWAHILI")),
        Invigilator("inv_8", "Mwl. Esther Kweka", "Kiingereza", setOf("OL_ENGLISH", "AL_ENGLISH", "OL_LITERATURE")),
        Invigilator("inv_9", "Mwl. Frank Mbwambo", "Biashara & Uchumi", setOf("OL_COMMERCE", "OL_BOOKKEEPING", "AL_COMMERCE", "AL_ACCOUNTANCY", "AL_ECONOMICS")),
        Invigilator("inv_10", "Mwl. Zawadi Massawe", "Kilimo & TEHAMA", setOf("OL_AGRICULTURE", "OL_ICS"))
    )

    fun defaultInput(): SchedulerInput = SchedulerInput(
        title = "Mtihani wa Majaribio (Mock NECTA)",
        examScope = ExamScope.BOTH,
        oLevelType = OLevelExamType.CSEE,
        startDate = ExamDate(2026, 8, 10), // Jumatatu, 10 Agosti 2026
        endDate = ExamDate(2026, 8, 21),   // Ijumaa, 21 Agosti 2026 (10 working days = 20 slots)
        compressedMode = false,
        skipHolidays = true,
        oLevelCoreCandidates = 180,
        includeOLevelSciencePracticals = true,
        combinations = defaultCombinations(),
        oLevelElectives = defaultOLevelElectives(),
        rooms = defaultRooms(),
        invigilators = defaultInvigilators()
    )
}
