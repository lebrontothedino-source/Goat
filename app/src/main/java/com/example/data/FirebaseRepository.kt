package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Challenger",
    val coins: Int = 450,
    val xp: Int = 0,
    val level: Int = 1,
    val rankPoints: Int = 1000,
    val totalWins: Int = 0,
    val totalKos: Int = 0,
    val arcadeClears: Int = 0,
    val storyChapter: Int = 0,
    val battlePassXp: Int = 0,
    val battlePassPremium: Boolean = false,
    val claimedPassTiers: List<String> = emptyList(),
    val ownedFighterIds: List<String> = listOf("show_rk", "show_kj", "show_benny", "f001", "f017", "f033", "f049"),
    val ownedAccessories: List<String> = listOf("NONE"),
    val ownedMutations: List<String> = listOf("NONE"),
    val equippedAccessory: String = "NONE",
    val equippedMutation: String = "NONE",
    val healingPotions: Int = 2,
    val moneyBoostMatches: Int = 1,
    val strengthBoostMatches: Int = 1,
    val claimedDailyDay: Int = 0,
    val lastDailyClaimEpochDay: Long = 0L,
    val completedQuests: List<String> = emptyList(),
    val claimedEasterEggs: List<String> = emptyList(),
    val selectedFighterId: String = "show_rk",
    val selectedStage: String = ArenaStage.CYBER_DOJO.name,
    val highGraphics: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RankedProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fighterName: String = "Challenger",
    val selectedFighterId: String = "show_rk",
    val equippedAccessory: String = "NONE",
    val equippedMutation: String = "NONE",
    val level: Int = 1,
    val rankPoints: Int = 1000,
    val wins: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DuelMatchDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val challengerName: String = "",
    val challengerFighterId: String = "show_rk",
    val opponentUid: String = "",
    val opponentName: String = "",
    val opponentFighterId: String = "",
    val status: String = "OPEN",
    val winnerUid: String = "",
    val pointsDelta: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TradeListingDoc(
    @DocumentId val id: String = "",
    val sellerUid: String = "",
    val sellerName: String = "",
    val offeredFighterId: String = "",
    val offeredItemLabel: String = "",
    val askingCoins: Int = 250,
    val wantedFighterId: String = "",
    val status: String = "OPEN",
    val buyerUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveEventDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val versionTag: String = "v3.1",
    val holidayTheme: String = "SEASON 1",
    val featuredFighterId: String = "show_zavalon",
    val bonusCoinsMult: Double = 1.5,
    val active: Boolean = true,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveStockDropDoc(
    @DocumentId val id: String = "",
    val fighterId: String = "",
    val fighterName: String = "",
    val rarity: String = "Mythic",
    val priceCoins: Int = 450,
    val remainingStock: Int = 5,
    val maxStock: Int = 5,
    val updateNote: String = "Owner Limited Drop!",
    val active: Boolean = true,
    val droppedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class FirebaseRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.getString(R.string.firestore_database_id)
    )

    private val usersCol = db.collection("users")
    private val rankedCol = db.collection("ranked_profiles")
    private val duelsCol = db.collection("duel_matches")
    private val tradesCol = db.collection("trade_listings")
    private val eventsCol = db.collection("live_events")
    private val stockCol = db.collection("live_stock")

    fun currentUserId(): String? = Firebase.auth.currentUser?.uid

    fun isVerifiedOwnerAdmin(): Boolean {
        val u = Firebase.auth.currentUser ?: return false
        return u.email == "lebrontothedino@gmail.com" && u.isEmailVerified
    }

    fun observeUserProfile(uid: String): Flow<UserProfileDoc?> = callbackFlow {
        val reg = usersCol.document(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                try {
                    handleFirestoreError(error, OperationType.GET, "users/$uid")
                } catch (t: Throwable) {
                    close(t)
                }
                return@addSnapshotListener
            }
            if (snap != null && snap.exists()) {
                val data = snap.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                trySend(mapToUserProfile(snap.id, data))
            } else {
                trySend(null)
            }
        }
        awaitClose { reg.remove() }
    }

    suspend fun saveOrInitUserProfile(uid: String, displayName: String, progress: PlayerProgress): Result<Unit> {
        val path = "users/$uid"
        return try {
            val docRef = usersCol.document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Challenger" }.take(40)
            if (!snap.exists()) {
                val payload = hashMapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "coins" to progress.coins.coerceAtLeast(0),
                    "xp" to progress.xp.coerceAtLeast(0),
                    "level" to progress.level.coerceAtLeast(1),
                    "rankPoints" to progress.rankPoints.coerceAtLeast(0),
                    "totalWins" to progress.totalWins.coerceAtLeast(0),
                    "totalKos" to progress.totalKos.coerceAtLeast(0),
                    "arcadeClears" to progress.arcadeClears.coerceAtLeast(0),
                    "storyChapter" to progress.storyChapter.coerceAtLeast(0),
                    "battlePassXp" to progress.battlePassXp.coerceAtLeast(0),
                    "battlePassPremium" to progress.battlePassPremium,
                    "claimedPassTiers" to progress.claimedPassTiers.toList(),
                    "ownedFighterIds" to progress.ownedFighterIds.toList(),
                    "ownedAccessories" to progress.ownedAccessories.toList(),
                    "ownedMutations" to progress.ownedMutations.toList(),
                    "equippedAccessory" to progress.equippedAccessory,
                    "equippedMutation" to progress.equippedMutation,
                    "healingPotions" to progress.healingPotions.coerceAtLeast(0),
                    "moneyBoostMatches" to progress.moneyBoostMatches.coerceAtLeast(0),
                    "strengthBoostMatches" to progress.strengthBoostMatches.coerceAtLeast(0),
                    "claimedDailyDay" to progress.claimedDailyDay,
                    "lastDailyClaimEpochDay" to progress.lastDailyClaimEpochDay,
                    "completedQuests" to progress.completedQuests.toList(),
                    "claimedEasterEggs" to progress.claimedEasterEggs.toList(),
                    "selectedFighterId" to progress.lastPlayerId,
                    "selectedStage" to progress.arenaStage.name,
                    "highGraphics" to progress.highGraphics,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updateMap = hashMapOf<String, Any>(
                    "displayName" to safeName,
                    "coins" to progress.coins.coerceAtLeast(0),
                    "xp" to progress.xp.coerceAtLeast(0),
                    "level" to progress.level.coerceAtLeast(1),
                    "rankPoints" to progress.rankPoints.coerceAtLeast(0),
                    "totalWins" to progress.totalWins.coerceAtLeast(0),
                    "totalKos" to progress.totalKos.coerceAtLeast(0),
                    "arcadeClears" to progress.arcadeClears.coerceAtLeast(0),
                    "storyChapter" to progress.storyChapter.coerceAtLeast(0),
                    "battlePassXp" to progress.battlePassXp.coerceAtLeast(0),
                    "battlePassPremium" to progress.battlePassPremium,
                    "claimedPassTiers" to progress.claimedPassTiers.toList(),
                    "ownedFighterIds" to progress.ownedFighterIds.toList(),
                    "ownedAccessories" to progress.ownedAccessories.toList(),
                    "ownedMutations" to progress.ownedMutations.toList(),
                    "equippedAccessory" to progress.equippedAccessory,
                    "equippedMutation" to progress.equippedMutation,
                    "healingPotions" to progress.healingPotions.coerceAtLeast(0),
                    "moneyBoostMatches" to progress.moneyBoostMatches.coerceAtLeast(0),
                    "strengthBoostMatches" to progress.strengthBoostMatches.coerceAtLeast(0),
                    "claimedDailyDay" to progress.claimedDailyDay,
                    "lastDailyClaimEpochDay" to progress.lastDailyClaimEpochDay,
                    "completedQuests" to progress.completedQuests.toList(),
                    "claimedEasterEggs" to progress.claimedEasterEggs.toList(),
                    "selectedFighterId" to progress.lastPlayerId,
                    "selectedStage" to progress.arenaStage.name,
                    "highGraphics" to progress.highGraphics,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    suspend fun syncRankedProfile(uid: String, displayName: String, progress: PlayerProgress): Result<Unit> {
        val path = "ranked_profiles/$uid"
        return try {
            val docRef = rankedCol.document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Challenger" }.take(40)
            if (!snap.exists()) {
                docRef.set(
                    hashMapOf(
                        "userId" to uid,
                        "fighterName" to safeName,
                        "selectedFighterId" to progress.lastPlayerId,
                        "equippedAccessory" to progress.equippedAccessory,
                        "equippedMutation" to progress.equippedMutation,
                        "level" to progress.level.coerceAtLeast(1),
                        "rankPoints" to progress.rankPoints.coerceAtLeast(0),
                        "wins" to progress.totalWins.coerceAtLeast(0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    hashMapOf<String, Any>(
                        "fighterName" to safeName,
                        "selectedFighterId" to progress.lastPlayerId,
                        "equippedAccessory" to progress.equippedAccessory,
                        "equippedMutation" to progress.equippedMutation,
                        "level" to progress.level.coerceAtLeast(1),
                        "rankPoints" to progress.rankPoints.coerceAtLeast(0),
                        "wins" to progress.totalWins.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
            Result.failure(e)
        }
    }

    fun observeLeaderboard(): Flow<List<RankedProfileDoc>> = callbackFlow {
        val reg = rankedCol
            .whereGreaterThanOrEqualTo("rankPoints", 0L)
            .orderBy("rankPoints", Query.Direction.DESCENDING)
            .limit(25)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    try {
                        handleFirestoreError(error, OperationType.LIST, "ranked_profiles")
                    } catch (t: Throwable) {
                        close(t)
                    }
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    val data = d.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    mapToRankedProfile(d.id, data)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeOpenDuels(): Flow<List<DuelMatchDoc>> = callbackFlow {
        val reg = duelsCol
            .whereEqualTo("status", "OPEN")
            .limit(25)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    try {
                        handleFirestoreError(error, OperationType.LIST, "duel_matches")
                    } catch (t: Throwable) {
                        close(t)
                    }
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    val data = d.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    mapToDuelMatch(d.id, data)
                }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createDuelMatch(uid: String, name: String, fighterId: String): Result<String> {
        val docRef = duelsCol.document()
        return try {
            docRef.set(
                hashMapOf(
                    "userId" to uid,
                    "challengerName" to name.trim().ifBlank { "Challenger" }.take(40),
                    "challengerFighterId" to fighterId,
                    "opponentUid" to "",
                    "opponentName" to "",
                    "opponentFighterId" to "",
                    "status" to "OPEN",
                    "winnerUid" to "",
                    "pointsDelta" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.CREATE, "duel_matches/${docRef.id}") }
            Result.failure(e)
        }
    }

    suspend fun completeDuelMatch(
        matchId: String,
        existingOwnerUid: String,
        joinerUid: String,
        joinerName: String,
        joinerFighterId: String,
        winnerUid: String,
        pointsDelta: Int
    ): Result<Unit> {
        val path = "duel_matches/$matchId"
        return try {
            val updates = if (existingOwnerUid == joinerUid) {
                hashMapOf<String, Any>(
                    "status" to "COMPLETED",
                    "winnerUid" to winnerUid,
                    "pointsDelta" to pointsDelta.coerceIn(-200, 200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                hashMapOf<String, Any>(
                    "opponentUid" to joinerUid,
                    "opponentName" to joinerName.trim().ifBlank { "Challenger" }.take(40),
                    "opponentFighterId" to joinerFighterId,
                    "status" to "COMPLETED",
                    "winnerUid" to winnerUid,
                    "pointsDelta" to pointsDelta.coerceIn(-200, 200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            duelsCol.document(matchId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
            Result.failure(e)
        }
    }

    fun observeOpenTrades(): Flow<List<TradeListingDoc>> = callbackFlow {
        val reg = tradesCol
            .whereEqualTo("status", "OPEN")
            .limit(30)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    try {
                        handleFirestoreError(error, OperationType.LIST, "trade_listings")
                    } catch (t: Throwable) {
                        close(t)
                    }
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    val data = d.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    mapToTradeListing(d.id, data)
                }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun postTradeListing(
        sellerUid: String,
        sellerName: String,
        offeredFighterId: String,
        offeredItemLabel: String,
        askingCoins: Int,
        wantedFighterId: String
    ): Result<Unit> {
        val docRef = tradesCol.document()
        return try {
            docRef.set(
                hashMapOf(
                    "sellerUid" to sellerUid,
                    "sellerName" to sellerName.trim().ifBlank { "Trader" }.take(40),
                    "offeredFighterId" to offeredFighterId,
                    "offeredItemLabel" to offeredItemLabel.take(80),
                    "askingCoins" to askingCoins.coerceIn(10, 100000),
                    "wantedFighterId" to wantedFighterId.take(40),
                    "status" to "OPEN",
                    "buyerUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.CREATE, "trade_listings/${docRef.id}") }
            Result.failure(e)
        }
    }

    suspend fun buyTradeListing(listingId: String, buyerUid: String): Result<Unit> {
        val path = "trade_listings/$listingId"
        return try {
            tradesCol.document(listingId).update(
                hashMapOf<String, Any>(
                    "status" to "SOLD",
                    "buyerUid" to buyerUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
            Result.failure(e)
        }
    }

    suspend fun cancelTradeListing(listingId: String): Result<Unit> {
        val path = "trade_listings/$listingId"
        return try {
            tradesCol.document(listingId).update(
                hashMapOf<String, Any>(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
            Result.failure(e)
        }
    }

    fun observeLiveEvents(): Flow<List<LiveEventDoc>> = callbackFlow {
        val reg = eventsCol
            .whereEqualTo("active", true)
            .limit(10)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    try {
                        handleFirestoreError(error, OperationType.LIST, "live_events")
                    } catch (t: Throwable) {
                        close(t)
                    }
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    val data = d.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    mapToLiveEvent(d.id, data)
                }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeLiveStock(): Flow<List<LiveStockDropDoc>> = callbackFlow {
        val reg = stockCol
            .whereEqualTo("active", true)
            .limit(20)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    try {
                        handleFirestoreError(error, OperationType.LIST, "live_stock")
                    } catch (t: Throwable) {
                        close(t)
                    }
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { d ->
                    val data = d.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    mapToLiveStock(d.id, data)
                }.orEmpty().sortedByDescending { it.createdAt?.seconds ?: 0L }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun publishLiveEvent(
        adminUid: String,
        title: String,
        subtitle: String,
        versionTag: String,
        holidayTheme: String,
        featuredFighterId: String,
        bonusCoinsMult: Double
    ): Result<Unit> {
        val docRef = eventsCol.document()
        return try {
            docRef.set(
                hashMapOf(
                    "title" to title.trim().ifBlank { "Clash Live Update" }.take(80),
                    "subtitle" to subtitle.trim().ifBlank { "Limited drop & show update rolling out!" }.take(160),
                    "versionTag" to versionTag.trim().ifBlank { "v3.2" }.take(30),
                    "holidayTheme" to holidayTheme.trim().ifBlank { "SEASON 1" }.take(40),
                    "featuredFighterId" to featuredFighterId,
                    "bonusCoinsMult" to bonusCoinsMult.coerceIn(1.0, 5.0),
                    "active" to true,
                    "createdByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.CREATE, "live_events/${docRef.id}") }
            Result.failure(e)
        }
    }

    suspend fun dropRareFighterToStock(
        adminUid: String,
        fighter: FighterConfig,
        priceCoins: Int,
        maxStock: Int,
        updateNote: String
    ): Result<Unit> {
        val docRef = stockCol.document()
        return try {
            val safeStock = maxStock.coerceIn(1, 500)
            docRef.set(
                hashMapOf(
                    "fighterId" to fighter.id,
                    "fighterName" to fighter.name.take(50),
                    "rarity" to fighter.rarity.label.take(30),
                    "priceCoins" to priceCoins.coerceIn(10, 100000),
                    "remainingStock" to safeStock,
                    "maxStock" to safeStock,
                    "updateNote" to updateNote.trim().ifBlank { "Owner Live Drop!" }.take(160),
                    "active" to true,
                    "droppedByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.CREATE, "live_stock/${docRef.id}") }
            Result.failure(e)
        }
    }

    suspend fun claimLiveStockUnit(dropId: String): Result<Unit> {
        val path = "live_stock/$dropId"
        return try {
            db.runTransaction { tx ->
                val ref = stockCol.document(dropId)
                val snap = tx.get(ref)
                val remaining = (snap.getLong("remainingStock") ?: 0L).toInt()
                check(remaining > 0) { "Sold out!" }
                tx.update(
                    ref,
                    hashMapOf<String, Any>(
                        "remainingStock" to (remaining - 1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
            Result.failure(e)
        }
    }

    private fun mapToUserProfile(id: String, data: Map<String, Any>?): UserProfileDoc? {
        if (data == null) return null
        fun intVal(k: String, def: Int) = (data[k] as? Number)?.toInt() ?: def
        fun longVal(k: String, def: Long) = (data[k] as? Number)?.toLong() ?: def
        fun strVal(k: String, def: String) = (data[k] as? String) ?: def
        fun strList(k: String, def: List<String>) =
            (data[k] as? List<*>)?.mapNotNull { it as? String } ?: def

        return UserProfileDoc(
            id = id,
            userId = strVal("userId", id),
            displayName = strVal("displayName", "Challenger"),
            coins = intVal("coins", 450),
            xp = intVal("xp", 0),
            level = intVal("level", 1),
            rankPoints = intVal("rankPoints", 1000),
            totalWins = intVal("totalWins", 0),
            totalKos = intVal("totalKos", 0),
            arcadeClears = intVal("arcadeClears", 0),
            storyChapter = intVal("storyChapter", 0),
            battlePassXp = intVal("battlePassXp", 0),
            battlePassPremium = (data["battlePassPremium"] as? Boolean) ?: false,
            claimedPassTiers = strList("claimedPassTiers", emptyList()),
            ownedFighterIds = strList("ownedFighterIds", listOf("show_rk", "show_kj", "show_benny")),
            ownedAccessories = strList("ownedAccessories", listOf("NONE")),
            ownedMutations = strList("ownedMutations", listOf("NONE")),
            equippedAccessory = strVal("equippedAccessory", "NONE"),
            equippedMutation = strVal("equippedMutation", "NONE"),
            healingPotions = intVal("healingPotions", 2),
            moneyBoostMatches = intVal("moneyBoostMatches", 1),
            strengthBoostMatches = intVal("strengthBoostMatches", 1),
            claimedDailyDay = intVal("claimedDailyDay", 0),
            lastDailyClaimEpochDay = longVal("lastDailyClaimEpochDay", 0L),
            completedQuests = strList("completedQuests", emptyList()),
            claimedEasterEggs = strList("claimedEasterEggs", emptyList()),
            selectedFighterId = strVal("selectedFighterId", "show_rk"),
            selectedStage = strVal("selectedStage", ArenaStage.CYBER_DOJO.name),
            highGraphics = (data["highGraphics"] as? Boolean) ?: true,
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp
        )
    }

    private fun mapToRankedProfile(id: String, data: Map<String, Any>?): RankedProfileDoc? {
        if (data == null) return null
        return RankedProfileDoc(
            id = id,
            userId = (data["userId"] as? String) ?: id,
            fighterName = (data["fighterName"] as? String) ?: "Challenger",
            selectedFighterId = (data["selectedFighterId"] as? String) ?: "show_rk",
            equippedAccessory = (data["equippedAccessory"] as? String) ?: "NONE",
            equippedMutation = (data["equippedMutation"] as? String) ?: "NONE",
            level = (data["level"] as? Number)?.toInt() ?: 1,
            rankPoints = (data["rankPoints"] as? Number)?.toInt() ?: 1000,
            wins = (data["wins"] as? Number)?.toInt() ?: 0,
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp
        )
    }

    private fun mapToDuelMatch(id: String, data: Map<String, Any>?): DuelMatchDoc? {
        if (data == null) return null
        return DuelMatchDoc(
            id = id,
            userId = (data["userId"] as? String) ?: "",
            challengerName = (data["challengerName"] as? String) ?: "Challenger",
            challengerFighterId = (data["challengerFighterId"] as? String) ?: "show_rk",
            opponentUid = (data["opponentUid"] as? String) ?: "",
            opponentName = (data["opponentName"] as? String) ?: "",
            opponentFighterId = (data["opponentFighterId"] as? String) ?: "",
            status = (data["status"] as? String) ?: "OPEN",
            winnerUid = (data["winnerUid"] as? String) ?: "",
            pointsDelta = (data["pointsDelta"] as? Number)?.toInt() ?: 0,
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp
        )
    }

    private fun mapToTradeListing(id: String, data: Map<String, Any>?): TradeListingDoc? {
        if (data == null) return null
        return TradeListingDoc(
            id = id,
            sellerUid = (data["sellerUid"] as? String) ?: "",
            sellerName = (data["sellerName"] as? String) ?: "Trader",
            offeredFighterId = (data["offeredFighterId"] as? String) ?: "",
            offeredItemLabel = (data["offeredItemLabel"] as? String) ?: "",
            askingCoins = (data["askingCoins"] as? Number)?.toInt() ?: 100,
            wantedFighterId = (data["wantedFighterId"] as? String) ?: "",
            status = (data["status"] as? String) ?: "OPEN",
            buyerUid = (data["buyerUid"] as? String) ?: "",
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp
        )
    }

    private fun mapToLiveEvent(id: String, data: Map<String, Any>?): LiveEventDoc? {
        if (data == null) return null
        return LiveEventDoc(
            id = id,
            title = (data["title"] as? String) ?: "",
            subtitle = (data["subtitle"] as? String) ?: "",
            versionTag = (data["versionTag"] as? String) ?: "v3.1",
            holidayTheme = (data["holidayTheme"] as? String) ?: "SEASON 1",
            featuredFighterId = (data["featuredFighterId"] as? String) ?: "show_zavalon",
            bonusCoinsMult = (data["bonusCoinsMult"] as? Number)?.toDouble() ?: 1.5,
            active = (data["active"] as? Boolean) ?: true,
            createdByUid = (data["createdByUid"] as? String) ?: "",
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp
        )
    }

    private fun mapToLiveStock(id: String, data: Map<String, Any>?): LiveStockDropDoc? {
        if (data == null) return null
        return LiveStockDropDoc(
            id = id,
            fighterId = (data["fighterId"] as? String) ?: "",
            fighterName = (data["fighterName"] as? String) ?: "",
            rarity = (data["rarity"] as? String) ?: "Mythic",
            priceCoins = (data["priceCoins"] as? Number)?.toInt() ?: 450,
            remainingStock = (data["remainingStock"] as? Number)?.toInt() ?: 0,
            maxStock = (data["maxStock"] as? Number)?.toInt() ?: 1,
            updateNote = (data["updateNote"] as? String) ?: "",
            active = (data["active"] as? Boolean) ?: true,
            droppedByUid = (data["droppedByUid"] as? String) ?: "",
            createdAt = data["createdAt"] as? Timestamp,
            updatedAt = data["updatedAt"] as? Timestamp
        )
    }
}
