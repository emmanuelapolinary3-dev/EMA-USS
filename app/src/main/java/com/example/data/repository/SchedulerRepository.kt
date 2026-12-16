package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.remote.FirestoreMappers
import com.example.data.remote.FirestoreMappers.toFirestoreCreateMap
import com.example.data.remote.FirestoreMappers.toFirestoreUpdateMap
import com.example.data.remote.FirestoreMappers.toMap
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.domain.engine.NectaSchedulerEngine
import com.example.domain.engine.SchoolTimetableEngine
import com.example.domain.engine.SwapValidationResult
import com.example.domain.model.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

class SchedulerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val engine: NectaSchedulerEngine = NectaSchedulerEngine(),
    private val schoolEngine: SchoolTimetableEngine = SchoolTimetableEngine()
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun extractFirestoreException(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user changed; refusing cross-user profile write." }
            val docRef = db.collection("users").document(uid)
            val safeName = (user.displayName ?: user.email ?: "Mtumiaji")
                .trim()
                .ifBlank { "Mtumiaji" }
                .take(120)
            val safeEmail = user.email?.trim()?.takeIf { it.isNotBlank() }?.take(254)
            val safePhoto = user.photoUrl?.toString()?.trim()?.takeIf { it.isNotBlank() }?.take(500)

            val updatePayload = buildMap<String, Any> {
                put("displayName", safeName)
                if (safeEmail != null) put("email", safeEmail)
                if (safePhoto != null) put("photoUrl", safePhoto)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val createPayload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", safeName)
                if (safeEmail != null) put("email", safeEmail)
                if (safePhoto != null) put("photoUrl", safePhoto)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            upsertDocument(docRef, updatePayload, createPayload)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSavedTimetables(userId: String): Flow<List<GeneratedTimetable>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/saved_timetables"
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch for saved_timetables listener." }
            emitAll(
                db.collection("users")
                    .document(uid)
                    .collection("saved_timetables")
                    .orderBy("clientCreatedAtMillis", Query.Direction.DESCENDING)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.documents.mapNotNull { doc ->
                            runCatching { FirestoreMappers.documentToGeneratedTimetable(doc) }.getOrNull()
                        }
                    }
                    .catch { error ->
                        val firestoreError = extractFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeSchoolConfig(userId: String): Flow<SchedulerInput> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/configs/necta_profile"
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch for schoolConfig listener." }
            emitAll(
                db.collection("users")
                    .document(uid)
                    .collection("configs")
                    .document("necta_profile")
                    .snapshots()
                    .map { snapshot ->
                        if (!snapshot.exists()) {
                            DefaultSchoolData.defaultInput()
                        } else {
                            val inputMap = snapshot.get("inputData") as? Map<*, *>
                            inputMap?.let {
                                runCatching { FirestoreMappers.mapToSchedulerInput(it) }.getOrNull()
                            } ?: DefaultSchoolData.defaultInput()
                        }
                    }
                    .catch { error ->
                        val firestoreError = extractFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.GET, path)
                        }
                        throw error
                    }
            )
        }
    }

    fun observeSchoolTimetableState(userId: String): Flow<Pair<SchoolTimetableInput, GeneratedSchoolTimetable?>> {
        if (userId.isBlank()) return emptyFlow()
        val path = "users/$userId/configs/school_timetable"
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch for schoolTimetableState listener." }
            emitAll(
                db.collection("users")
                    .document(uid)
                    .collection("configs")
                    .document("school_timetable")
                    .snapshots()
                    .map { snapshot ->
                        if (!snapshot.exists()) {
                            DefaultSchoolTimetableData.defaultInput() to null
                        } else {
                            val inputMap = snapshot.get("inputData") as? Map<*, *>
                            val parsedInput = inputMap?.let {
                                runCatching { FirestoreMappers.mapToSchoolTimetableInput(it) }.getOrNull()
                            } ?: DefaultSchoolTimetableData.defaultInput()
                            val genMap = snapshot.get("generatedData") as? Map<*, *>
                            val parsedGen = genMap?.let {
                                runCatching { FirestoreMappers.mapToGeneratedSchoolTimetable(it) }.getOrNull()
                            }
                            parsedInput to parsedGen
                        }
                    }
                    .catch { error ->
                        val firestoreError = extractFirestoreException(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                            handleFirestoreError(exceptionToLog, OperationType.GET, path)
                        }
                        throw error
                    }
            )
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

    suspend fun saveSchoolConfig(input: SchedulerInput): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/configs/necta_profile"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("configs").document("necta_profile")
            docPath = docRef.path
            val inputMap = input.toMap()
            val updateMap = mapOf(
                "inputData" to inputMap,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createMap = mapOf(
                "userId" to uid,
                "configType" to "NECTA_PROFILE",
                "inputData" to inputMap,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            upsertDocument(docRef, updateMap, createMap)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveSchoolTimetableState(
        input: SchoolTimetableInput,
        generated: GeneratedSchoolTimetable?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/configs/school_timetable"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("configs").document("school_timetable")
            docPath = docRef.path
            val inputMap = input.toMap()
            val genMap = generated?.toMap()
            val updateMap = buildMap<String, Any> {
                put("inputData", inputMap)
                if (genMap != null) put("generatedData", genMap)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val createMap = buildMap<String, Any> {
                put("userId", uid)
                put("configType", "SCHOOL_TIMETABLE")
                put("inputData", inputMap)
                if (genMap != null) put("generatedData", genMap)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            upsertDocument(docRef, updateMap, createMap)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveTimetable(timetable: GeneratedTimetable): Result<Unit> {
        val safeId = timetable.id.takeIf { VALID_ID_REGEX.matches(it) } ?: UUID.randomUUID().toString()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_timetables/$safeId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("saved_timetables").document(safeId)
            docPath = docRef.path
            upsertDocument(
                docRef = docRef,
                updateMap = timetable.toFirestoreUpdateMap(),
                createMap = timetable.toFirestoreCreateMap(uid)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTimetable(id: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/saved_timetables/$id"
        return try {
            val uid = requireUserId()
            require(id.isNotBlank()) { "Timetable ID must not be blank for deletion." }
            val docRef = db.collection("users").document(uid)
                .collection("saved_timetables").document(id)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun upsertDocument(
        docRef: DocumentReference,
        updateMap: Map<String, Any>,
        createMap: Map<String, Any>
    ) {
        try {
            docRef.update(updateMap).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                docRef.set(createMap).await()
            } else {
                throw e
            }
        }
    }

    private companion object {
        val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    }
}
