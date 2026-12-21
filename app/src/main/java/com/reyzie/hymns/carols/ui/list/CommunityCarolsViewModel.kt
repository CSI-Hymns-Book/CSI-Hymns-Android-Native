package com.reyzie.hymns.carols.ui.list

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reyzie.hymns.carols.data.model.CarolChurch
import com.reyzie.hymns.carols.data.model.CarolPdf
import com.reyzie.hymns.carols.data.model.CarolSong
import com.reyzie.hymns.carols.data.repository.CarolsRepository
import com.reyzie.hymns.carols.domain.CarolSearch
import com.reyzie.hymns.carols.domain.CarolShareTarget
import com.reyzie.hymns.carols.domain.CarolSongMatches
import com.reyzie.hymns.carols.domain.CarolsPermissions
import com.reyzie.hymns.data.SupabaseService
import com.reyzie.hymns.search.SongSearchIndex
import io.github.jan.supabase.auth.status.SessionStatus
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "CommunityCarolsVM"

enum class CarolContentTab { SONGS, PDFS }

enum class CarolSortOrder { NUMBER, NEWEST }

class CommunityCarolsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CarolsRepository.getInstance(application)
    private val supabase = SupabaseService.getInstance()

    val churches = repository.churches
    val songs = repository.songs
    val pdfs = repository.pdfs

    /**
     * Ranked search over every church's songs, rebuilt off the main thread whenever the songs
     * change. Null while it builds (searches then fall back to [CarolSearch]).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val songSearchIndex: StateFlow<SongSearchIndex<CarolSong>?> = songs
        .transformLatest { list ->
            emit(null)
            emit(buildSongIndex(list))
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _isInitialLoading = MutableStateFlow(!repository.hasLocalData())
    private val _isSyncing = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _syncHint = MutableStateFlow<String?>(null)
    private val _offlineNotice = MutableStateFlow<String?>(null)
    private val _selectedChurchId = MutableStateFlow<String?>(null)
    private val _selectedChurch = MutableStateFlow<CarolChurch?>(null)
    private val _contentTab = MutableStateFlow(CarolContentTab.SONGS)
    private val _sortOrder = MutableStateFlow(CarolSortOrder.NUMBER)

    val isInitialLoading: StateFlow<Boolean> = _isInitialLoading.asStateFlow()
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    val syncHint: StateFlow<String?> = _syncHint.asStateFlow()
    /** Shown once as a snackbar when the cloud could not be reached; the screen clears it. */
    val offlineNotice: StateFlow<String?> = _offlineNotice.asStateFlow()
    val selectedChurchId: StateFlow<String?> = _selectedChurchId.asStateFlow()
    val selectedChurch: StateFlow<CarolChurch?> = _selectedChurch.asStateFlow()
    val contentTab: StateFlow<CarolContentTab> = _contentTab.asStateFlow()
    val sortOrder: StateFlow<CarolSortOrder> = _sortOrder.asStateFlow()

    val isAuthenticated: Boolean get() = supabase.currentUser != null
    val userId: String? get() = supabase.currentUser?.id
    val userEmail: String? get() = supabase.currentUser?.email

    val isAdmin: Boolean get() = CarolsPermissions.isAdmin(userEmail)

    init {
        repository.loadLocal()
        if (!repository.hasLocalData()) {
            refresh(force = true)
        }
        viewModelScope.launch {
            churches.collect { list ->
                val id = _selectedChurchId.value ?: return@collect
                _selectedChurch.value = list.find { it.id == id } ?: _selectedChurch.value
            }
        }
        viewModelScope.launch {
            supabase.authStream.collect { status ->
                if (status is SessionStatus.Authenticated) refresh(force = true)
            }
        }
    }

    fun ensureLocalLoaded() {
        repository.loadLocal()
        if (repository.hasLocalData()) {
            _isInitialLoading.value = false
        }
    }

    fun onSearchChanged(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedChurch(churchId: String?) {
        _selectedChurchId.value = churchId
        _selectedChurch.value = churchId?.let { id -> repository.churchById(id) }
        _contentTab.value = CarolContentTab.SONGS
        _searchQuery.value = "" // the search box belongs to one view at a time
    }

    fun refreshIfNeeded() {
        if (!repository.hasLocalData()) {
            refresh(force = true)
        } else {
            refresh(force = false)
        }
    }

    fun setContentTab(tab: CarolContentTab) {
        _contentTab.value = tab
    }

    fun setSortOrder(order: CarolSortOrder) {
        _sortOrder.value = order
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearOfflineNotice() {
        _offlineNotice.value = null
    }

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            // Offline: nothing to wait for, so never start a loader that could not finish.
            val online = repository.isOnline()
            val showBlockingLoader = !repository.hasLocalData()
            if (online) {
                if (showBlockingLoader) _isInitialLoading.value = true else _isSyncing.value = true
            }
            _errorMessage.value = null
            try {
                val snapshot = repository.refresh(force = force)
                _syncHint.value = snapshot.userHint()
                snapshot.offlineNotice()?.let { _offlineNotice.value = it }
            } catch (e: Exception) {
                Log.e(TAG, "refresh failed", e)
                _errorMessage.value = e.message ?: "Could not sync carols."
            } finally {
                _isInitialLoading.value = false
                _isSyncing.value = false
            }
        }
    }

    /** Finds what a shared link points at, syncing once first if it is newer than the saved copy. */
    suspend fun openShared(target: CarolShareTarget): CarolShareTarget {
        repository.loadLocal()
        if (!target.isIn(churches.value, songs.value)) {
            try {
                repository.refresh(force = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "sync for a shared link failed", e)
            }
        }
        return target.resolve(churches.value, songs.value)
    }

    fun createChurch(name: String, description: String?) {
        viewModelScope.launch {
            try {
                repository.createChurch(name, description)
            } catch (e: Exception) {
                Log.e(TAG, "createChurch failed", e)
                _errorMessage.value = e.message ?: "Could not create church."
            }
        }
    }

    fun addSong(
        churchId: String,
        title: String,
        songNumber: String?,
        lyricsKannada: String,
        lyricsEnglish: String?,
        scale: String,
        lyricsBy: String? = null,
        musicBy: String? = null,
    ) {
        viewModelScope.launch {
            try {
                repository.addSong(churchId, title, songNumber, lyricsKannada, lyricsEnglish, scale, lyricsBy, musicBy)
            } catch (e: Exception) {
                Log.e(TAG, "addSong failed", e)
                _errorMessage.value = e.message ?: "Could not add song."
            }
        }
    }

    fun addPdf(churchId: String, title: String, songNumber: String?, uri: Uri) {
        viewModelScope.launch {
            try {
                val bytes = getApplication<Application>().contentResolver
                    .openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("Could not read the selected PDF.")
                repository.addPdf(churchId, title, songNumber, bytes)
            } catch (e: Exception) {
                Log.e(TAG, "addPdf failed", e)
                _errorMessage.value = e.message ?: "Could not add PDF."
            }
        }
    }

    fun updateSong(
        songId: String,
        title: String,
        songNumber: String?,
        lyricsKannada: String,
        lyricsEnglish: String?,
        scale: String,
        lyricsBy: String? = null,
        musicBy: String? = null,
    ) {
        val song = songs.value.find { it.id == songId } ?: return
        if (!canEditSong(song)) {
            _errorMessage.value = "You can't edit this song."
            return
        }
        viewModelScope.launch {
            try {
                repository.updateSong(songId, title, songNumber, lyricsKannada, lyricsEnglish, scale, lyricsBy, musicBy)
            } catch (e: SecurityException) {
                _errorMessage.value = e.message
            } catch (e: Exception) {
                Log.e(TAG, "updateSong failed", e)
                _errorMessage.value = e.message ?: "Could not save the song."
            }
        }
    }

    fun deleteChurch(churchId: String) {
        val church = repository.churchById(churchId) ?: return
        if (!canDeleteChurch(church)) {
            _errorMessage.value = "You can't delete this church."
            return
        }
        viewModelScope.launch {
            try {
                repository.deleteChurch(churchId)
                if (_selectedChurchId.value == churchId) _selectedChurchId.value = null
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Could not delete church."
            }
        }
    }

    fun deleteSong(songId: String) {
        val song = songs.value.find { it.id == songId } ?: return
        if (!canDeleteSong(song)) {
            _errorMessage.value = "You can't delete this song."
            return
        }
        viewModelScope.launch {
            try {
                repository.deleteSong(songId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Could not delete song."
            }
        }
    }

    fun deletePdf(pdfId: String) {
        val pdf = pdfs.value.find { it.id == pdfId } ?: return
        if (!canDeletePdf(pdf)) {
            _errorMessage.value = "You can't delete this PDF."
            return
        }
        viewModelScope.launch {
            try {
                repository.deletePdf(pdfId)
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "Could not delete PDF."
            }
        }
    }

    fun canDeleteChurch(church: CarolChurch): Boolean =
        CarolsPermissions.canDeleteChurch(church, userId, userEmail)

    fun canDeleteSong(song: CarolSong): Boolean =
        CarolsPermissions.canDeleteSong(repository.churchById(song.churchId), userId, userEmail)

    fun canDeletePdf(pdf: CarolPdf): Boolean =
        CarolsPermissions.canDeletePdf(repository.churchById(pdf.churchId), userId, userEmail)

    fun canEditSong(song: CarolSong): Boolean =
        CarolsPermissions.canEditSong(song, repository.churchById(song.churchId), userId, userEmail)

    fun filteredChurches(
        allChurches: List<CarolChurch>,
        allSongs: List<CarolSong>,
        allPdfs: List<CarolPdf>,
    ): List<CarolChurch> {
        val q = _searchQuery.value.trim()
        if (q.isEmpty()) return allChurches.sortedBy { it.name.lowercase() }
        return allChurches.filter { church ->
            CarolSearch.matchesFields(listOf(church.name, church.description), q) ||
                allSongs.any { it.churchId == church.id && CarolSearch.matches(it, q) } ||
                allPdfs.any { it.churchId == church.id && CarolSearch.matchesFields(listOf(it.title, it.songNumber), q) }
        }.sortedBy { it.name.lowercase() }
    }

    /** Carols from every church matching the search, best first (at most 40); empty when not searching. */
    fun matchingSongs(allSongs: List<CarolSong>, index: SongSearchIndex<CarolSong>?): List<CarolSong> =
        CarolSongMatches.acrossChurches(allSongs, index, _searchQuery.value)

    /** A church's songs: ranked best first while searching, otherwise in the chosen order. */
    fun filteredSongs(churchId: String): List<CarolSong> {
        val q = _searchQuery.value.trim()
        CarolSongMatches.inChurch(churchId, songSearchIndex.value, q)?.let { return it }
        val list = CarolSearch.filterSongs(repository.songsForChurch(churchId), q)
        return when (_sortOrder.value) {
            CarolSortOrder.NEWEST -> list.sortedByDescending { it.updatedAt ?: it.createdAt }
            CarolSortOrder.NUMBER -> list.sortedWith(
                compareBy<CarolSong> { it.songNumber == null }
                    .thenBy { it.songNumber?.toIntOrNull() ?: Int.MAX_VALUE }
                    .thenByDescending { it.updatedAt ?: it.createdAt },
            )
        }
    }

    fun filteredPdfs(churchId: String): List<CarolPdf> {
        val q = _searchQuery.value.trim()
        val list = repository.pdfsForChurch(churchId).filter { CarolSearch.matchesFields(listOf(it.title, it.songNumber), q) }
        return when (_sortOrder.value) {
            CarolSortOrder.NEWEST -> list.sortedByDescending { it.updatedAt ?: it.createdAt }
            CarolSortOrder.NUMBER -> list.sortedWith(
                compareBy<CarolPdf> { it.songNumber == null }
                    .thenBy { it.songNumber?.toIntOrNull() ?: Int.MAX_VALUE }
                    .thenByDescending { it.updatedAt ?: it.createdAt },
            )
        }
    }

    fun churchStats(churchId: String, allSongs: List<CarolSong>, allPdfs: List<CarolPdf>): Pair<Int, Int> {
        val songCount = allSongs.count { it.churchId == churchId }
        val pdfCount = allPdfs.count { it.churchId == churchId }
        return songCount to pdfCount
    }

    private suspend fun buildSongIndex(list: List<CarolSong>): SongSearchIndex<CarolSong>? = try {
        withContext(Dispatchers.Default) { SongSearchIndex.forCarols(list) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.e(TAG, "building the carol search index failed", e)
        null
    }
}
