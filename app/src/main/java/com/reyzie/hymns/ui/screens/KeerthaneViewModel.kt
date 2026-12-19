package com.reyzie.hymns.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reyzie.hymns.data.ContentUpdateBus
import com.reyzie.hymns.data.HymnsRepository
import com.reyzie.hymns.data.Keerthane
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import android.util.Log
import com.reyzie.hymns.search.SongSearchIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

private const val TAG = "KeerthaneViewModel"

class KeerthaneViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HymnsRepository(application)

    private val searchIndex = SearchIndexCache<Keerthane>(viewModelScope, { SongSearchIndex.forKeerthanes(it) })
    private var filterJob: Job? = null

    private val _allKeerthanes = MutableStateFlow<List<Keerthane>>(emptyList())
    private val _filteredKeerthanes = MutableStateFlow<List<Keerthane>>(emptyList())
    val filteredKeerthanes: StateFlow<List<Keerthane>> = _filteredKeerthanes.asStateFlow()

    private val _groupedKeerthanes = MutableStateFlow<Map<String, List<Keerthane>>>(emptyMap())
    val groupedKeerthanes: StateFlow<Map<String, List<Keerthane>>> = _groupedKeerthanes.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _syncState = MutableStateFlow<com.reyzie.hymns.ui.widgets.SyncState>(com.reyzie.hymns.ui.widgets.SyncState.Idle)
    val syncState: StateFlow<com.reyzie.hymns.ui.widgets.SyncState> = _syncState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.NUMBER)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    init {
        viewModelScope.launch {
            ContentUpdateBus.keerthanesUpdated.collectLatest { reloadFromLocal() }
        }
        loadKeerthanes()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun loadKeerthanes() {
        viewModelScope.launch {
            _isLoading.value = true
            setKeerthanes(repository.loadKeerthanes())
            applySortAndFilter()
            _isLoading.value = false
        }
    }

    private suspend fun reloadFromLocal() {
        val keerthanes = repository.loadKeerthanes()
        if (keerthanes.isNotEmpty()) {
            setKeerthanes(keerthanes)
            applySortAndFilter()
        }
    }

    private var syncJob: kotlinx.coroutines.Job? = null

    fun refreshKeerthanes() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Loading
            val result = repository.fetchAndUpdateKeerthanes()
            if (result.errorMessage != null) {
                _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Error(result.errorMessage)
            } else {
                _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Success
                if (result.data.isNotEmpty()) {
                    setKeerthanes(result.data)
                }
                applySortAndFilter()
                delay(1500)
                _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Idle
            }
        }
    }

    fun dismissSyncDialog() {
        syncJob?.cancel()
        _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Idle
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        applyFilter()
    }

    fun clearSearch() {
        _searchQuery.value = ""
        applyFilter()
    }

    fun onSortOrderChanged(order: SortOrder) {
        _sortOrder.value = order
        applySortAndFilter()
    }

    private fun applySortAndFilter() {
        _allKeerthanes.value = when (_sortOrder.value) {
            SortOrder.NUMBER -> _allKeerthanes.value.sortedBy { it.number }
            SortOrder.TITLE -> _allKeerthanes.value.sortedBy { it.title }
            SortOrder.METER -> _allKeerthanes.value.sortedBy { it.signature }
        }
        applyFilter()
    }

    /** Sets a newly loaded song list and starts preparing its search index in the background. */
    private fun setKeerthanes(keerthanes: List<Keerthane>) {
        searchIndex.prepare(keerthanes)
        _allKeerthanes.value = keerthanes
    }

    /**
     * An empty query shows the sorted list. Otherwise the best matches (number, title, meter or
     * lyrics) come first, whatever the sort; in meter mode they are grouped by meter. Waits for
     * the index if it is still building, then updates the list by itself.
     */
    private fun applyFilter() {
        filterJob?.cancel()
        val query = _searchQuery.value
        val sorted = _allKeerthanes.value
        if (query.isBlank()) {
            showKeerthanes(sorted)
            return
        }
        filterJob = viewModelScope.launch {
            val results = try {
                val index = searchIndex.await()
                if (index == null) sorted else withContext(Dispatchers.Default) { searchOrSorted(index, query, sorted) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "keerthane search failed", e)
                sorted
            }
            showKeerthanes(results)
        }
    }

    private fun showKeerthanes(keerthanes: List<Keerthane>) {
        if (_sortOrder.value == SortOrder.METER) {
            val groups = groupBySignature(keerthanes) { it.signature }
            _groupedKeerthanes.value = groups
            _filteredKeerthanes.value = groups.values.flatten()
        } else {
            _filteredKeerthanes.value = keerthanes
        }
    }
}
