package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PenCraftDataSource
import com.example.data.curriculum.CollocationUnit
import com.example.data.curriculum.SpellingItem
import com.example.data.firebase.AiCoachRepository
import com.example.data.model.AgeTrack
import com.example.data.model.AiWritingAnalysis
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChildProfile
import com.example.data.model.ReviewCard
import com.example.data.model.SkillSource
import com.example.data.model.UserProfile
import com.example.data.model.WritingEntry
import com.example.data.model.WritingMode
import com.example.domain.ReviewGrade
import com.example.domain.SpacedRepetitionEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiCoachUiState {
    data object Idle : AiCoachUiState
    data object Analyzing : AiCoachUiState
    data class ResultReady(val analysis: AiWritingAnalysis, val savedEntryTitle: String) : AiCoachUiState
    data class Error(val message: String) : AiCoachUiState
}

class MainViewModel(
    private val repository: PenCraftDataSource,
    private val aiCoachRepository: AiCoachRepository,
    private val currentUserId: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing user profile", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val reviewCardsState: StateFlow<UiState<List<ReviewCard>>> = repository.observeReviewCards(currentUserId)
        .map<List<ReviewCard>, UiState<List<ReviewCard>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing review cards", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load review cards"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val writingEntriesState: StateFlow<UiState<List<WritingEntry>>> = repository.observeWritingEntries(currentUserId)
        .map<List<WritingEntry>, UiState<List<WritingEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing writing entries", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load writing entries"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val childProfilesState: StateFlow<UiState<List<ChildProfile>>> = repository.observeChildProfiles(currentUserId)
        .map<List<ChildProfile>, UiState<List<ChildProfile>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Error observing child profiles", root)
            emit(UiState.Error(root.localizedMessage ?: "Failed to load child profiles"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _aiCoachState = MutableStateFlow<AiCoachUiState>(AiCoachUiState.Idle)
    val aiCoachState: StateFlow<AiCoachUiState> = _aiCoachState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun clearAiState() {
        _aiCoachState.value = AiCoachUiState.Idle
    }

    private val _profileProvisionError = MutableStateFlow<String?>(null)
    val profileProvisionError: StateFlow<String?> = _profileProvisionError.asStateFlow()

    fun autoProvisionProfileIfNeeded(displayName: String) {
        viewModelScope.launch {
            _profileProvisionError.value = null
            val result = repository.ensureUserProfile(
                displayName = displayName.ifBlank { "PenCraft Learner" },
                ageTrack = AgeTrack.ADULT_PRO,
                cefrLevel = CefrLevel.A1,
                parentalConsentGranted = false,
                placementCompleted = false,
                dailyGoalMinutes = 15
            )
            if (result.isFailure) {
                val msg = result.exceptionOrNull()?.localizedMessage ?: "Could not initialize learner profile"
                _profileProvisionError.value = msg
                _statusBanner.value = msg
            }
        }
    }

    fun updatePlacementResult(displayName: String, cefrLevel: CefrLevel) {
        viewModelScope.launch {
            val currentTrack = (userProfileState.value as? UiState.Success)?.data?.ageTrack
                ?.let { AgeTrack.fromRaw(it) } ?: AgeTrack.ADULT_PRO
            val consent = (userProfileState.value as? UiState.Success)?.data?.parentalConsentGranted ?: false
            val result = repository.ensureUserProfile(
                displayName = displayName.ifBlank { "PenCraft Learner" },
                ageTrack = currentTrack,
                cefrLevel = cefrLevel,
                parentalConsentGranted = consent,
                placementCompleted = true,
                dailyGoalMinutes = 15
            )
            if (result.isFailure) {
                _statusBanner.value = result.exceptionOrNull()?.localizedMessage ?: "Could not save placement level"
            }
        }
    }

    fun addSpellingMistakeToFsrs(item: SpellingItem) {
        viewModelScope.launch {
            val card = ReviewCard(
                userId = currentUserId,
                term = item.word,
                phoneticBreakdown = item.phoneticBreakdown,
                meaningAr = item.meaningAr,
                exampleSentence = item.exampleSentence,
                sourceSkill = SkillSource.SPELLING.name,
                cefrLevel = item.cefrLevel.name,
                easeFactor = 2.3,
                intervalDays = 0L,
                repetitions = 0L,
                lapses = 1L,
                weak = true,
                nextReviewEpochMs = System.currentTimeMillis()
            )
            repository.upsertReviewCard(card)
        }
    }

    fun addCollocationToFsrs(unit: CollocationUnit) {
        viewModelScope.launch {
            val card = ReviewCard(
                userId = currentUserId,
                term = unit.phrase.take(120),
                phoneticBreakdown = unit.registerNoteEn.take(160),
                meaningAr = unit.meaningAr.take(200),
                exampleSentence = unit.exampleSentence.take(300),
                sourceSkill = SkillSource.VOCAB.name,
                cefrLevel = unit.cefrLevel.name,
                easeFactor = 2.4,
                intervalDays = 0L,
                repetitions = 0L,
                lapses = 0L,
                weak = true,
                nextReviewEpochMs = System.currentTimeMillis()
            )
            val res = repository.upsertReviewCard(card)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to add collocation"
            }
        }
    }

    fun recordLessonCompletion(lessonId: String, scorePercent: Int, earnedXp: Long) {
        viewModelScope.launch {
            val currentCompleted = (userProfileState.value as? UiState.Success)?.data?.completedLessonIds.orEmpty()
            val res = repository.recordLessonMastery(lessonId, scorePercent, earnedXp, currentCompleted)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to record mastery"
            }
        }
    }

    fun gradeReviewCard(card: ReviewCard, grade: ReviewGrade) {
        viewModelScope.launch {
            val updated = SpacedRepetitionEngine.scheduleNext(card, grade)
            val res = repository.upsertReviewCard(updated)
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to update FSRS card"
            }
        }
    }

    fun analyzeAndSaveWriting(
        title: String,
        mode: WritingMode,
        planNotes: String,
        draftText: String,
        targetCefr: CefrLevel,
        language: AppLanguage
    ) {
        if (draftText.trim().length < 10) {
            _aiCoachState.value = AiCoachUiState.Error(
                if (language == AppLanguage.AR) "اكتب جملتين على الأقل ليتمكن المدرب الذكي من التحليل."
                else "Write at least a couple of sentences for the AI Coach to analyze."
            )
            return
        }
        viewModelScope.launch {
            _aiCoachState.value = AiCoachUiState.Analyzing
            val aiResult = aiCoachRepository.analyzeWriting(
                text = draftText,
                mode = mode,
                targetCefr = targetCefr,
                language = language,
                planNotes = planNotes
            )
            aiResult.onSuccess { analysis ->
                val wordCount = draftText.trim().split(Regex("\\s+")).count { it.isNotBlank() }.toLong()
                val safeTitle = title.trim().ifBlank { "${mode.labelEn} Draft" }.take(120)
                val entry = WritingEntry(
                    userId = currentUserId,
                    title = safeTitle,
                    mode = mode.name,
                    planNotes = planNotes.take(2000),
                    draftText = draftText.take(8000),
                    aiSummary = analysis.summary.take(4000),
                    estimatedBand = analysis.estimatedBand.take(40),
                    spellingScore = analysis.spellingScore.toLong().coerceIn(0L, 100L),
                    grammarScore = analysis.grammarScore.toLong().coerceIn(0L, 100L),
                    cohesionScore = analysis.cohesionScore.toLong().coerceIn(0L, 100L),
                    wordCount = wordCount.coerceIn(0L, 5000L)
                )
                repository.saveWritingEntry(entry)

                // Knowledge Graph link: push weak words/errors from writing directly to FSRS review_cards!
                analysis.suggestedWeakWords.forEach { weakWord ->
                    repository.upsertReviewCard(
                        ReviewCard(
                            userId = currentUserId,
                            term = weakWord.term.trim().take(120).ifBlank { "term" },
                            phoneticBreakdown = weakWord.phoneticBreakdown.take(160),
                            meaningAr = weakWord.meaningAr.take(200),
                            exampleSentence = weakWord.exampleSentence.take(300),
                            sourceSkill = weakWord.sourceSkill,
                            cefrLevel = targetCefr.name,
                            easeFactor = 2.4,
                            intervalDays = 0L,
                            repetitions = 0L,
                            lapses = 1L,
                            weak = true,
                            nextReviewEpochMs = System.currentTimeMillis()
                        )
                    )
                }

                _aiCoachState.value = AiCoachUiState.ResultReady(analysis, safeTitle)
            }.onFailure { err ->
                _aiCoachState.value = AiCoachUiState.Error(err.localizedMessage ?: "AI Coach failed")
            }
        }
    }

    fun saveChildProfile(nickname: String, ageYears: Int, sessionLimitMinutes: Int) {
        viewModelScope.launch {
            val res = repository.saveChildProfile(
                ChildProfile(
                    userId = currentUserId,
                    nickname = nickname,
                    ageYears = ageYears.toLong(),
                    stars = 5L,
                    masteredLetters = emptyList(),
                    sessionLimitMinutes = sessionLimitMinutes.toLong()
                )
            )
            if (res.isFailure) {
                _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save child profile"
            }
        }
    }

    fun rewardChildLetter(child: ChildProfile, letter: String) {
        viewModelScope.launch {
            val updatedLetters = (child.masteredLetters + letter).distinct()
            repository.saveChildProfile(
                child.copy(
                    stars = child.stars + 3L,
                    masteredLetters = updatedLetters
                )
            )
        }
    }

    private companion object {
        const val TAG = "MainViewModel"
    }
}
