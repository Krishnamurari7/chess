package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val email: String? = null,
    val country: String? = null,
    val avatarUrl: String? = null,
    val bulletRating: Long = 1200L,
    val blitzRating: Long = 1200L,
    val rapidRating: Long = 1200L,
    val totalMatches: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicProfile: Boolean = true,
    val username: String = "",
    val displayName: String = "",
    val country: String? = null,
    val avatarUrl: String? = null,
    val bulletRating: Long = 1200L,
    val blitzRating: Long = 1200L,
    val rapidRating: Long = 1200L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val totalMatches: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineGameDto(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val openQueue: Boolean = true,
    val rated: Boolean = true,
    val status: String = "WAITING",
    val whitePlayerId: String = "",
    val whiteName: String = "",
    val whiteRating: Long = 1200L,
    val blackPlayerId: String = "",
    val blackName: String = "",
    val blackRating: Long = 1200L,
    val participantUids: List<String> = emptyList(),
    val fen: String = "",
    val pgn: String = "",
    val turn: String = "WHITE",
    val timeControlKey: String = "BLITZ_5_0",
    val initialTimeMs: Long = 300_000L,
    val incrementMs: Long = 0L,
    val whiteTimeMs: Long = 300_000L,
    val blackTimeMs: Long = 300_000L,
    val moveCount: Long = 0L,
    val lastMoveUci: String = "",
    val winner: String = "",
    val termination: String = "",
    val drawOfferBy: String = "",
    val version: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OnlineMoveDto(
    @DocumentId val id: String = "",
    val gameId: String = "",
    val playerId: String = "",
    val participantUids: List<String> = emptyList(),
    val moveNumber: Long = 1L,
    val uci: String = "",
    val san: String = "",
    val fenAfter: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudGameRecordDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val opponentName: String = "",
    val result: String = "DRAW",
    val playerColor: String = "WHITE",
    val mode: String = "ONLINE",
    val timeControl: String = "",
    val difficulty: String = "",
    val durationSec: Long = 0L,
    val moveCount: Long = 0L,
    val pgn: String = "",
    val finalFen: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PuzzleProgressDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val puzzleId: String = "",
    val solved: Boolean = false,
    val attempts: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserAchievementDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementId: String = "",
    @ServerTimestamp val unlockedAt: Timestamp? = null
)
