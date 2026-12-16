package com.example.domain.model

object DefaultSchoolTimetableData {

    fun defaultSubjects(): List<SchoolSubjectDef> = listOf(
        SchoolSubjectDef("sub_math", "MATH", "Basic / Adv. Mathematics", 0xFF2563EB, isHeavyMorningPreferred = true),
        SchoolSubjectDef("sub_phy", "PHY", "Physics", 0xFF7C3AED, isHeavyMorningPreferred = true, requiresLabType = "PHYSICS"),
        SchoolSubjectDef("sub_chem", "CHEM", "Chemistry", 0xFF059669, isHeavyMorningPreferred = true, requiresLabType = "CHEMISTRY"),
        SchoolSubjectDef("sub_bio", "BIO", "Biology", 0xFF16A34A, isHeavyMorningPreferred = true, requiresLabType = "BIOLOGY"),
        SchoolSubjectDef("sub_eng", "ENG", "English Language", 0xFFEA580C, isHeavyMorningPreferred = false),
        SchoolSubjectDef("sub_kisw", "KISW", "Kiswahili", 0xFFD97706, isHeavyMorningPreferred = false),
        SchoolSubjectDef("sub_geo", "GEO", "Geography", 0xFF0D9488, isHeavyMorningPreferred = false),
        SchoolSubjectDef("sub_hist", "HIST", "History", 0xFFB45309, isHeavyMorningPreferred = false),
        SchoolSubjectDef("sub_civ", "CIV", "Civics / General Studies", 0xFFDB2777, isHeavyMorningPreferred = false),
        SchoolSubjectDef("sub_ics", "ICS", "Computer / ICS", 0xFF4F46E5, isHeavyMorningPreferred = false, requiresLabType = "COMPUTER"),
        SchoolSubjectDef("sub_comm", "COMM", "Commerce & Book-Keeping", 0xFF0284C7, isHeavyMorningPreferred = false)
    )

    fun defaultClasses(): List<SchoolClassDef> = listOf(
        SchoolClassDef("cls_1a", "Form 1A", "room_1a"),
        SchoolClassDef("cls_2a", "Form 2A", "room_2a"),
        SchoolClassDef("cls_3a", "Form 3A", "room_3a"),
        SchoolClassDef("cls_4a", "Form 4A", "room_4a"),
        SchoolClassDef("cls_5pcm", "Form 5 PCM", "room_5pcm"),
        SchoolClassDef("cls_6pcb", "Form 6 PCB", "room_6pcb")
    )

    fun defaultRooms(): List<ExamRoom> = listOf(
        ExamRoom("room_1a", "Darasa 1A", 45, isLab = false),
        ExamRoom("room_2a", "Darasa 2A", 45, isLab = false),
        ExamRoom("room_3a", "Darasa 3A", 45, isLab = false),
        ExamRoom("room_4a", "Darasa 4A", 45, isLab = false),
        ExamRoom("room_5pcm", "Darasa 5 PCM", 40, isLab = false),
        ExamRoom("room_6pcb", "Darasa 6 PCB", 40, isLab = false),
        ExamRoom("lab_phy", "Maabara Fizikia", 30, isLab = true, labType = "PHYSICS"),
        ExamRoom("lab_chem", "Maabara Kemia", 30, isLab = true, labType = "CHEMISTRY"),
        ExamRoom("lab_bio", "Maabara Baiolojia", 30, isLab = true, labType = "BIOLOGY"),
        ExamRoom("lab_ics", "Maabara Kompyuta", 25, isLab = true, labType = "COMPUTER")
    )

    fun defaultTeachers(): List<SchoolTeacherDef> = listOf(
        SchoolTeacherDef("tch_juma", "Mwl. Juma Mwakyusa", "J.M.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_neema", "Mwl. Neema Mushi", "N.M.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_hassan", "Mwl. Hassan Kibwana", "H.K.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_grace", "Mwl. Grace Shayo", "G.S.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_esther", "Mwl. Esther Kweka", "E.K.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_daniel", "Mwl. Daniel Lyimo", "D.L.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_petro", "Mwl. Petro Nchimbi", "P.N.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_amina", "Mwl. Amina Said", "A.S.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_zawadi", "Mwl. Zawadi Massawe", "Z.M.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_frank", "Mwl. Frank Mbwambo", "F.M.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_baraka", "Mwl. Baraka Joel", "B.J.", maxPeriodsPerDay = 6),
        SchoolTeacherDef("tch_halima", "Mwl. Halima Jafari", "H.J.", maxPeriodsPerDay = 6)
    )

