package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.PenCraftDataSource
import com.example.data.model.AgeTrack
import com.example.data.model.CefrLevel
import com.example.data.model.ChildProfile
import com.example.data.model.ReviewCard
import com.example.data.model.SkillSource
import com.example.data.model.UserProfile
import com.example.data.model.WritingEntry
import com.example.data.model.WritingMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PenCraftRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : PenCraftDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeReviewCards(userId: String): Flow<List<ReviewCard>> = flow {
        val path = "users/$userId/review_cards"
        emitAll(
            db.collection("users").document(userId).collection("review_cards")
                .orderBy("nextReviewEpochMs", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ReviewCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeWritingEntries(userId: String): Flow<List<WritingEntry>> = flow {
        val path = "users/$userId/writing_entries"
        emitAll(
            db.collection("users").document(userId).collection("writing_entries")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WritingEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeChildProfiles(userId: String): Flow<List<ChildProfile>> = flow {
        val path = "users/$userId/child_profiles"
        emitAll(
            db.collection("users").document(userId).collection("child_profiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChildProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureUserProfile(
        displayName: String,
        ageTrack: AgeTrack,
        cefrLevel: CefrLevel,
        parentalConsentGranted: Boolean,
        placementCompleted: Boolean,
        dailyGoalMinutes: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "PenCraft Learner" }.take(80)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "ageTrack" to ageTrack.name,
                    "cefrLevel" to cefrLevel.name,
                    "masteryScore" to 0L,
                    "xp" to 0L,
                    "streakDays" to 1L,
                    "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5, 120).toLong(),
                    "parentalConsentGranted" to parentalConsentGranted,
                    "placementCompleted" to placementCompleted,
                    "completedLessonIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "ageTrack" to ageTrack.name,
                        "cefrLevel" to cefrLevel.name,
                        "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5, 120).toLong(),
                        "parentalConsentGranted" to parentalConsentGranted,
                        "placementCompleted" to placementCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun recordLessonMastery(
        lessonId: String,
        scorePercent: Int,
        earnedXp: Long,
        currentCompleted: List<String>
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid"
        return try {
            requireUserId()
            val updatedLessons = (currentCompleted + lessonId).distinct().take(200)
            db.collection("users").document(uid).update(
                mapOf(
                    "masteryScore" to scorePercent.coerceIn(0, 100).toLong(),
                    "xp" to FieldValue.increment(earnedXp.coerceAtLeast(0L)),
                    "completedLessonIds" to updatedLessons,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun upsertReviewCard(card: ReviewCard): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeDocId = card.id.ifBlank {
            card.term.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(64).ifBlank { "card_${System.currentTimeMillis()}" }
        }
        val docPath = "users/$uid/review_cards/$safeDocId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(uid).collection("review_cards").document(safeDocId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "term" to card.term.trim().take(120).ifBlank { "word" },
                    "phoneticBreakdown" to card.phoneticBreakdown.take(160),
                    "meaningAr" to card.meaningAr.take(200),
                    "exampleSentence" to card.exampleSentence.take(300),
                    "sourceSkill" to SkillSource.fromRaw(card.sourceSkill).name,
                    "cefrLevel" to CefrLevel.fromRaw(card.cefrLevel).name,
                    "easeFactor" to card.easeFactor.coerceIn(1.3, 4.0),
                    "intervalDays" to card.intervalDays.coerceIn(0L, 3650L),
                    "repetitions" to card.repetitions.coerceIn(0L, 1000L),
                    "lapses" to card.lapses.coerceIn(0L, 1000L),
                    "weak" to card.weak,
                    "nextReviewEpochMs" to card.nextReviewEpochMs.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "phoneticBreakdown" to card.phoneticBreakdown.take(160),
                        "meaningAr" to card.meaningAr.take(200),
                        "exampleSentence" to card.exampleSentence.take(300),
                        "easeFactor" to card.easeFactor.coerceIn(1.3, 4.0),
                        "intervalDays" to card.intervalDays.coerceIn(0L, 3650L),
                        "repetitions" to card.repetitions.coerceIn(0L, 1000L),
                        "lapses" to card.lapses.coerceIn(0L, 1000L),
                        "weak" to card.weak,
                        "nextReviewEpochMs" to card.nextReviewEpochMs.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveWritingEntry(entry: WritingEntry): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        var docPath = "users/$uid/writing_entries"
        return try {
            requireUserId()
            val col = db.collection("users").document(uid).collection("writing_entries")
            val isNew = entry.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(entry.id)
            docPath = docRef.path
            val safeTitle = entry.title.trim().take(120).ifBlank { "Untitled Draft" }
            val safeMode = WritingMode.fromRaw(entry.mode).name
            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "mode" to safeMode,
                    "planNotes" to entry.planNotes.take(2000),
                    "draftText" to entry.draftText.take(8000),
                    "aiSummary" to entry.aiSummary.take(4000),
                    "estimatedBand" to entry.estimatedBand.take(40),
                    "spellingScore" to entry.spellingScore.coerceIn(0L, 100L),
                    "grammarScore" to entry.grammarScore.coerceIn(0L, 100L),
                    "cohesionScore" to entry.cohesionScore.coerceIn(0L, 100L),
                    "wordCount" to entry.wordCount.coerceIn(0L, 5000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "mode" to safeMode,
                        "planNotes" to entry.planNotes.take(2000),
                        "draftText" to entry.draftText.take(8000),
                        "aiSummary" to entry.aiSummary.take(4000),
                        "estimatedBand" to entry.estimatedBand.take(40),
                        "spellingScore" to entry.spellingScore.coerceIn(0L, 100L),
                        "grammarScore" to entry.grammarScore.coerceIn(0L, 100L),
                        "cohesionScore" to entry.cohesionScore.coerceIn(0L, 100L),
                        "wordCount" to entry.wordCount.coerceIn(0L, 5000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveChildProfile(child: ChildProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        var docPath = "users/$uid/child_profiles"
        return try {
            requireUserId()
            val col = db.collection("users").document(uid).collection("child_profiles")
            val isNew = child.id.isBlank()
            val docRef = if (isNew) col.document() else col.document(child.id)
            docPath = docRef.path
            val safeNickname = child.nickname.trim().take(40).ifBlank { "Little Writer" }
            val safeAge = child.ageYears.coerceIn(3L, 9L)
            val safeLimit = child.sessionLimitMinutes.coerceIn(5L, 30L)
            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "nickname" to safeNickname,
                    "ageYears" to safeAge,
                    "stars" to child.stars.coerceIn(0L, 100000L),
                    "masteredLetters" to child.masteredLetters.distinct().take(50),
                    "sessionLimitMinutes" to safeLimit,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "nickname" to safeNickname,
                        "ageYears" to safeAge,
                        "stars" to child.stars.coerceIn(0L, 100000L),
                        "masteredLetters" to child.masteredLetters.distinct().take(50),
                        "sessionLimitMinutes" to safeLimit,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
