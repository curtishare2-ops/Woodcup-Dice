package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FriendEntry
import com.example.data.FriendLookupFeedback
import com.example.data.FriendPresence
import com.example.data.GameInvite
import com.example.data.MatchRoom
import com.example.data.MultiplayerRepository
import com.example.data.SocialRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OutgoingInviteRoom(
    val matchId: String,
    val roomCode: String,
    val friendName: String,
    val friendCode: String,
    val isPreviewMode: Boolean,
)

class SocialViewModel(
    val socialRepository: SocialRepository,
    private val multiplayerRepository: MultiplayerRepository?,
    val currentUserId: String,
    val displayName: String,
    val email: String? = null,
) : ViewModel() {

    val isPreviewMode: Boolean get() = socialRepository.isPreviewMode
    val friendCode: String get() = socialRepository.localFriendCode

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _lookupFeedback = MutableStateFlow<FriendLookupFeedback?>(null)
    val lookupFeedback: StateFlow<FriendLookupFeedback?> = _lookupFeedback.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _pendingOutgoingInvite = MutableStateFlow<OutgoingInviteRoom?>(null)
    val pendingOutgoingInvite: StateFlow<OutgoingInviteRoom?> = _pendingOutgoingInvite.asStateFlow()

    val friends: StateFlow<List<FriendEntry>> =
        socialRepository.observeFriends(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
            )

    val incomingInvites: StateFlow<List<GameInvite>> =
        socialRepository.observeIncomingInvites(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList(),
            )

    init {
        if (!isPreviewMode) {
            viewModelScope.launch {
                socialRepository.publishPresence(
                    displayName = displayName,
                    email = email,
                    presence = FriendPresence.ONLINE,
                )
            }
        }
    }

    fun sendFriendRequest(query: String, onAddedOrSent: (() -> Unit)? = null) {
        if (_busy.value) return
        _busy.value = true
        _lookupFeedback.value = null
        viewModelScope.launch {
            val feedback = socialRepository.sendFriendRequest(
                query = query,
                myDisplayName = displayName,
                myEmail = email,
            )
            _busy.value = false
            _lookupFeedback.value = feedback
            if (feedback is FriendLookupFeedback.Added || feedback is FriendLookupFeedback.RequestSent) {
                onAddedOrSent?.invoke()
            }
        }
    }

    fun acceptRequest(entry: FriendEntry) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val res = socialRepository.acceptFriendRequest(entry.friendshipId)
            _busy.value = false
            res.onSuccess {
                _lookupFeedback.value = FriendLookupFeedback.Accepted(entry.displayName)
                _toastMessage.value = "You and ${entry.displayName} are now friends!"
            }.onFailure {
                _toastMessage.value = it.message ?: "Could not accept request."
            }
        }
    }

    fun declineOrRemove(entry: FriendEntry) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val res = socialRepository.removeOrDeclineFriendship(entry.friendshipId)
            _busy.value = false
            res.onFailure {
                _toastMessage.value = it.message ?: "Could not update friend list."
            }
        }
    }

    /**
     * Creates (or reuses) a private waiting room and sends a game invite to [friend].
     * Always opens a wooden waiting card showing the friend's name.
     */
    fun inviteFriendToGame(
        friend: FriendEntry,
        existingWaitingRoom: MatchRoom?,
        onRoomReady: (MatchRoom) -> Unit,
    ) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            if (isPreviewMode || multiplayerRepository == null) {
                val previewRoom = existingWaitingRoom ?: MatchRoom(
                    id = "preview_room_${System.currentTimeMillis()}",
                    hostId = currentUserId,
                    hostName = displayName,
                    memberUids = listOf(currentUserId),
                    status = "waiting",
                    roomCode = "WD${(1000..9999).random()}",
                    openLobby = false,
                    currentTurnUid = currentUserId,
                )
                socialRepository.sendGameInvite(friend, previewRoom.id, previewRoom.roomCode, displayName)
                _busy.value = false
                _pendingOutgoingInvite.value = OutgoingInviteRoom(
                    matchId = previewRoom.id,
                    roomCode = previewRoom.roomCode,
                    friendName = friend.displayName,
                    friendCode = friend.friendCode,
                    isPreviewMode = true,
                )
                _toastMessage.value = "Invite sent to ${friend.displayName} • Code ${previewRoom.roomCode}"
                onRoomReady(previewRoom)
                return@launch
            }

            val roomResult = if (existingWaitingRoom != null) {
                Result.success(existingWaitingRoom)
            } else {
                multiplayerRepository.createMatch(displayName, openLobby = false)
            }
            val room = roomResult.getOrNull()
            if (room == null) {
                _busy.value = false
                _toastMessage.value = roomResult.exceptionOrNull()?.message ?: "Could not create private room."
                return@launch
            }

            val inviteRes = socialRepository.sendGameInvite(
                friend = friend,
                matchId = room.id,
                roomCode = room.roomCode,
                myDisplayName = displayName,
            )
            _busy.value = false
            inviteRes.onSuccess {
                _pendingOutgoingInvite.value = OutgoingInviteRoom(
                    matchId = room.id,
                    roomCode = room.roomCode,
                    friendName = friend.displayName,
                    friendCode = friend.friendCode,
                    isPreviewMode = false,
                )
                _toastMessage.value = "Invite sent to ${friend.displayName}! Room ${room.roomCode}"
                onRoomReady(room)
            }.onFailure {
                _toastMessage.value = it.message ?: "Could not send invite."
            }
        }
    }

    fun cancelOutgoingInvite() {
        _pendingOutgoingInvite.value = null
    }

    fun acceptInvite(
        invite: GameInvite,
        onEnterMatch: (MatchRoom) -> Unit,
        onPlayDemoMatch: (String) -> Unit,
        onRequireSignIn: () -> Unit,
    ) {
        if (_busy.value) return
        if (isPreviewMode || multiplayerRepository == null) {
            viewModelScope.launch {
                socialRepository.respondToInvite(invite.id, accept = true)
                onPlayDemoMatch(invite.fromName)
            }
            return
        }
        _busy.value = true
        viewModelScope.launch {
            val joinRes = multiplayerRepository.joinMatchById(invite.matchId, displayName)
            socialRepository.respondToInvite(invite.id, accept = joinRes.isSuccess)
            _busy.value = false
            joinRes.onSuccess(onEnterMatch)
                .onFailure {
                    _toastMessage.value = it.message ?: "That room is no longer available."
                }
        }
    }

    fun declineInvite(invite: GameInvite) {
        viewModelScope.launch {
            socialRepository.respondToInvite(invite.id, accept = false)
        }
    }

    fun clearFeedback() {
        _lookupFeedback.value = null
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}
