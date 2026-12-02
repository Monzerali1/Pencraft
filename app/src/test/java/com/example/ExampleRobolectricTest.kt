package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.curriculum.CurriculumCatalog
import com.example.data.local.LocalRoomRepository
import com.example.data.local.PenCraftDatabase
import com.example.data.model.AgeTrack
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChildProfile
import com.example.data.model.ReviewCard
import com.example.data.model.WritingEntry
import com.example.data.model.WritingMode
import com.example.domain.ReviewGrade
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.AccountCenterScreen
import com.example.ui.theme.PenCraftTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: PenCraftDatabase

    @Before
    fun setupDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PenCraftDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDownDb() {
        db.close()
    }

    @Test
    fun `app_name matches PenCraft branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PenCraft", context.getString(R.string.app_name))
    }

    @Test
    fun `curriculum catalog covers full Pre-A1 to C2 mastery without invalid indices`() {
        assertEquals(12, CurriculumCatalog.placementQuestions.size)
        CurriculumCatalog.placementQuestions.forEach { q ->
            assertTrue("Question ${q.id} options invalid", q.correctIndex in q.options.indices)
        }

        assertEquals(28, CurriculumCatalog.spellingUnits.size)
        val coveredCefr = CurriculumCatalog.spellingUnits.map { it.cefrLevel }.toSet()
        assertEquals(CefrLevel.entries.toSet(), coveredCefr)

        assertEquals(16, CurriculumCatalog.grammarUnits.size)
        CurriculumCatalog.grammarUnits.forEach { g ->
            assertTrue("Grammar ${g.id} option invalid", g.correctOption in g.drillOptions.indices)
        }

        assertEquals(12, CurriculumCatalog.collocationUnits.size)
        CurriculumCatalog.collocationUnits.forEach { c ->
            assertTrue("Collocation ${c.id} option invalid", c.correctOption in c.quizOptions.indices)
        }

        assertEquals(6, CurriculumCatalog.modelComparisons.size)
        assertEquals(26, CurriculumCatalog.kidsPhonicsDeck.size)
        assertEquals(('A'..'Z').toList(), CurriculumCatalog.kidsPhonicsDeck.map { it.letter })

        WritingMode.entries.forEach { mode ->
            assertNotNull("Missing prompt for $mode", CurriculumCatalog.writingPromptsByMode[mode])
        }
    }

    @Test
    fun `spaced repetition FSRS scheduler differentiates grades and mastery gate`() {
        val baseCard = ReviewCard(term = "accommodate", easeFactor = 2.5, intervalDays = 0L, repetitions = 0L, lapses = 0L)
        val now = 1_700_000_000_000L

        val good1 = SpacedRepetitionEngine.scheduleNext(baseCard, ReviewGrade.GOOD, now)
        assertEquals(1L, good1.intervalDays)
        assertEquals(1L, good1.repetitions)
        assertFalse(good1.weak)

        val good2 = SpacedRepetitionEngine.scheduleNext(good1, ReviewGrade.GOOD, now)
        assertEquals(6L, good2.intervalDays)
        assertEquals(2L, good2.repetitions)

        val hard2 = SpacedRepetitionEngine.scheduleNext(good1, ReviewGrade.HARD, now)
        assertEquals(3L, hard2.intervalDays)
        assertTrue(hard2.weak)

        val again = SpacedRepetitionEngine.scheduleNext(good2, ReviewGrade.AGAIN, now)
        assertEquals(0L, again.intervalDays)
        assertEquals(0L, again.repetitions)
        assertEquals(1L, again.lapses)
        assertTrue(again.weak)

        assertFalse(SpacedRepetitionEngine.meetsMasteryThreshold(84))
        assertTrue(SpacedRepetitionEngine.meetsMasteryThreshold(85))

        assertEquals(CefrLevel.PRE_A1, SpacedRepetitionEngine.estimateCefrLevel(10))
        assertEquals(CefrLevel.C2, SpacedRepetitionEngine.estimateCefrLevel(95))
    }

    @Test
    fun `multi-account Room registration login and per-account isolation works without verification`() = runBlocking {
        val dao = db.penCraftDao()
        val authRepo = LocalRoomRepository(dao, "local_user")

        val omarAcc = authRepo.registerAccount("omar_1", "Omar", AgeTrack.ADULT_PRO, CefrLevel.B2, 15).getOrThrow()
        val saraAcc = authRepo.registerAccount("sara_kids", "Sara", AgeTrack.TEENS_10_14, CefrLevel.A2, 10).getOrThrow()

        // Case-insensitive DB login with zero verification
        val loggedIn = authRepo.loginByUsername("OMAR_1").getOrThrow()
        assertEquals(omarAcc.accountId, loggedIn.accountId)
        assertTrue(authRepo.loginByUsername("unknown_user").isFailure)

        val omarRepo = LocalRoomRepository(dao, omarAcc.accountId)
        val saraRepo = LocalRoomRepository(dao, saraAcc.accountId)

        omarRepo.upsertReviewCard(ReviewCard(term = "ubiquitous", meaningAr = "منتشر")).getOrThrow()
        omarRepo.saveWritingEntry(WritingEntry(title = "IELTS Essay", mode = WritingMode.IELTS_TASK2.name, draftText = "Sample essay.")).getOrThrow()
        saraRepo.saveChildProfile(ChildProfile(nickname = "Lina", ageYears = 5L, stars = 9L)).getOrThrow()

        assertEquals(1, omarRepo.observeReviewCards(omarAcc.accountId).first().size)
        assertEquals(0, saraRepo.observeReviewCards(saraAcc.accountId).first().size)
        assertEquals(1, omarRepo.observeWritingEntries(omarAcc.accountId).first().size)
        assertEquals(0, saraRepo.observeWritingEntries(saraAcc.accountId).first().size)
        assertEquals(1, saraRepo.observeChildProfiles(saraAcc.accountId).first().size)
    }

    @Test
    fun `AccountCenterScreen 3-step registration flow executes end-to-end`() {
        var registeredUsername = ""
        composeRule.setContent {
            PenCraftTheme {
                AccountCenterScreen(
                    language = AppLanguage.EN,
                    activeAccountId = "local_user",
                    accounts = emptyList(),
                    onBack = {},
                    onLoginWithUsername = { Result.failure(NoSuchElementException("missing")) },
                    onSelectExistingAccount = {},
                    onRegisterNewAccount = { username, displayName, track, level, goal ->
                        registeredUsername = username
                        Result.success(
                            com.example.data.local.LocalAccountEntity(
                                accountId = "acc_test",
                                username = username,
                                displayName = displayName,
                                ageTrack = track.name,
                                cefrLevel = level.name,
                                dailyGoalMinutes = goal.toLong(),
                                createdAtEpochMs = 0L
                            )
                        )
                    }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("account_tab_register").performClick()
        composeRule.onNodeWithTag("reg_name_input").performTextInput("Tariq")
        composeRule.onNodeWithTag("reg_username_input").performTextInput("tariq_pro")
        composeRule.onNodeWithTag("reg_next_1").performClick()
        composeRule.onNodeWithTag("reg_next_2").performClick()
        composeRule.onNodeWithTag("reg_finish_button").performClick()
        composeRule.waitForIdle()
        assertEquals("tariq_pro", registeredUsername)
    }
}
