package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MatchRoom
import com.example.data.MultiplayerRepository
import com.example.data.PlayerProfile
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

sealed interface LobbyUiState<out T> {
    data object Loading : LobbyUiState<Nothing>
    data class Success<T>(val data: T) : LobbyUiState<T>
    data class Error(val message: String) : LobbyUiState<Nothing>
}

class MultiplayerViewModel(
    val repository: MultiplayerRepository,
    val currentUserId: String,
    val displayName: String,
) : ViewModel() {

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfile(displayName)
        }
    }

    val profileState: StateFlow<LobbyUiState<PlayerProfile?>> =
        repository.observeProfile(currentUserId)
            .map<PlayerProfile?, LobbyUiState<PlayerProfile?>> { LobbyUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(LobbyUiState.Error(fsError?.message ?: error.message ?: "Could not load profile."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = LobbyUiState.Loading,
            )

    val openLobbiesState: StateFlow<LobbyUiState<List<MatchRoom>>> =
        repository.observeOpenLobbies()
            .map<List<MatchRoom>, LobbyUiState<List<MatchRoom>>> { LobbyUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(LobbyUiState.Error(fsError?.message ?: error.message ?: "Could not load open rooms."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = LobbyUiState.Loading,
            )

    val myMatchesState: StateFlow<LobbyUiState<List<MatchRoom>>> =
        repository.observeMyMatches(currentUserId)
            .map<List<MatchRoom>, LobbyUiState<List<MatchRoom>>> { LobbyUiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(LobbyUiState.Error(fsError?.message ?: error.message ?: "Could not load active matches."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = LobbyUiState.Loading,
            )

    fun createMatch(onCreated: (MatchRoom) -> Unit) {
        createRoomInternal(openLobby = true, onCreated = onCreated)
    }

    fun createPrivateRoom(onCreated: (MatchRoom) -> Unit) {
        createRoomInternal(openLobby = false, onCreated = onCreated)
    }

    private fun createRoomInternal(openLobby: Boolean, onCreated: (MatchRoom) -> Unit) {
        if (_actionBusy.value) return
        _actionBusy.value = true
        _actionError.value = null
        viewModelScope.launch {
            val res = repository.createMatch(displayName, openLobby = openLobby)
            _actionBusy.value = false
            res.onSuccess(onCreated)
                .onFailure { _actionError.value = it.message ?: "Could not create room." }
        }
    }

    fun cancelWaitingRoom(room: MatchRoom, onDone: () -> Unit = {}) {
        if (_actionBusy.value) return
        _actionBusy.value = true
        _actionError.value = null
        viewModelScope.launch {
            val res = repository.abandonOrDeleteMatch(room)
            _actionBusy.value = false
            res.onSuccess { onDone() }
                .onFailure { _actionError.value = it.message ?: "Could not cancel room." }
        }
    }

    fun joinMatchById(matchId: String, onJoined: (MatchRoom) -> Unit) {
        if (_actionBusy.value) return
        _actionBusy.value = true
        _actionError.value = null
        viewModelScope.launch {
            val res = repository.joinMatchById(matchId, displayName)
            _actionBusy.value = false
            res.onSuccess(onJoined)
                .onFailure { _actionError.value = it.message ?: "Could not join room." }
        }
    }

    fun joinMatchByCode(code: String, onJoined: (MatchRoom) -> Unit) {
        if (_actionBusy.value) return
        _actionBusy.value = true
        _actionError.value = null
        viewModelScope.launch {
            val res = repository.joinMatchByCode(code, displayName)
            _actionBusy.value = false
            res.onSuccess(onJoined)
                .onFailure { _actionError.value = it.message ?: "No room found for that code." }
        }
    }

    fun clearError() {
        _actionError.value = null
    }
}