    fun defaultLessons(): List<SchoolLessonSpec> = buildList {
        // O-Level Forms 1A, 2A, 3A, 4A
        val oLevelForms = listOf("cls_1a", "cls_2a", "cls_3a", "cls_4a")
        oLevelForms.forEach { cls ->
            add(SchoolLessonSpec("${cls}_math", cls, "sub_math", "tch_juma", periodsPerWeek = 6, doublePeriodsCount = 1))
            add(SchoolLessonSpec("${cls}_eng", cls, "sub_eng", "tch_esther", periodsPerWeek = 5, doublePeriodsCount = 0))
            add(SchoolLessonSpec("${cls}_kisw", cls, "sub_kisw", "tch_daniel", periodsPerWeek = 4, doublePeriodsCount = 0))
            add(SchoolLessonSpec("${cls}_phy", cls, "sub_phy", "tch_neema", periodsPerWeek = 4, doublePeriodsCount = 1))
            add(SchoolLessonSpec("${cls}_chem", cls, "sub_chem", "tch_hassan", periodsPerWeek = 4, doublePeriodsCount = 1))
            add(SchoolLessonSpec("${cls}_bio", cls, "sub_bio", "tch_grace", periodsPerWeek = 4, doublePeriodsCount = 1))
            add(SchoolLessonSpec("${cls}_geo", cls, "sub_geo", "tch_petro", periodsPerWeek = 3, doublePeriodsCount = 0))
            add(SchoolLessonSpec("${cls}_hist", cls, "sub_hist", "tch_amina", periodsPerWeek = 3, doublePeriodsCount = 0))
            add(SchoolLessonSpec("${cls}_civ", cls, "sub_civ", "tch_amina", periodsPerWeek = 2, doublePeriodsCount = 0))
            add(SchoolLessonSpec("${cls}_ics", cls, "sub_ics", "tch_zawadi", periodsPerWeek = 3, doublePeriodsCount = 1))
        }

        // Form 5 PCM (A-Level)
        add(SchoolLessonSpec("5pcm_phy", "cls_5pcm", "sub_phy", "tch_baraka", periodsPerWeek = 8, doublePeriodsCount = 2))
        add(SchoolLessonSpec("5pcm_chem", "cls_5pcm", "sub_chem", "tch_halima", periodsPerWeek = 8, doublePeriodsCount = 2))
        add(SchoolLessonSpec("5pcm_math", "cls_5pcm", "sub_math", "tch_frank", periodsPerWeek = 8, doublePeriodsCount = 2))
        add(SchoolLessonSpec("5pcm_gs", "cls_5pcm", "sub_civ", "tch_amina", periodsPerWeek = 4, doublePeriodsCount = 0))
        add(SchoolLessonSpec("5pcm_eng", "cls_5pcm", "sub_eng", "tch_esther", periodsPerWeek = 4, doublePeriodsCount = 0))

        // Form 6 PCB (A-Level)
        add(SchoolLessonSpec("6pcb_phy", "cls_6pcb", "sub_phy", "tch_baraka", periodsPerWeek = 8, doublePeriodsCount = 2))
        add(SchoolLessonSpec("6pcb_chem", "cls_6pcb", "sub_chem", "tch_halima", periodsPerWeek = 8, doublePeriodsCount = 2))
        add(SchoolLessonSpec("6pcb_bio", "cls_6pcb", "sub_bio", "tch_grace", periodsPerWeek = 8, doublePeriodsCount = 2))
        add(SchoolLessonSpec("6pcb_bam", "cls_6pcb", "sub_math", "tch_frank", periodsPerWeek = 4, doublePeriodsCount = 0))
        add(SchoolLessonSpec("6pcb_gs", "cls_6pcb", "sub_civ", "tch_petro", periodsPerWeek = 4, doublePeriodsCount = 0))
    }

    fun defaultInput(): SchoolTimetableInput = SchoolTimetableInput(
        title = "Ratiba Kuu ya Vipindi (aSc Mode)",
        bell = SchoolBellConfig(),
        classes = defaultClasses(),
        subjects = defaultSubjects(),
        teachers = defaultTeachers(),
        rooms = defaultRooms(),
        lessons = defaultLessons(),
        constraints = SchoolConstraintsConfig()
    )
}
