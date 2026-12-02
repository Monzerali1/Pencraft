package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.PenCraftDataSource
import com.example.data.model.AgeTrack
import com.example.data.model.CefrLevel
import com.example.data.model.ChildProfile
import com.example.data.model.ReviewCard
import com.example.data.model.UserProfile
import com.example.data.model.WritingEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

@Entity(tableName = "local_accounts")
data class LocalAccountEntity(
    @PrimaryKey val accountId: String,
    val username: String,
    val displayName: String,
    val ageTrack: String,
    val cefrLevel: String,
    val dailyGoalMinutes: Long,
    val createdAtEpochMs: Long
)

@Entity(tableName = "local_profile")
data class LocalProfileEntity(
    @PrimaryKey val userId: String,
    val displayName: String,
    val ageTrack: String,
    val cefrLevel: String,
    val masteryScore: Long,
    val xp: Long,
    val streakDays: Long,
    val dailyGoalMinutes: Long,
    val parentalConsentGranted: Boolean,
    val placementCompleted: Boolean,
    val completedLessonIdsCsv: String
)

@Entity(tableName = "local_review_cards")
data class LocalReviewCardEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val term: String,
    val phoneticBreakdown: String,
    val meaningAr: String,
    val exampleSentence: String,
    val sourceSkill: String,
    val cefrLevel: String,
    val easeFactor: Double,
    val intervalDays: Long,
    val repetitions: Long,
    val lapses: Long,
    val weak: Boolean,
    val nextReviewEpochMs: Long
)

@Entity(tableName = "local_writing_entries")
data class LocalWritingEntryEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val mode: String,
    val planNotes: String,
    val draftText: String,
    val aiSummary: String,
    val estimatedBand: String,
    val spellingScore: Long,
    val grammarScore: Long,
    val cohesionScore: Long,
    val wordCount: Long,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "local_child_profiles")
data class LocalChildProfileEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val nickname: String,
    val ageYears: Long,
    val stars: Long,
    val masteredLettersCsv: String,
    val sessionLimitMinutes: Long
)

@Dao
interface PenCraftDao {
    @Query("SELECT * FROM local_accounts ORDER BY createdAtEpochMs ASC")
    fun observeAllAccounts(): Flow<List<LocalAccountEntity>>

