package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.DownloadStatus
import com.example.data.Episode
import com.example.data.FlixoraRepository
import com.example.data.MediaContent
import com.example.data.Season
import com.example.data.SocialSettings
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WatchProgress
import com.example.data.enqueueMediaDownload
import com.example.data.extractFirestoreRootError
import com.example.data.isQuotaExceeded
import com.example.data.isVerifiedAdminEmail
import com.example.data.observeDownloadProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActivePlayback(
    val contentId: String,
    val title: String,
    val subtitle: String,
    val posterUrl: String,
    val type: String,
    val streamUrl: String,
    val downloadUrl: String,
    val episodeId: String = "",
    val episodeLabel: String = "",
    val startPositionMs: Long = 0L
)

class FlixoraViewModel(
    private val repository: FlixoraRepository,
    val currentUserId: String,
    val currentUserEmail: String?,
    val isEmailVerified: Boolean
) : ViewModel() {

    val isAdmin: Boolean = isVerifiedAdminEmail(currentUserEmail, isEmailVerified) &&
        currentUserEmail.equals(ADMIN_EMAIL, ignoreCase = true)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _downloadStates = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadStatus>> = _downloadStates.asStateFlow()

    private val _activePlayback = MutableStateFlow<ActivePlayback?>(null)
    val activePlayback: StateFlow<ActivePlayback?> = _activePlayback.asStateFlow()

    private val _usernameCheckState = MutableStateFlow<Boolean?>(null)
    val usernameAvailable: StateFlow<Boolean?> = _usernameCheckState.asStateFlow()

    // --- Real-Time Firestore Streams with Two-Tier CancellationException Unwrapping ---
    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            emit(UiState.Error(friendlyError(root)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val contentState: StateFlow<UiState<List<MediaContent>>> = repository.observeContent()
        .map<List<MediaContent>, UiState<List<MediaContent>>> { UiState.Success(it) }
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            emit(UiState.Error(friendlyError(root)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val seasonsState: StateFlow<UiState<List<Season>>> = repository.observeAllSeasons()
        .map<List<Season>, UiState<List<Season>>> { UiState.Success(it) }
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            emit(UiState.Error(friendlyError(root)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val episodesState: StateFlow<UiState<List<Episode>>> = repository.observeAllEpisodes()
        .map<List<Episode>, UiState<List<Episode>>> { UiState.Success(it) }
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            emit(UiState.Error(friendlyError(root)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val membersState: StateFlow<UiState<List<UserProfile>>> = repository.observeAllMembers()
        .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            emit(UiState.Error(friendlyError(root)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val socialSettingsState: StateFlow<SocialSettings> = repository.observeSocialSettings()
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            emit(SocialSettings())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SocialSettings())

    val watchProgressState: StateFlow<List<WatchProgress>> = repository.observeWatchProgress(currentUserId)
        .catch { error ->
            val root = extractFirestoreRootError(error) ?: throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    // --- Helper for User Messages ---
    private fun friendlyError(error: Throwable): String {
        return if (isQuotaExceeded(error)) {
            "Daily database quota reached. Please try again tomorrow."
        } else {
            error.localizedMessage ?: "Something went wrong. Please try again."
        }
    }

    fun emitMessage(msg: String) {
        _events.tryEmit(msg)
    }

    // --- Playback Control ---
    fun startPlayback(playback: ActivePlayback) {
        _activePlayback.value = playback
    }

    fun stopPlayback() {
        _activePlayback.value = null
    }

    fun savePlaybackProgress(playback: ActivePlayback, positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        viewModelScope.launch {
            repository.saveWatchProgress(
                contentId = playback.contentId,
                title = playback.title,
                posterUrl = playback.posterUrl,
                type = playback.type,
                episodeId = playback.episodeId,
                episodeLabel = playback.episodeLabel,
                positionMs = positionMs,
                durationMs = durationMs
            )
        }
    }

    // --- Download Manager Control (keyed uniquely per Movie or Episode ID) ---
    fun startDownload(context: Context, itemKey: String, url: String, title: String) {
        val (downloadId, message) = enqueueMediaDownload(context, url, title)
        emitMessage(message)
        if (downloadId == null) {
            _downloadStates.update {
                it + (itemKey to DownloadStatus(
                    failed = url.isBlank(),
                    isCompleted = false,
                    message = message
                ))
            }
            return
        }
        _downloadStates.update {
            it + (itemKey to DownloadStatus(isDownloading = true, progressPercent = 0, message = "Starting..."))
        }
        viewModelScope.launch {
            try {
                observeDownloadProgress(context, downloadId).collect { status ->
                    _downloadStates.update { it + (itemKey to status) }
                    if (status.isCompleted) emitMessage("Download complete: $title")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _downloadStates.update {
                    it + (itemKey to DownloadStatus(failed = true, message = "Download error"))
                }
            }
        }
    }

    // --- Profile Operations ---
    fun checkUsernameAvailability(username: String) {
        val trimmed = username.trim()
        if (trimmed.length < 3 || !Regex("^[a-zA-Z0-9._]{3,30}$").matches(trimmed)) {
            _usernameCheckState.value = false
            return
        }
        viewModelScope.launch {
            val result = repository.isUsernameAvailable(trimmed, currentUserId)
            _usernameCheckState.value = result.getOrNull()
        }
    }

    fun clearUsernameCheck() {
        _usernameCheckState.value = null
    }

    fun createProfile(
        fullName: String,
        username: String,
        profilePic: String,
        bio: String,
        instagramLink: String,
        telegramLink: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createProfile(fullName, username, profilePic, bio, instagramLink, telegramLink)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Welcome to FLIXORA!")
                onSuccess()
            }.onFailure { err ->
                emitMessage(friendlyError(err))
            }
        }
    }

    fun updateProfile(
        existing: UserProfile,
        fullName: String,
        username: String,
        profilePic: String,
        bio: String,
        instagramLink: String,
        telegramLink: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfile(existing, fullName, username, profilePic, bio, instagramLink, telegramLink)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Profile updated.")
                onSuccess()
            }.onFailure { err ->
                emitMessage(friendlyError(err))
            }
        }
    }

    // --- Admin Member Management ---
    fun setMemberBlocked(targetUid: String, blocked: Boolean) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.setMemberBlocked(targetUid, blocked)
            _isBusy.value = false
            res.onSuccess {
                emitMessage(if (blocked) "Member blocked." else "Member unblocked.")
            }.onFailure { emitMessage(friendlyError(it)) }
        }
    }

    fun deleteMember(member: UserProfile) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteMemberAccount(member)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Member account removed.")
            }.onFailure { emitMessage(friendlyError(it)) }
        }
    }

    // --- Admin Content Management ---
    fun saveContent(
        existingId: String?,
        title: String,
        type: String,
        posterUrl: String,
        bannerUrl: String,
        description: String,
        releaseYear: Long,
        genre: String,
        duration: String,
        category: String,
        streamUrl: String,
        downloadUrl: String,
        featured: Boolean,
        trending: Boolean,
        popular: Boolean,
        onSuccess: (String) -> Unit = {}
    ) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveContent(
                existingId, title, type, posterUrl, bannerUrl, description,
                releaseYear, genre, duration, category, streamUrl, downloadUrl,
                featured, trending, popular
            )
            _isBusy.value = false
            res.onSuccess { id ->
                emitMessage(if (existingId.isNullOrBlank()) "Content published!" else "Content updated!")
                onSuccess(id)
            }.onFailure { emitMessage(friendlyError(it)) }
        }
    }

    fun deleteContent(contentId: String, onSuccess: () -> Unit = {}) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteContent(contentId)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Content deleted.")
                onSuccess()
            }.onFailure { emitMessage(friendlyError(it)) }
        }
    }

    // --- Admin Seasons & Episodes Management ---
    fun addSeason(contentId: String, seasonNumber: Long, seasonTitle: String = "", onSuccess: () -> Unit = {}) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addSeason(contentId, seasonNumber, seasonTitle)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Season $seasonNumber added.")
                onSuccess()
            }.onFailure { emitMessage(friendlyError(it)) }
        }
    }

    fun deleteSeason(seasonId: String) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteSeason(seasonId)
            _isBusy.value = false
            res.onSuccess { emitMessage("Season removed.") }
                .onFailure { emitMessage(friendlyError(it)) }
        }
    }

    fun saveEpisode(
        existingId: String?,
        contentId: String,
        seasonId: String,
        seasonNumber: Long,
        episodeNumber: Long,
        episodeTitle: String,
        episodePoster: String,
        episodeDescription: String,
        streamUrl: String,
        downloadUrl: String,
        duration: String,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveEpisode(
                existingId, contentId, seasonId, seasonNumber, episodeNumber,
                episodeTitle, episodePoster, episodeDescription, streamUrl, downloadUrl, duration
            )
            _isBusy.value = false
            res.onSuccess {
                emitMessage(if (existingId.isNullOrBlank()) "Episode $episodeNumber saved!" else "Episode updated!")
                onSuccess()
            }.onFailure { emitMessage(friendlyError(it)) }
        }
    }

    fun deleteEpisode(episodeId: String) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteEpisode(episodeId)
            _isBusy.value = false
            res.onSuccess { emitMessage("Episode deleted.") }
                .onFailure { emitMessage(friendlyError(it)) }
        }
    }

    // --- Admin Social Links Management ---
    fun updateSocialSettings(instagramLink: String, telegramLink: String) {
        if (!isAdmin) {
            emitMessage("Admin access required.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateSocialSettings(instagramLink, telegramLink)
            _isBusy.value = false
            res.onSuccess { emitMessage("Official social links updated.") }
                .onFailure { emitMessage(friendlyError(it)) }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
