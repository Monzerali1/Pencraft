package com.example

import com.example.data.curriculum.CurriculumCatalog
import com.example.data.local.LocalAccountEntity
import com.example.data.local.LocalChildProfileEntity
import com.example.data.local.LocalProfileEntity
import com.example.data.local.LocalReviewCardEntity
import com.example.data.local.LocalRoomRepository
import com.example.data.local.LocalWritingEntryEntity
import com.example.data.local.PenCraftDao
import com.example.data.model.AgeTrack
import com.example.data.model.CefrLevel
import com.example.data.model.ChildProfile
import com.example.data.model.ReviewCard
import com.example.data.model.WritingEntry
import com.example.data.model.WritingMode
import com.example.domain.ReviewGrade
import com.example.domain.SpacedRepetitionEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryPenCraftDao : PenCraftDao {
    private val accounts = MutableStateFlow<List<LocalAccountEntity>>(emptyList())
    private val profiles = MutableStateFlow<Map<String, LocalProfileEntity>>(emptyMap())
    private val cards = MutableStateFlow<List<LocalReviewCardEntity>>(emptyList())
    private val entries = MutableStateFlow<List<LocalWritingEntryEntity>>(emptyList())
    private val children = MutableStateFlow<List<LocalChildProfileEntity>>(emptyList())

    override fun observeAllAccounts(): Flow<List<LocalAccountEntity>> = accounts

    override suspend fun findAccountByUsername(username: String): LocalAccountEntity? =
        accounts.value.firstOrNull { it.username.equals(username, ignoreCase = true) }

    override suspend fun findAccountById(accountId: String): LocalAccountEntity? =
        accounts.value.firstOrNull { it.accountId == accountId }

    override suspend fun upsertAccount(entity: LocalAccountEntity) {
        accounts.value = (accounts.value.filterNot { it.accountId == entity.accountId } + entity)
            .sortedBy { it.createdAtEpochMs }
    }

    override fun observeProfile(userId: String): Flow<LocalProfileEntity?> =
        profiles.map { it[userId] }

    override suspend fun getProfileOnce(userId: String): LocalProfileEntity? =
        profiles.value[userId]

    override suspend fun upsertProfile(entity: LocalProfileEntity) {
        profiles.value = profiles.value + (entity.userId to entity)
    }

    override fun observeReviewCards(userId: String): Flow<List<LocalReviewCardEntity>> =
        cards.map { list -> list.filter { it.userId == userId }.sortedBy { it.nextReviewEpochMs } }

    override suspend fun upsertReviewCard(entity: LocalReviewCardEntity) {
        cards.value = cards.value.filterNot { it.id == entity.id } + entity
    }

    override fun observeWritingEntries(userId: String): Flow<List<LocalWritingEntryEntity>> =
        entries.map { list -> list.filter { it.userId == userId }.sortedByDescending { it.updatedAtEpochMs } }

    override suspend fun upsertWritingEntry(entity: LocalWritingEntryEntity) {
        entries.value = entries.value.filterNot { it.id == entity.id } + entity
    }

    override fun observeChildProfiles(userId: String): Flow<List<LocalChildProfileEntity>> =
        children.map { list -> list.filter { it.userId == userId } }

    override suspend fun upsertChildProfile(entity: LocalChildProfileEntity) {
        children.value = children.value.filterNot { it.id == entity.id } + entity
    }
}

class PenCraftDomainAndCurriculumTest {

    @Test
    fun `curriculum catalog covers Pre-A1 through C2 with valid drills and all 26 kids letters`() {
        assertEquals(12, CurriculumCatalog.placementQuestions.size)
        CurriculumCatalog.placementQuestions.forEach { q ->
            assertTrue("Placement ${q.id} option bounds", q.correctIndex in q.options.indices)
            assertTrue(q.promptAr.isNotBlank() && q.promptEn.isNotBlank())
            assertTrue(q.explanationAr.isNotBlank() && q.explanationEn.isNotBlank())
        }

        assertEquals(28, CurriculumCatalog.spellingUnits.size)
        assertEquals(CefrLevel.entries.toSet(), CurriculumCatalog.spellingUnits.map { it.cefrLevel }.toSet())
        CurriculumCatalog.spellingUnits.forEach { s ->
            assertTrue(s.word.isNotBlank() && s.phoneticBreakdown.isNotBlank() && s.meaningAr.isNotBlank())
        }

        assertEquals(16, CurriculumCatalog.grammarUnits.size)
        CurriculumCatalog.grammarUnits.forEach { g ->
            assertTrue("Grammar ${g.id} option bounds", g.correctOption in g.drillOptions.indices)
            assertTrue(g.exampleEn.isNotBlank())
        }

        assertEquals(12, CurriculumCatalog.collocationUnits.size)
        CurriculumCatalog.collocationUnits.forEach { c ->
            assertTrue("Collocation ${c.id} option bounds", c.correctOption in c.quizOptions.indices)
        }

        assertEquals(6, CurriculumCatalog.modelComparisons.size)
        assertEquals(26, CurriculumCatalog.kidsPhonicsDeck.size)
        assertEquals(('A'..'Z').toList(), CurriculumCatalog.kidsPhonicsDeck.map { it.letter })

        WritingMode.entries.forEach { mode ->
            assertNotNull("Missing writing prompt for $mode", CurriculumCatalog.writingPromptsByMode[mode])
        }
    }

