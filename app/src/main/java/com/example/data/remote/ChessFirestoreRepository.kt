package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.chess.engine.INITIAL_FEN
import com.example.chess.engine.RatingCategory
import com.example.chess.engine.TimeControl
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
import java.security.SecureRandom
import kotlin.math.pow
import kotlin.math.roundToLong

class ChessFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- USER PROFILE & PUBLIC PROFILE ---

    suspend fun ensureUserProfileExists(
        displayName: String?,
        email: String?,
        avatarUrl: String?
    ): Result<UserProfileDto> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val userPath = "users/$uid"
        return try {
            val userDoc = db.collection("users").document(uid)
            val snap = userDoc.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    // Ensure publicProfile exists too
                    val pubSnap = db.collection("publicProfiles").document(uid).get().await()
                    if (!pubSnap.exists()) {
                        writeInitialPublicProfile(uid, existing.username, existing.displayName, existing.country, existing.avatarUrl)
                    }
                    return Result.success(existing)
                }
            }

            val safeDisplay = (displayName?.trim().takeIf { !it.isNullOrBlank() } ?: "Arena Player").take(50)
            val rawHandle = safeDisplay.lowercase().replace(Regex("[^a-z0-9_]"), "")
                .ifBlank { "player" }
                .take(18)
            val suffix = uid.take(6).lowercase().replace(Regex("[^a-z0-9]"), "x")
            val safeUsername = "${rawHandle}_$suffix".take(30).padEnd(3, 'x')

            val userPayload = mapOf<String, Any?>(
                "userId" to uid,
                "username" to safeUsername,
                "displayName" to safeDisplay,
                "email" to email?.take(120),
                "avatarUrl" to avatarUrl?.take(500),
                "bulletRating" to 1200L,
                "blitzRating" to 1200L,
                "rapidRating" to 1200L,
                "totalMatches" to 0L,
                "wins" to 0L,
                "losses" to 0L,
                "draws" to 0L,
                "currentStreak" to 0L,
                "bestStreak" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            userDoc.set(userPayload).await()
            writeInitialPublicProfile(uid, safeUsername, safeDisplay, null, avatarUrl?.take(500))

            val createdSnap = userDoc.get().await()
            val dto = createdSnap.toObject(UserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfileDto(id = uid, userId = uid, username = safeUsername, displayName = safeDisplay)
            Result.success(dto)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    private suspend fun writeInitialPublicProfile(
        uid: String,
        username: String,
        displayName: String,
        country: String?,
        avatarUrl: String?
    ) {
        val pubPayload = mapOf<String, Any?>(
            "userId" to uid,
            "publicProfile" to true,
            "username" to username.take(30),
            "displayName" to displayName.take(50),
            "country" to country?.take(50),
            "avatarUrl" to avatarUrl?.take(500),
            "bulletRating" to 1200L,
            "blitzRating" to 1200L,
            "rapidRating" to 1200L,
            "wins" to 0L,
            "losses" to 0L,
            "draws" to 0L,
            "totalMatches" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("publicProfiles").document(uid).set(pubPayload).await()
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDto?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        username: String,
        displayName: String,
        country: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val cleanUser = username.trim().take(30)
        val cleanDisplay = displayName.trim().take(50)
        if (cleanUser.length < 3) return Result.failure(IllegalArgumentException("Username must be at least 3 characters."))
        if (cleanDisplay.isEmpty()) return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        val cleanCountry = country?.trim()?.take(50)?.ifBlank { null }

        return try {
            val updates = mutableMapOf<String, Any>(
                "username" to cleanUser,
                "displayName" to cleanDisplay,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanCountry != null) {
                updates["country"] = cleanCountry
            }
            db.collection("users").document(uid).update(updates).await()
            db.collection("publicProfiles").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- LEADERBOARD (PAGINATED, REAL FIRESTORE DATA ONLY) ---

    suspend fun fetchLeaderboard(
        category: RatingCategory,
        limit: Long = 25L
    ): Result<List<PublicProfileDto>> {
        val path = "publicProfiles"
        return try {
            requireUserId()
            // Match rule: allow list if isSignedIn() && resource.data.publicProfile == true
            val snapshot = db.collection(path)
                .whereEqualTo("publicProfile", true)
                .limit(limit * 2)
                .get()
                .await()

            val profiles = snapshot.toObjects(
                PublicProfileDto::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val sorted = when (category) {
                RatingCategory.BULLET -> profiles.sortedByDescending { it.bulletRating }
                RatingCategory.BLITZ -> profiles.sortedByDescending { it.blitzRating }
                else -> profiles.sortedByDescending { it.rapidRating }
            }.take(limit.toInt())
            Result.success(sorted)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    // --- REAL-TIME ONLINE MULTIPLAYER & PRIVATE ROOMS ---

    suspend fun createOnlineGame(
        timeControl: TimeControl,
        openQueue: Boolean,
        rated: Boolean,
        playerName: String,
        playerRating: Long
    ): Result<OnlineGameDto> {
        val path = "onlineGames"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(path).document()
            val roomCode = generateSecureRoomCode()
            val safeName = playerName.trim().take(50).ifBlank { "Player" }
            val safeRating = playerRating.coerceIn(100L, 4000L)

            val payload = mapOf<String, Any>(
                "roomCode" to roomCode,
                "openQueue" to openQueue,
                "rated" to rated,
                "status" to "WAITING",
                "whitePlayerId" to uid,
                "whiteName" to safeName,
                "whiteRating" to safeRating,
                "blackPlayerId" to "",
                "blackName" to "",
                "blackRating" to 1200L,
                "participantUids" to listOf(uid),
                "fen" to INITIAL_FEN,
                "pgn" to "",
                "turn" to "WHITE",
                "timeControlKey" to timeControl.key,
                "initialTimeMs" to timeControl.initialTimeMs,
                "incrementMs" to timeControl.incrementMs,
                "whiteTimeMs" to timeControl.initialTimeMs,
                "blackTimeMs" to timeControl.initialTimeMs,
                "moveCount" to 0L,
                "lastMoveUci" to "",
                "winner" to "",
                "termination" to "",
                "drawOfferBy" to "",
                "version" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            val snap = docRef.get().await()
            val dto = snap.toObject(OnlineGameDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: OnlineGameDto(
                    id = docRef.id,
                    roomCode = roomCode,
                    openQueue = openQueue,
                    rated = rated,
                    status = "WAITING",
                    whitePlayerId = uid,
                    whiteName = safeName,
                    whiteRating = safeRating,
                    participantUids = listOf(uid),
                    fen = INITIAL_FEN,
                    timeControlKey = timeControl.key,
                    initialTimeMs = timeControl.initialTimeMs,
                    incrementMs = timeControl.incrementMs,
                    whiteTimeMs = timeControl.initialTimeMs,
                    blackTimeMs = timeControl.initialTimeMs
                )
            Result.success(dto)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /** Quick Matchmaking: finds an open WAITING game for the time control & joins atomically, or creates a new waiting game. */
    suspend fun findOrCreateQuickMatch(
        timeControl: TimeControl,
        playerName: String,
        playerRating: Long
    ): Result<OnlineGameDto> {
        val path = "onlineGames"
        return try {
            val uid = requireUserId()
            val waitingSnap = db.collection(path)
                .whereEqualTo("status", "WAITING")
                .whereEqualTo("openQueue", true)
                .limit(15)
                .get()
                .await()

            val candidate = waitingSnap.documents.firstOrNull { doc ->
                val whiteId = doc.getString("whitePlayerId") ?: ""
                val tcKey = doc.getString("timeControlKey") ?: ""
                whiteId.isNotBlank() && whiteId != uid && tcKey == timeControl.key
            }

            if (candidate != null) {
                val joined = joinGameById(candidate.id, playerName, playerRating)
                if (joined.isSuccess) return joined
            }

            createOnlineGame(
                timeControl = timeControl,
                openQueue = true,
                rated = timeControl.isTimed,
                playerName = playerName,
                playerRating = playerRating
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(
        roomCode: String,
        playerName: String,
        playerRating: Long
    ): Result<OnlineGameDto> {
        val cleanCode = roomCode.trim().uppercase()
        if (cleanCode.length < 4) return Result.failure(IllegalArgumentException("Enter a valid room code."))
        return try {
            requireUserId()
            val snap = db.collection("onlineGames")
                .whereEqualTo("status", "WAITING")
                .whereEqualTo("roomCode", cleanCode)
                .limit(1)
                .get()
                .await()
            val doc = snap.documents.firstOrNull()
                ?: return Result.failure(IllegalStateException("No open waiting room found for code $cleanCode."))
            joinGameById(doc.id, playerName, playerRating)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "onlineGames")
            Result.failure(e)
        }
    }

    suspend fun joinGameById(
        gameId: String,
        playerName: String,
        playerRating: Long
    ): Result<OnlineGameDto> {
        val path = "onlineGames/$gameId"
        return try {
            val uid = requireUserId()
            val safeName = playerName.trim().take(50).ifBlank { "Player" }
            val safeRating = playerRating.coerceIn(100L, 4000L)
            val docRef = db.collection("onlineGames").document(gameId)

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val status = snap.getString("status") ?: ""
                val whiteId = snap.getString("whitePlayerId") ?: ""
                val blackId = snap.getString("blackPlayerId") ?: ""
                if (status != "WAITING" || blackId.isNotEmpty()) {
                    throw IllegalStateException("Game is no longer available to join.")
                }
                if (whiteId == uid) {
                    throw IllegalStateException("You cannot join your own waiting room.")
                }
                tx.update(
                    docRef,
                    mapOf(
                        "blackPlayerId" to uid,
                        "blackName" to safeName,
                        "blackRating" to safeRating,
                        "participantUids" to listOf(whiteId, uid),
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            val updated = docRef.get().await()
                .toObject(OnlineGameDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Joined game could not be loaded.")
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeOnlineGame(gameId: String): Flow<OnlineGameDto?> = flow {
        val uid = requireUserId()
        val path = "onlineGames/$gameId"
        emitAll(
            db.collection("onlineGames").document(gameId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(OnlineGameDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeMyActiveOnlineGames(userId: String): Flow<List<OnlineGameDto>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user active games query" }
        val path = "onlineGames"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OnlineGameDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "WAITING" || it.status == "ACTIVE" }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfAuthenticated(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    /** Transactional move submission enforcing turn, optimistic version concurrency, and atomic move log write. */
    suspend fun submitOnlineMove(
        gameId: String,
        expectedVersion: Long,
        newFen: String,
        newPgn: String,
        nextTurn: String,
        whiteTimeMs: Long,
        blackTimeMs: Long,
        uci: String,
        san: String,
        newStatus: String,
        winner: String,
        termination: String
    ): Result<Unit> {
        val path = "onlineGames/$gameId"
        return try {
            val uid = requireUserId()
            val gameRef = db.collection("onlineGames").document(gameId)
            db.runTransaction { tx ->
                val snap = tx.get(gameRef)
                val status = snap.getString("status") ?: ""
                val version = snap.getLong("version") ?: 0L
                val moveCount = snap.getLong("moveCount") ?: 0L
                val turn = snap.getString("turn") ?: "WHITE"
                val whiteId = snap.getString("whitePlayerId") ?: ""
                val blackId = snap.getString("blackPlayerId") ?: ""
                if (status != "ACTIVE") throw IllegalStateException("Game is not active.")
                if (version != expectedVersion) throw IllegalStateException("Move version conflict. Syncing board.")
                val isMyTurn = (turn == "WHITE" && whiteId == uid) || (turn == "BLACK" && blackId == uid)
                if (!isMyTurn) throw IllegalStateException("It is not your turn.")

                val nextMoveNum = moveCount + 1L
                tx.update(
                    gameRef,
                    mapOf(
                        "fen" to newFen,
                        "pgn" to newPgn.take(20000),
                        "turn" to nextTurn,
                        "whiteTimeMs" to whiteTimeMs.coerceAtLeast(0L),
                        "blackTimeMs" to blackTimeMs.coerceAtLeast(0L),
                        "moveCount" to nextMoveNum,
                        "lastMoveUci" to uci,
                        "version" to version + 1L,
                        "status" to newStatus,
                        "winner" to winner,
                        "termination" to termination.take(60),
                        "drawOfferBy" to "",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val moveRef = gameRef.collection("moves").document("m_$nextMoveNum")
                tx.set(
                    moveRef,
                    mapOf(
                        "gameId" to gameId,
                        "playerId" to uid,
                        "participantUids" to listOf(whiteId, blackId),
                        "moveNumber" to nextMoveNum,
                        "uci" to uci,
                        "san" to san,
                        "fenAfter" to newFen,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOnlineDrawOrResult(
        gameId: String,
        drawOfferBy: String,
        status: String,
        winner: String,
        termination: String
    ): Result<Unit> {
        val path = "onlineGames/$gameId"
        return try {
            requireUserId()
            db.collection("onlineGames").document(gameId).update(
                mapOf(
                    "drawOfferBy" to drawOfferBy,
                    "status" to status,
                    "winner" to winner,
                    "termination" to termination.take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingRoom(gameId: String): Result<Unit> {
        val path = "onlineGames/$gameId"
        return try {
            requireUserId()
            db.collection("onlineGames").document(gameId).update(
                mapOf(
                    "status" to "ABANDONED",
                    "termination" to "HOST_CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SYNC COMPLETED GAME, ELO & ACHIEVEMENTS ---

    suspend fun recordCompletedGameAndStats(
        gameId: String,
        opponentName: String,
        result: String, // WIN, LOSS, DRAW
        playerColor: String, // WHITE, BLACK
        mode: String, // ONLINE, COMPUTER, OFFLINE_2P
        timeControl: TimeControl,
        difficulty: String,
        durationSec: Long,
        moveCount: Int,
        pgn: String,
        finalFen: String,
        applyRatedElo: Boolean,
        opponentRating: Long = 1200L
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val historyPath = "users/$uid/gameHistory/$gameId"
        return try {
            val safeId = gameId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(64).ifBlank { "g_${System.currentTimeMillis()}" }
            val recordPayload = mapOf<String, Any>(
                "userId" to uid,
                "opponentName" to opponentName.trim().take(60).ifBlank { "Opponent" },
                "result" to result,
                "playerColor" to playerColor,
                "mode" to mode,
                "timeControl" to timeControl.label.take(40),
                "difficulty" to difficulty.take(40),
                "durationSec" to durationSec.coerceIn(0L, 86400L),
                "moveCount" to moveCount.coerceIn(0, 1000).toLong(),
                "pgn" to pgn.take(20000),
                "finalFen" to finalFen.take(150),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("gameHistory").document(safeId).set(recordPayload).await()

            // Update user profile stats (+ Elo strictly for rated online games!)
            val userRef = db.collection("users").document(uid)
            val pubRef = db.collection("publicProfiles").document(uid)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                if (!userSnap.exists()) return@runTransaction
                val totalMatches = (userSnap.getLong("totalMatches") ?: 0L) + 1L
                val wins = (userSnap.getLong("wins") ?: 0L) + if (result == "WIN") 1L else 0L
                val losses = (userSnap.getLong("losses") ?: 0L) + if (result == "LOSS") 1L else 0L
                val draws = (userSnap.getLong("draws") ?: 0L) + if (result == "DRAW") 1L else 0L
                val currentStreak = if (result == "WIN") (userSnap.getLong("currentStreak") ?: 0L) + 1L else 0L
                val bestStreak = maxOf(userSnap.getLong("bestStreak") ?: 0L, currentStreak)

                var bullet = userSnap.getLong("bulletRating") ?: 1200L
                var blitz = userSnap.getLong("blitzRating") ?: 1200L
                var rapid = userSnap.getLong("rapidRating") ?: 1200L

                if (applyRatedElo && mode == "ONLINE") {
                    val actualScore = when (result) {
                        "WIN" -> 1.0
                        "DRAW" -> 0.5
                        else -> 0.0
                    }
                    when (timeControl.category) {
                        RatingCategory.BULLET -> bullet = calculateNewElo(bullet, opponentRating, actualScore)
                        RatingCategory.BLITZ -> blitz = calculateNewElo(blitz, opponentRating, actualScore)
                        RatingCategory.RAPID, RatingCategory.CLASSICAL -> rapid = calculateNewElo(rapid, opponentRating, actualScore)
                        RatingCategory.UNLIMITED -> Unit
                    }
                }

                tx.update(
                    userRef,
                    mapOf(
                        "totalMatches" to totalMatches,
                        "wins" to wins,
                        "losses" to losses,
                        "draws" to draws,
                        "currentStreak" to currentStreak,
                        "bestStreak" to bestStreak,
                        "bulletRating" to bullet,
                        "blitzRating" to blitz,
                        "rapidRating" to rapid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val pubSnap = tx.get(pubRef)
                if (pubSnap.exists()) {
                    tx.update(
                        pubRef,
                        mapOf(
                            "totalMatches" to totalMatches,
                            "wins" to wins,
                            "losses" to losses,
                            "draws" to draws,
                            "bulletRating" to bullet,
                            "blitzRating" to blitz,
                            "rapidRating" to rapid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, historyPath)
            Result.failure(e)
        }
    }

    suspend fun syncPuzzleProgress(puzzleId: String, solved: Boolean, attempts: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/puzzleProgress/$puzzleId"
        return try {
            db.collection("users").document(uid)
                .collection("puzzleProgress").document(puzzleId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "puzzleId" to puzzleId,
                        "solved" to solved,
                        "attempts" to attempts.coerceAtLeast(1).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncAchievement(achievementId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid/achievements/$achievementId"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("achievements").document(achievementId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "achievementId" to achievementId,
                        "unlockedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val uid = user.uid
        return try {
            // Delete subcollections owned by the user
            for (sub in listOf("gameHistory", "puzzleProgress", "achievements")) {
                val snap = db.collection("users").document(uid).collection(sub).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            db.collection("publicProfiles").document(uid).delete().await()
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfAuthenticated(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    companion object {
        private const val CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        private val secureRandom = SecureRandom()

        fun generateSecureRoomCode(): String {
            return buildString(6) {
                repeat(6) {
                    append(CODE_CHARS[secureRandom.nextInt(CODE_CHARS.length)])
                }
            }
        }

        fun calculateNewElo(playerRating: Long, opponentRating: Long, actualScore: Double, kFactor: Double = 32.0): Long {
            val expected = 1.0 / (1.0 + 10.0.pow((opponentRating - playerRating) / 400.0))
            val updated = playerRating + (kFactor * (actualScore - expected)).roundToLong()
            return updated.coerceIn(100L, 4000L)
        }
    }
}