    @Query("SELECT * FROM local_accounts WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findAccountByUsername(username: String): LocalAccountEntity?

    @Query("SELECT * FROM local_accounts WHERE accountId = :accountId LIMIT 1")
    suspend fun findAccountById(accountId: String): LocalAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(entity: LocalAccountEntity)

    @Query("SELECT * FROM local_profile WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<LocalProfileEntity?>

    @Query("SELECT * FROM local_profile WHERE userId = :userId LIMIT 1")
    suspend fun getProfileOnce(userId: String): LocalProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(entity: LocalProfileEntity)

    @Query("SELECT * FROM local_review_cards WHERE userId = :userId ORDER BY nextReviewEpochMs ASC")
    fun observeReviewCards(userId: String): Flow<List<LocalReviewCardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReviewCard(entity: LocalReviewCardEntity)

    @Query("SELECT * FROM local_writing_entries WHERE userId = :userId ORDER BY updatedAtEpochMs DESC")
    fun observeWritingEntries(userId: String): Flow<List<LocalWritingEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWritingEntry(entity: LocalWritingEntryEntity)

    @Query("SELECT * FROM local_child_profiles WHERE userId = :userId")
    fun observeChildProfiles(userId: String): Flow<List<LocalChildProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChildProfile(entity: LocalChildProfileEntity)
}

@Database(
    entities = [
        LocalAccountEntity::class,
        LocalProfileEntity::class,
        LocalReviewCardEntity::class,
        LocalWritingEntryEntity::class,
        LocalChildProfileEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PenCraftDatabase : RoomDatabase() {
    abstract fun penCraftDao(): PenCraftDao

    companion object {
        @Volatile
        private var INSTANCE: PenCraftDatabase? = null

        fun getInstance(context: Context): PenCraftDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PenCraftDatabase::class.java,
                    "pencraft_local.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class LocalRoomRepository(
    private val dao: PenCraftDao,
    private val activeUserId: String = "local_user"
) : PenCraftDataSource {
    constructor(context: Context, activeUserId: String = "local_user") : this(
        PenCraftDatabase.getInstance(context).penCraftDao(),
        activeUserId
    )

    fun observeAccounts(): Flow<List<LocalAccountEntity>> = dao.observeAllAccounts()

    suspend fun loginByUsername(username: String): Result<LocalAccountEntity> = runCatching {
        val clean = username.trim()
        require(clean.isNotEmpty()) { "Username cannot be empty" }
        dao.findAccountByUsername(clean)
            ?: throw NoSuchElementException("Account '$clean' is not registered yet.")
    }

    suspend fun registerAccount(
        username: String,
        displayName: String,
        ageTrack: AgeTrack,
        cefrLevel: CefrLevel,
        dailyGoalMinutes: Int
    ): Result<LocalAccountEntity> = runCatching {
        val cleanUser = username.trim().lowercase().replace(Regex("[^a-z0-9_\\-\\u0600-\\u06FF]"), "")
        require(cleanUser.length >= 2) { "Username must be at least 2 characters" }
        val existing = dao.findAccountByUsername(cleanUser)
        if (existing != null) {
            return@runCatching existing
        }
        val safeName = displayName.trim().ifBlank { username.trim() }.take(80)
        val accountId = "acc_${cleanUser.take(32)}_${UUID.randomUUID().toString().take(6)}"
        val entity = LocalAccountEntity(
            accountId = accountId,
            username = cleanUser,
            displayName = safeName,
            ageTrack = ageTrack.name,
            cefrLevel = cefrLevel.name,
            dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 120).toLong(),
            createdAtEpochMs = System.currentTimeMillis()
        )
        dao.upsertAccount(entity)
        dao.upsertProfile(
            LocalProfileEntity(
                userId = accountId,
                displayName = safeName,
                ageTrack = ageTrack.name,
                cefrLevel = cefrLevel.name,
                masteryScore = 0L,
                xp = 0L,
                streakDays = 1L,
                dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 120).toLong(),
                parentalConsentGranted = ageTrack == AgeTrack.KIDS_3_9,
                placementCompleted = false,
                completedLessonIdsCsv = ""
            )
        )
        entity
    }

    override fun observeUserProfile(userId: String): Flow<UserProfile?> {
        return dao.observeProfile(userId).map { entity ->
            entity?.let {
                UserProfile(
                    id = it.userId,
                    userId = it.userId,
                    displayName = it.displayName,
                    ageTrack = it.ageTrack,
                    cefrLevel = it.cefrLevel,
                    masteryScore = it.masteryScore,
                    xp = it.xp,
                    streakDays = it.streakDays,
                    dailyGoalMinutes = it.dailyGoalMinutes,
                    parentalConsentGranted = it.parentalConsentGranted,
                    placementCompleted = it.placementCompleted,
                    completedLessonIds = it.completedLessonIdsCsv.split(",").filter { s -> s.isNotBlank() }
                )
            }
        }
    }

    override fun observeReviewCards(userId: String): Flow<List<ReviewCard>> {
        return dao.observeReviewCards(userId).map { list ->
            list.map {
                ReviewCard(
                    id = it.id,
                    userId = it.userId,
                    term = it.term,
                    phoneticBreakdown = it.phoneticBreakdown,
                    meaningAr = it.meaningAr,
                    exampleSentence = it.exampleSentence,
                    sourceSkill = it.sourceSkill,
                    cefrLevel = it.cefrLevel,
                    easeFactor = it.easeFactor,
                    intervalDays = it.intervalDays,
                    repetitions = it.repetitions,
                    lapses = it.lapses,
                    weak = it.weak,
                    nextReviewEpochMs = it.nextReviewEpochMs
                )
            }
        }
    }

    override fun observeWritingEntries(userId: String): Flow<List<WritingEntry>> {
        return dao.observeWritingEntries(userId).map { list ->
            list.map {
                WritingEntry(
                    id = it.id,
                    userId = it.userId,
                    title = it.title,
                    mode = it.mode,
                    planNotes = it.planNotes,
                    draftText = it.draftText,
                    aiSummary = it.aiSummary,
                    estimatedBand = it.estimatedBand,
                    spellingScore = it.spellingScore,
                    grammarScore = it.grammarScore,
                    cohesionScore = it.cohesionScore,
                    wordCount = it.wordCount
                )
            }
        }
    }

    override fun observeChildProfiles(userId: String): Flow<List<ChildProfile>> {
        return dao.observeChildProfiles(userId).map { list ->
            list.map {
                ChildProfile(
                    id = it.id,
                    userId = it.userId,
                    nickname = it.nickname,
                    ageYears = it.ageYears,
                    stars = it.stars,
                    masteredLetters = it.masteredLettersCsv.split(",").filter { s -> s.isNotBlank() },
                    sessionLimitMinutes = it.sessionLimitMinutes
                )
            }
        }
    }

    override suspend fun ensureUserProfile(
        displayName: String,
        ageTrack: AgeTrack,
        cefrLevel: CefrLevel,
        parentalConsentGranted: Boolean,
        placementCompleted: Boolean,
        dailyGoalMinutes: Int
    ): Result<Unit> = runCatching {
        val existing = dao.getProfileOnce(activeUserId)
        val safeName = displayName.trim().ifBlank { "PenCraft Learner" }.take(80)
        if (dao.findAccountById(activeUserId) == null) {
            dao.upsertAccount(
                LocalAccountEntity(
                    accountId = activeUserId,
                    username = activeUserId,
                    displayName = safeName,
                    ageTrack = ageTrack.name,
                    cefrLevel = cefrLevel.name,
                    dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 120).toLong(),
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        val updated = if (existing == null) {
            LocalProfileEntity(
                userId = activeUserId,
                displayName = safeName,
                ageTrack = ageTrack.name,
                cefrLevel = cefrLevel.name,
                masteryScore = 0L,
                xp = 0L,
                streakDays = 1L,
                dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 120).toLong(),
                parentalConsentGranted = parentalConsentGranted,
                placementCompleted = placementCompleted,
                completedLessonIdsCsv = ""
            )
        } else {
            existing.copy(
                displayName = displayName.trim().ifBlank { existing.displayName }.take(80),
                ageTrack = ageTrack.name,
                cefrLevel = cefrLevel.name,
                dailyGoalMinutes = dailyGoalMinutes.coerceIn(5, 120).toLong(),
                parentalConsentGranted = parentalConsentGranted,
                placementCompleted = placementCompleted
            )
        }
        dao.upsertProfile(updated)
    }

    override suspend fun recordLessonMastery(
        lessonId: String,
        scorePercent: Int,
        earnedXp: Long,
        currentCompleted: List<String>
    ): Result<Unit> = runCatching {
        val existing = dao.getProfileOnce(activeUserId) ?: LocalProfileEntity(
            userId = activeUserId,
            displayName = "PenCraft Learner",
            ageTrack = AgeTrack.ADULT_PRO.name,
            cefrLevel = CefrLevel.A1.name,
            masteryScore = 0L,
            xp = 0L,
            streakDays = 1L,
            dailyGoalMinutes = 15L,
            parentalConsentGranted = false,
            placementCompleted = false,
            completedLessonIdsCsv = ""
        )
        val mergedLessons = (currentCompleted + lessonId).distinct().take(200)
        dao.upsertProfile(
            existing.copy(
                masteryScore = scorePercent.coerceIn(0, 100).toLong(),
                xp = existing.xp + earnedXp.coerceAtLeast(0L),
                completedLessonIdsCsv = mergedLessons.joinToString(",")
            )
        )
    }

    override suspend fun upsertReviewCard(card: ReviewCard): Result<Unit> = runCatching {
        val termKey = card.term.lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(48)
            .ifBlank { UUID.randomUUID().toString() }
        val id = card.id.ifBlank { "${activeUserId}_$termKey" }
        dao.upsertReviewCard(
            LocalReviewCardEntity(
                id = id,
                userId = activeUserId,
                term = card.term.trim().take(120).ifBlank { "word" },
                phoneticBreakdown = card.phoneticBreakdown.take(160),
                meaningAr = card.meaningAr.take(200),
                exampleSentence = card.exampleSentence.take(300),
                sourceSkill = card.sourceSkill,
                cefrLevel = card.cefrLevel,
                easeFactor = card.easeFactor.coerceIn(1.3, 4.0),
                intervalDays = card.intervalDays.coerceIn(0L, 3650L),
                repetitions = card.repetitions.coerceIn(0L, 1000L),
                lapses = card.lapses.coerceIn(0L, 1000L),
                weak = card.weak,
                nextReviewEpochMs = card.nextReviewEpochMs.coerceAtLeast(0L)
            )
        )
    }

    override suspend fun saveWritingEntry(entry: WritingEntry): Result<Unit> = runCatching {
        val id = entry.id.ifBlank { UUID.randomUUID().toString() }
        dao.upsertWritingEntry(
            LocalWritingEntryEntity(
                id = id,
                userId = activeUserId,
                title = entry.title.trim().take(120).ifBlank { "Untitled Draft" },
                mode = entry.mode,
                planNotes = entry.planNotes.take(2000),
                draftText = entry.draftText.take(8000),
                aiSummary = entry.aiSummary.take(4000),
                estimatedBand = entry.estimatedBand.take(40),
                spellingScore = entry.spellingScore.coerceIn(0L, 100L),
                grammarScore = entry.grammarScore.coerceIn(0L, 100L),
                cohesionScore = entry.cohesionScore.coerceIn(0L, 100L),
                wordCount = entry.wordCount.coerceIn(0L, 5000L),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    override suspend fun saveChildProfile(child: ChildProfile): Result<Unit> = runCatching {
        val id = child.id.ifBlank { UUID.randomUUID().toString() }
        dao.upsertChildProfile(
            LocalChildProfileEntity(
                id = id,
                userId = activeUserId,
                nickname = child.nickname.trim().take(40).ifBlank { "Hero" },
                ageYears = child.ageYears.coerceIn(3L, 9L),
                stars = child.stars.coerceIn(0L, 100000L),
                masteredLettersCsv = child.masteredLetters.distinct().take(50).joinToString(","),
                sessionLimitMinutes = child.sessionLimitMinutes.coerceIn(5L, 30L)
            )
        )
    }
}
