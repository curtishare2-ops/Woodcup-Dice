package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MatchRoom
import com.example.data.MatchStatus
import com.example.data.MultiplayerRepository
import com.example.game.GameMode
import com.example.game.MatchUiState
import com.example.game.PlayerScorecard
import com.example.game.ScoreCategory
import com.example.game.YahtzeeEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class GameViewModel(
    private val repository: MultiplayerRepository? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MatchUiState())
    val uiState: StateFlow<MatchUiState> = _uiState.asStateFlow()

    private var botTurnJob: Job? = null
    private var matchObserveJob: Job? = null
    private var activeRoom: MatchRoom? = null
    private var lastSeenRollNonce: Long = 0L
    private var lastSubmittedRollNonce: Long = 0L
    private var outcomeRecorded: Boolean = false
    private var rollAnimDeferred: CompletableDeferred<Unit>? = null

    fun startOfflineMatch(playerName: String, opponentName: String = "Bot 1") {
        cancelActiveJobs()
        activeRoom = null
        lastSeenRollNonce = 0L
        lastSubmittedRollNonce = 0L
        outcomeRecorded = false
        val cleanName = playerName.trim().take(24).ifBlank { "Player" }
        val cleanOpponent = opponentName.trim().take(24).ifBlank { "Bot 1" }
        _uiState.update { prev ->
            MatchUiState(
                mode = GameMode.OFFLINE_BOT,
                localName = cleanName,
                opponentName = cleanOpponent,
                localUid = "local_player",
                opponentUid = "bot_1",
                isLocalHost = true,
                isMyTurn = true,
                roundNumber = 1,
                rollsLeft = 3,
                diceValues = listOf(1, 2, 3, 4, 5),
                heldMask = List(5) { false },
                hasRolledThisTurn = false,
                resetCommandId = prev.resetCommandId + 1L,
                statusBanner = "Tap Roll Dice to begin Round 1",
            )
        }
    }

    fun startMultiplayerMatch(
        matchId: String,
        localUid: String,
        localDisplayName: String,
        repo: MultiplayerRepository,
    ) {
        cancelActiveJobs()
        activeRoom = null
        lastSeenRollNonce = -1L
        lastSubmittedRollNonce = 0L
        outcomeRecorded = false

        val cleanLocal = localDisplayName.trim().take(24).ifBlank { "Player" }
        _uiState.update { prev ->
            MatchUiState(
                mode = GameMode.MULTIPLAYER,
                matchId = matchId,
                localName = cleanLocal,
                opponentName = "Waiting…",
                localUid = localUid,
                opponentUid = "",
                isWaitingForOpponent = true,
                isMyTurn = false,
                resetCommandId = prev.resetCommandId + 1L,
                statusBanner = "Connecting to table…",
            )
        }

        matchObserveJob = viewModelScope.launch {
            repo.observeMatch(matchId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(errorMessage = fsError?.message ?: error.message ?: "Lost connection to match.")
                    }
                }
                .collect { room ->
                    if (room == null) {
                        _uiState.update {
                            it.copy(
                                isAbandoned = true,
                                statusBanner = "Host closed this lobby room.",
                            )
                        }
                        return@collect
                    }
                    applyRemoteRoom(room, localUid, cleanLocal, repo)
                }
        }
    }

    private fun applyRemoteRoom(
        room: MatchRoom,
        localUid: String,
        localFallbackName: String,
        repo: MultiplayerRepository,
    ) {
        activeRoom = room
        val isHost = room.hostId == localUid
        val localName = if (isHost) room.hostName else (room.guestName ?: localFallbackName)
        val opponentName = if (isHost) (room.guestName ?: "Waiting…") else room.hostName
        val opponentUid = if (isHost) (room.guestId ?: "") else room.hostId
        val localCard = if (isHost) room.toHostScorecard() else room.toGuestScorecard()
        val opponentCard = if (isHost) room.toGuestScorecard() else room.toHostScorecard()
        val status = room.statusEnum()
        val isMyTurn = status == MatchStatus.ACTIVE && room.currentTurnUid == localUid
        val rollsLeft = room.rollsLeft.toInt().coerceIn(0, 3)
        val dice = room.diceInts()
        val held = room.heldBools()
        val hasRolled = rollsLeft < 3
        val lastCat = ScoreCategory.fromKey(room.lastScoredCategory)
        val lastByLocal = room.lastScoredByUid?.let { it == localUid }

        val firstSnapshot = lastSeenRollNonce < 0L
        val remoteRollTriggered = !firstSnapshot &&
            room.rollNonce > lastSeenRollNonce &&
            room.rollNonce != lastSubmittedRollNonce

        lastSeenRollNonce = room.rollNonce

        val prev = _uiState.value
        val diceOrHeldChanged = !firstSnapshot &&
            (prev.diceValues != dice || prev.heldMask != held)

        val banner = when (status) {
            MatchStatus.WAITING -> "Room ${room.roomCode} • Waiting for an opponent"
            MatchStatus.ABANDONED -> "Opponent left the table."
            MatchStatus.FINISHED -> when {
                localCard.grandTotal > opponentCard.grandTotal -> "Victory! You outscored $opponentName"
                localCard.grandTotal < opponentCard.grandTotal -> "$opponentName takes the match"
                else -> "It's a tie! Well played"
            }
            MatchStatus.ACTIVE -> when {
                isMyTurn && !hasRolled -> "Your turn • Tap Roll Dice ($rollsLeft left)"
                isMyTurn && rollsLeft > 0 -> "Tap dice to hold • $rollsLeft roll${if (rollsLeft == 1) "" else "s"} left"
                isMyTurn -> "Pick a category on your scorecard"
                else -> "$opponentName is playing…"
            }
        }

        val isGameOver = status == MatchStatus.FINISHED
        val localWon: Boolean? = if (isGameOver) {
            when {
                localCard.grandTotal > opponentCard.grandTotal -> true
                localCard.grandTotal < opponentCard.grandTotal -> false
                else -> null
            }
        } else null

        val celebrateFive = remoteRollTriggered && YahtzeeEngine.isWoodenFive(dice)

        _uiState.update { cur ->
            cur.copy(
                mode = GameMode.MULTIPLAYER,
                matchId = room.id,
                roomCode = room.roomCode,
                isWaitingForOpponent = status == MatchStatus.WAITING,
                localName = localName,
                opponentName = opponentName,
                localUid = localUid,
                opponentUid = opponentUid,
                isLocalHost = isHost,
                isMyTurn = isMyTurn,
                roundNumber = room.roundNumber.toInt().coerceIn(1, 13),
                rollsLeft = rollsLeft,
                diceValues = dice,
                heldMask = held,
                hasRolledThisTurn = hasRolled,
                localScorecard = localCard,
                opponentScorecard = opponentCard,
                lastScoredCategory = lastCat,
                lastScoredPoints = room.lastScoredPoints?.toInt(),
                lastScoredByLocal = lastByLocal,
                statusBanner = banner,
                isGameOver = isGameOver,
                isAbandoned = status == MatchStatus.ABANDONED,
                isLocalWinner = localWon,
                winnerLabel = when (localWon) {
                    true -> "$localName Wins!"
                    false -> "$opponentName Wins!"
                    null -> if (isGameOver) "Draw Match!" else ""
                },
                rollCommandId = if (remoteRollTriggered) cur.rollCommandId + 1L else cur.rollCommandId,
                rollIsOpponent = if (remoteRollTriggered) true else cur.rollIsOpponent,
                isRollingAnimation = if (remoteRollTriggered) true else cur.isRollingAnimation,
                syncCommandId = if (firstSnapshot || (diceOrHeldChanged && !remoteRollTriggered)) {
                    cur.syncCommandId + 1L
                } else cur.syncCommandId,
                syncInstant = firstSnapshot || !hasRolled,
                celebrateCommandId = if (celebrateFive) cur.celebrateCommandId + 1L else cur.celebrateCommandId,
            )
        }

        if (isGameOver && !outcomeRecorded) {
            outcomeRecorded = true
            viewModelScope.launch {
                repo.recordMatchOutcome(
                    score = localCard.grandTotal,
                    won = localWon == true,
                    displayName = localName,
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Player Actions (Tap Roll, Tap Die / Cup, Score Category, Leave Match)
    // -------------------------------------------------------------------------

    fun onRollClicked() {
        val state = _uiState.value
        if (!state.isMyTurn || state.isRollingAnimation || state.rollsLeft <= 0 || state.isGameOver || state.isWaitingForOpponent) {
            return
        }
        val nextDice = YahtzeeEngine.rollFiveDice(state.diceValues, state.heldMask)
        val nextRolls = state.rollsLeft - 1
        val isFive = YahtzeeEngine.isWoodenFive(nextDice)

        _uiState.update { cur ->
            cur.copy(
                diceValues = nextDice,
                rollsLeft = nextRolls,
                hasRolledThisTurn = true,
                isRollingAnimation = true,
                rollCommandId = cur.rollCommandId + 1L,
                rollIsOpponent = false,
                statusBanner = "Rolling…",
                errorMessage = null,
            )
        }

        if (state.mode == GameMode.MULTIPLAYER) {
            val room = activeRoom ?: return
            val repo = repository ?: return
            val nextNonce = room.rollNonce + 1L
            lastSubmittedRollNonce = nextNonce
            viewModelScope.launch {
                val res = repo.updateTurnDice(
                    matchId = room.id,
                    diceValues = nextDice,
                    heldMask = state.heldMask,
                    rollsLeft = nextRolls,
                    rollNonce = nextNonce,
                )
                if (res.isFailure) {
                    _uiState.update {
                        it.copy(errorMessage = res.exceptionOrNull()?.message ?: "Could not sync roll.")
                    }
                }
            }
        }

        // Wait briefly for roll completion notification (fallback timeout if needed)
        rollAnimDeferred?.cancel()
        val deferred = CompletableDeferred<Unit>()
        rollAnimDeferred = deferred
        viewModelScope.launch {
            withTimeoutOrNull(4200L) { deferred.await() }
            if (_uiState.value.isRollingAnimation && _uiState.value.isMyTurn) {
                onRollAnimationComplete()
            }
        }
        if (isFive) {
            viewModelScope.launch {
                delay(2200L)
                _uiState.update { it.copy(celebrateCommandId = it.celebrateCommandId + 1L) }
            }
        }
    }

    fun onToggleHold(index: Int) {
        val state = _uiState.value
        if (index !in 0..4) return
        if (!state.isMyTurn || !state.hasRolledThisTurn || state.rollsLeft <= 0 || state.isRollingAnimation || state.isGameOver) {
            return
        }
        val nextHeld = state.heldMask.toMutableList().apply { this[index] = !this[index] }
        _uiState.update { cur ->
            cur.copy(
                heldMask = nextHeld,
                syncCommandId = cur.syncCommandId + 1L,
                syncInstant = false,
            )
        }

        if (state.mode == GameMode.MULTIPLAYER) {
            val room = activeRoom ?: return
            val repo = repository ?: return
            viewModelScope.launch {
                repo.updateTurnDice(
                    matchId = room.id,
                    diceValues = state.diceValues,
                    heldMask = nextHeld,
                    rollsLeft = state.rollsLeft,
                    rollNonce = room.rollNonce,
                )
            }
        }
    }

    fun onRollAnimationComplete() {
        rollAnimDeferred?.complete(Unit)
        val state = _uiState.value
        if (!state.isRollingAnimation) return

        val isFive = YahtzeeEngine.isWoodenFive(state.diceValues)
        val nextBanner = when {
            !state.isMyTurn -> "${state.opponentName} rolled…"
            isFive -> "WOODCUP FIVE! Pick a category on your scorecard!"
            state.rollsLeft > 0 -> "Tap dice to hold • ${state.rollsLeft} roll${if (state.rollsLeft == 1) "" else "s"} left"
            else -> "Final roll! Choose a category to score"
        }

        _uiState.update { cur ->
            cur.copy(
                isRollingAnimation = false,
                statusBanner = nextBanner,
            )
        }
    }

    fun onSelectCategory(category: ScoreCategory) {
        val state = _uiState.value
        if (!state.isMyTurn || !state.hasRolledThisTurn || state.isRollingAnimation || state.isGameOver) {
            return
        }
        if (state.localScorecard.scores.containsKey(category)) return

        val earnedPoints = YahtzeeEngine.calculateScore(category, state.diceValues, state.localScorecard)
        val bonusTriggered = YahtzeeEngine.qualifiesForFiveBonus(state.diceValues, state.localScorecard)
        val updatedLocal = state.localScorecard.copy(
            scores = state.localScorecard.scores + (category to earnedPoints),
            fiveBonusCount = state.localScorecard.fiveBonusCount + if (bonusTriggered) 1 else 0,
        )

        if (state.mode == GameMode.OFFLINE_BOT) {
            _uiState.update { cur ->
                cur.copy(
                    localScorecard = updatedLocal,
                    isMyTurn = false,
                    hasRolledThisTurn = false,
                    rollsLeft = 3,
                    heldMask = List(5) { false },
                    lastScoredCategory = category,
                    lastScoredPoints = earnedPoints,
                    lastScoredByLocal = true,
                    syncCommandId = cur.syncCommandId + 1L,
                    syncInstant = false,
                    celebrateCommandId = if (earnedPoints >= 40 || bonusTriggered) cur.celebrateCommandId + 1L else cur.celebrateCommandId,
                    statusBanner = if (bonusTriggered) {
                        "Bonus +100 & +$earnedPoints in ${category.displayName}!"
                    } else {
                        "Scored $earnedPoints in ${category.displayName}"
                    },
                )
            }
            launchBotTurn()
        } else {
            val room = activeRoom ?: return
            val repo = repository ?: return
            val isHost = room.hostId == state.localUid
            val hostCard = if (isHost) updatedLocal else room.toHostScorecard()
            val guestCard = if (isHost) room.toGuestScorecard() else updatedLocal
            val allComplete = hostCard.isComplete && guestCard.isComplete
            val nextTurnUid = if (allComplete) state.localUid else state.opponentUid.ifBlank { state.localUid }
            val nextRound = if (!isHost && !allComplete) {
                (room.roundNumber.toInt() + 1).coerceAtMost(13)
            } else {
                room.roundNumber.toInt()
            }
            val winnerUid = if (allComplete) {
                when {
                    hostCard.grandTotal > guestCard.grandTotal -> room.hostId
                    guestCard.grandTotal > hostCard.grandTotal -> room.guestId
                    else -> null
                }
            } else null

            _uiState.update { cur ->
                cur.copy(
                    localScorecard = updatedLocal,
                    isMyTurn = false,
                    hasRolledThisTurn = false,
                    rollsLeft = 3,
                    heldMask = List(5) { false },
                    lastScoredCategory = category,
                    lastScoredPoints = earnedPoints,
                    lastScoredByLocal = true,
                    syncCommandId = cur.syncCommandId + 1L,
                    syncInstant = false,
                    celebrateCommandId = if (earnedPoints >= 40 || bonusTriggered) cur.celebrateCommandId + 1L else cur.celebrateCommandId,
                    statusBanner = "Scored $earnedPoints in ${category.displayName}",
                )
            }

            viewModelScope.launch {
                val res = repo.submitScore(
                    matchId = room.id,
                    isHostScoring = isHost,
                    hostCard = hostCard,
                    guestCard = guestCard,
                    nextTurnUid = nextTurnUid,
                    nextRound = nextRound,
                    category = category,
                    points = earnedPoints,
                    isFinished = allComplete,
                    winnerUid = winnerUid,
                )
                if (res.isFailure) {
                    _uiState.update {
                        it.copy(errorMessage = res.exceptionOrNull()?.message ?: "Could not submit score.")
                    }
                }
            }
        }
    }

    private fun launchBotTurn() {
        botTurnJob?.cancel()
        botTurnJob = viewModelScope.launch {
            delay(950L)

            var botCard = _uiState.value.opponentScorecard
            if (botCard.isComplete) {
                finishOfflineMatch()
                return@launch
            }

            var currentDice = listOf(1, 2, 3, 4, 5)
            var currentHeld = List(5) { false }
            var rollsLeft = 3

            while (rollsLeft > 0) {
                _uiState.update {
                    it.copy(
                        statusBanner = if (rollsLeft == 3) "Bot 1 is shaking the cup…" else "Bot 1 rolls again…",
                    )
                }
                val rolledDice = YahtzeeEngine.rollFiveDice(currentDice, currentHeld)
                currentDice = rolledDice
                rollsLeft--

                val animDone = CompletableDeferred<Unit>()
                rollAnimDeferred = animDone
                _uiState.update { cur ->
                    cur.copy(
                        diceValues = currentDice,
                        heldMask = currentHeld,
                        rollsLeft = rollsLeft,
                        hasRolledThisTurn = true,
                        isRollingAnimation = true,
                        rollCommandId = cur.rollCommandId + 1L,
                        rollIsOpponent = true,
                    )
                }

                // Wait for the 6-phase 3D cup scoop, shake, dump & tumble animation to settle
                withTimeoutOrNull(4200L) { animDone.await() }
                if (_uiState.value.isRollingAnimation) {
                    _uiState.update { it.copy(isRollingAnimation = false) }
                }

                // Pause ~1.1s so the player can clearly read Bot 1's dice
                delay(1100L)

                if (rollsLeft == 0) break

                val nextHeld = YahtzeeEngine.chooseBotHolds(currentDice, botCard, rollsLeft)
                if (nextHeld.all { it }) {
                    _uiState.update { it.copy(statusBanner = "Bot 1 stands pat!") }
                    delay(650L)
                    break
                }

                currentHeld = nextHeld
                val heldCount = currentHeld.count { it }
                _uiState.update { cur ->
                    cur.copy(
                        heldMask = currentHeld,
                        syncCommandId = cur.syncCommandId + 1L,
                        syncInstant = false,
                        statusBanner = if (heldCount > 0) {
                            "Bot 1 holds $heldCount ${if (heldCount == 1) "die" else "dice"}…"
                        } else {
                            "Bot 1 re-rolls all five…"
                        },
                    )
                }
                delay(880L)
            }

            // Pick and highlight Bot 1's chosen category
            val chosen = YahtzeeEngine.chooseBotCategory(currentDice, botCard)
            val pts = YahtzeeEngine.calculateScore(chosen, currentDice, botCard)
            val botBonus = YahtzeeEngine.qualifiesForFiveBonus(currentDice, botCard)
            botCard = botCard.copy(
                scores = botCard.scores + (chosen to pts),
                fiveBonusCount = botCard.fiveBonusCount + if (botBonus) 1 else 0,
            )

            _uiState.update { cur ->
                cur.copy(
                    opponentScorecard = botCard,
                    lastScoredCategory = chosen,
                    lastScoredPoints = pts,
                    lastScoredByLocal = false,
                    celebrateCommandId = if (pts == 50 || botBonus) cur.celebrateCommandId + 1L else cur.celebrateCommandId,
                    statusBanner = if (botBonus) {
                        "Bot 1 rolled a bonus Woodcup Five! (+100 & $pts)"
                    } else {
                        "Bot 1 scored $pts in ${chosen.displayName}"
                    },
                )
            }

            delay(1350L)

            if (_uiState.value.localScorecard.isComplete && botCard.isComplete) {
                finishOfflineMatch()
            } else {
                val nextRound = (_uiState.value.roundNumber + 1).coerceAtMost(13)
                _uiState.update { cur ->
                    cur.copy(
                        isMyTurn = true,
                        roundNumber = nextRound,
                        rollsLeft = 3,
                        hasRolledThisTurn = false,
                        heldMask = List(5) { false },
                        syncCommandId = cur.syncCommandId + 1L,
                        syncInstant = false,
                        statusBanner = "Round $nextRound • Your turn to roll",
                    )
                }
            }
        }
    }

    private fun finishOfflineMatch() {
        val state = _uiState.value
        val localTotal = state.localScorecard.grandTotal
        val oppTotal = state.opponentScorecard.grandTotal
        val localWon: Boolean? = when {
            localTotal > oppTotal -> true
            localTotal < oppTotal -> false
            else -> null
        }
        _uiState.update { cur ->
            cur.copy(
                isGameOver = true,
                isMyTurn = false,
                isLocalWinner = localWon,
                celebrateCommandId = if (localWon == true) cur.celebrateCommandId + 1L else cur.celebrateCommandId,
                winnerLabel = when (localWon) {
                    true -> "${cur.localName} Wins!"
                    false -> "${cur.opponentName} Wins!"
                    null -> "It's a Tie!"
                },
                statusBanner = "Match complete • $localTotal to $oppTotal",
            )
        }
    }

    fun leaveMatch(onDone: () -> Unit) {
        val room = activeRoom
        val repo = repository
        val mode = _uiState.value.mode
        cancelActiveJobs()
        if (mode == GameMode.MULTIPLAYER && room != null && repo != null) {
            viewModelScope.launch {
                repo.abandonOrDeleteMatch(room)
                resetState()
                onDone()
            }
        } else {
            resetState()
            onDone()
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun resetState() {
        activeRoom = null
        lastSeenRollNonce = 0L
        lastSubmittedRollNonce = 0L
        outcomeRecorded = false
        _uiState.update { prev ->
            MatchUiState(resetCommandId = prev.resetCommandId + 1L)
        }
    }

    private fun cancelActiveJobs() {
        botTurnJob?.cancel()
        botTurnJob = null
        matchObserveJob?.cancel()
        matchObserveJob = null
        rollAnimDeferred?.cancel()
        rollAnimDeferred = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelActiveJobs()
    }
}
