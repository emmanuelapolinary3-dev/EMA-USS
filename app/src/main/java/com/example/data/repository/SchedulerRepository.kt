package com.example.data.repository

import com.example.data.local.SavedTimetableEntity
import com.example.data.local.SchoolProfileEntity
import com.example.data.local.SchoolTimetableStateEntity
import com.example.data.local.TimetableDao
import com.example.domain.engine.NectaSchedulerEngine
import com.example.domain.engine.SchoolTimetableEngine
import com.example.domain.engine.SwapValidationResult
import com.example.domain.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SchedulerRepository(
    private val dao: TimetableDao,
    private val engine: NectaSchedulerEngine = NectaSchedulerEngine(),
    private val schoolEngine: SchoolTimetableEngine = SchoolTimetableEngine()
) {
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val timetableAdapter = moshi.adapter(GeneratedTimetable::class.java)
    private val inputAdapter = moshi.adapter(SchedulerInput::class.java)
    private val schoolInputAdapter = moshi.adapter(SchoolTimetableInput::class.java)
    private val schoolTimetableAdapter = moshi.adapter(GeneratedSchoolTimetable::class.java)

    val savedTimetables: Flow<List<GeneratedTimetable>> = dao.observeSavedTimetables()
        .map { entities ->
            entities.mapNotNull { entity ->
                runCatching { timetableAdapter.fromJson(entity.timetableJson) }.getOrNull()
            }
        }

    val schoolConfig: Flow<SchedulerInput> = dao.observeSchoolProfile()
        .map { entity ->
            if (entity == null) {
                DefaultSchoolData.defaultInput()
            } else {
                runCatching { inputAdapter.fromJson(entity.configJson) }.getOrNull()
                    ?: DefaultSchoolData.defaultInput()
            }
        }

    val schoolTimetableState: Flow<Pair<SchoolTimetableInput, GeneratedSchoolTimetable?>> =
        dao.observeSchoolTimetableState()
            .map { entity ->
                if (entity == null) {
                    val def = DefaultSchoolTimetableData.defaultInput()
                    def to null
                } else {
                    val parsedInput = runCatching { schoolInputAdapter.fromJson(entity.inputJson) }
                        .getOrNull() ?: DefaultSchoolTimetableData.defaultInput()
                    val parsedGen = entity.generatedJson?.let { json ->
                        runCatching { schoolTimetableAdapter.fromJson(json) }.getOrNull()
                    }
                    parsedInput to parsedGen
                }
            }

    suspend fun generateTimetable(input: SchedulerInput): GeneratedTimetable =
        withContext(Dispatchers.Default) {
            engine.generate(input)
        }

    suspend fun generateSchoolTimetable(input: SchoolTimetableInput): GeneratedSchoolTimetable =
        withContext(Dispatchers.Default) {
            schoolEngine.generate(input)
        }

    fun validateSchoolMove(
        timetable: GeneratedSchoolTimetable,
        card: PlacedLessonCard,
        targetDay: Int,
        targetPeriod: Int,
        teachers: List<SchoolTeacherDef>
    ): SwapValidationResult = schoolEngine.validateMoveOrSwap(timetable, card, targetDay, targetPeriod, teachers)

    fun applySchoolMove(
        timetable: GeneratedSchoolTimetable,
        card: PlacedLessonCard,
        targetDay: Int,
        targetPeriod: Int
    ): GeneratedSchoolTimetable = schoolEngine.applyMoveOrSwap(timetable, card, targetDay, targetPeriod)

    suspend fun saveSchoolConfig(input: SchedulerInput) = withContext(Dispatchers.IO) {
        val json = inputAdapter.toJson(input)
        dao.upsertSchoolProfile(
            SchoolProfileEntity(
                id = 1,
                configJson = json,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveSchoolTimetableState(
        input: SchoolTimetableInput,
        generated: GeneratedSchoolTimetable?
    ) = withContext(Dispatchers.IO) {
        dao.upsertSchoolTimetableState(
            SchoolTimetableStateEntity(
                id = 1,
                inputJson = schoolInputAdapter.toJson(input),
                generatedJson = generated?.let { schoolTimetableAdapter.toJson(it) },
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveTimetable(timetable: GeneratedTimetable) = withContext(Dispatchers.IO) {
        val json = timetableAdapter.toJson(timetable)
        dao.insertTimetable(
            SavedTimetableEntity(
                id = timetable.id,
                title = timetable.title,
                examScopeName = timetable.examScope.name,
                oLevelTypeCode = timetable.oLevelType.code,
                startDateIso = timetable.startDate.isoString(),
                endDateIso = timetable.endDate.isoString(),
                workingDaysCount = timetable.workingDaysCount,
                totalScheduledPapers = timetable.totalScheduledPapers,
                compressedMode = timetable.compressedMode,
                createdAtMillis = timetable.createdAtMillis,
                timetableJson = json
            )
        )
    }

    suspend fun deleteTimetable(id: String) = withContext(Dispatchers.IO) {
        dao.deleteTimetableById(id)
    }
}