    @Test
    fun `spaced repetition FSRS engine enforces scientific intervals and 85 percent mastery`() {
        val base = ReviewCard(term = "conscientious", easeFactor = 2.5, intervalDays = 0L, repetitions = 0L, lapses = 0L)
        val now = 1_700_000_000_000L

        val g1 = SpacedRepetitionEngine.scheduleNext(base, ReviewGrade.GOOD, now)
        assertEquals(1L, g1.intervalDays)
        assertEquals(1L, g1.repetitions)
        assertFalse(g1.weak)

        val g2 = SpacedRepetitionEngine.scheduleNext(g1, ReviewGrade.GOOD, now)
        assertEquals(6L, g2.intervalDays)
        assertEquals(2L, g2.repetitions)

        val hard2 = SpacedRepetitionEngine.scheduleNext(g1, ReviewGrade.HARD, now)
        assertEquals(3L, hard2.intervalDays)
        assertTrue(hard2.weak)

        val easy1 = SpacedRepetitionEngine.scheduleNext(base, ReviewGrade.EASY, now)
        assertEquals(4L, easy1.intervalDays)
        assertFalse(easy1.weak)

        val lapse = SpacedRepetitionEngine.scheduleNext(g2, ReviewGrade.AGAIN, now)
        assertEquals(0L, lapse.intervalDays)
        assertEquals(0L, lapse.repetitions)
        assertEquals(1L, lapse.lapses)
        assertTrue(lapse.weak)
        assertFalse(SpacedRepetitionEngine.isDue(lapse, now + 1000L))
        assertTrue(SpacedRepetitionEngine.isDue(lapse, now + 11 * 60_000L))

        assertFalse(SpacedRepetitionEngine.meetsMasteryThreshold(84))
        assertTrue(SpacedRepetitionEngine.meetsMasteryThreshold(85))
        assertEquals(CefrLevel.PRE_A1, SpacedRepetitionEngine.estimateCefrLevel(0))
        assertEquals(CefrLevel.C2, SpacedRepetitionEngine.estimateCefrLevel(100))
    }

    @Test
    fun `3-step account registration direct DB login and multi-account data isolation`() = runBlocking {
        val dao = InMemoryPenCraftDao()
        val authRepo = LocalRoomRepository(dao, "local_user")

        val omar = authRepo.registerAccount("omar_pro", "Omar", AgeTrack.ADULT_PRO, CefrLevel.B2, 15).getOrThrow()
        val sara = authRepo.registerAccount("sara_12", "Sara", AgeTrack.TEENS_10_14, CefrLevel.A2, 10).getOrThrow()

        // Direct DB login without verification
        val loggedIn = authRepo.loginByUsername("OMAR_PRO").getOrThrow()
        assertEquals(omar.accountId, loggedIn.accountId)
        assertTrue(authRepo.loginByUsername("nonexistent").isFailure)

        val omarRepo = LocalRoomRepository(dao, omar.accountId)
        val saraRepo = LocalRoomRepository(dao, sara.accountId)

        omarRepo.upsertReviewCard(ReviewCard(term = "ubiquitous", meaningAr = "منتشر")).getOrThrow()
        omarRepo.saveWritingEntry(WritingEntry(title = "Task 2", mode = WritingMode.IELTS_TASK2.name, draftText = "Draft.")).getOrThrow()
        omarRepo.recordLessonMastery("sp_b2_accommodate", 92, 20L, emptyList()).getOrThrow()

        saraRepo.saveChildProfile(ChildProfile(nickname = "Lina", ageYears = 5L, stars = 6L)).getOrThrow()

        assertEquals(1, omarRepo.observeReviewCards(omar.accountId).first().size)
        assertEquals(0, saraRepo.observeReviewCards(sara.accountId).first().size)
        assertEquals(1, omarRepo.observeWritingEntries(omar.accountId).first().size)
        assertEquals(0, saraRepo.observeWritingEntries(sara.accountId).first().size)
        assertEquals(1, saraRepo.observeChildProfiles(sara.accountId).first().size)
        assertEquals(0, omarRepo.observeChildProfiles(omar.accountId).first().size)

        val omarProfile = omarRepo.observeUserProfile(omar.accountId).first()!!
        assertEquals(20L, omarProfile.xp)
        assertEquals(92L, omarProfile.masteryScore)
        assertTrue("sp_b2_accommodate" in omarProfile.completedLessonIds)
    }
}
