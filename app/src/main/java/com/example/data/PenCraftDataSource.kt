package com.example.data

import com.example.data.model.AgeTrack
import com.example.data.model.CefrLevel
import com.example.data.model.ChildProfile
import com.example.data.model.ReviewCard
import com.example.data.model.UserProfile
import com.example.data.model.WritingEntry
import kotlinx.coroutines.flow.Flow

interface PenCraftDataSource {
    fun observeUserProfile(userId: String): Flow<UserProfile?>
    fun observeReviewCards(userId: String): Flow<List<ReviewCard>>
    fun observeWritingEntries(userId: String): Flow<List<WritingEntry>>
    fun observeChildProfiles(userId: String): Flow<List<ChildProfile>>

    suspend fun ensureUserProfile(
        displayName: String,
        ageTrack: AgeTrack,
        cefrLevel: CefrLevel,
        parentalConsentGranted: Boolean,
        placementCompleted: Boolean,
        dailyGoalMinutes: Int = 15
    ): Result<Unit>

    suspend fun recordLessonMastery(
        lessonId: String,
        scorePercent: Int,
        earnedXp: Long,
        currentCompleted: List<String>
    ): Result<Unit>

    suspend fun upsertReviewCard(card: ReviewCard): Result<Unit>
    suspend fun saveWritingEntry(entry: WritingEntry): Result<Unit>
    suspend fun saveChildProfile(child: ChildProfile): Result<Unit>
}
