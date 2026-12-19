package com.reyzie.hymns.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reyzie.hymns.data.ContentUpdateBus
import com.reyzie.hymns.data.Hymn
import com.reyzie.hymns.data.HymnsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import android.content.Context
import android.util.Log
import com.reyzie.hymns.data.AppSection
import com.reyzie.hymns.search.SongSearchIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

private const val TAG = "HymnsViewModel"

enum class SortOrder {
    NUMBER, TITLE, METER
}

class HymnsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = HymnsRepository(application)
    private val settingsPrefs = application.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
    private var currentSection = AppSection.CSI
    private val _currentSectionState = MutableStateFlow(AppSection.CSI)
    val currentSectionState: StateFlow<AppSection> = _currentSectionState.asStateFlow()

    fun setSection(section: AppSection) {
        if (currentSection != section) {
            currentSection = section
            loadHymns()
        }
    }

    private val searchIndex = SearchIndexCache<Hymn>(viewModelScope, { SongSearchIndex.forHymns(it) })
    private var filterJob: Job? = null

    private val _allHymns = MutableStateFlow<List<Hymn>>(emptyList())
    private val _filteredHymns = MutableStateFlow<List<Hymn>>(emptyList())
    val filteredHymns: StateFlow<List<Hymn>> = _filteredHymns.asStateFlow()

    private val _groupedHymns = MutableStateFlow<Map<String, List<Hymn>>>(emptyMap())
    val groupedHymns: StateFlow<Map<String, List<Hymn>>> = _groupedHymns.asStateFlow()

    private val _meterKeys = MutableStateFlow<List<String>>(emptyList())
    val meterKeys: StateFlow<List<String>> = _meterKeys.asStateFlow()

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

    private val _isChristmasMode = MutableStateFlow(settingsPrefs.getBoolean("christmas_mode", false))

    init {
        viewModelScope.launch {
            while (true) {
                val currentMode = settingsPrefs.getBoolean("christmas_mode", false)
                if (currentMode != _isChristmasMode.value) {
                    _isChristmasMode.value = currentMode
                    loadHymns()
                }
                delay(2000)
            }
        }
        viewModelScope.launch {
            ContentUpdateBus.hymnsUpdated.collectLatest { reloadFromLocal() }
        }
        viewModelScope.launch {
            ContentUpdateBus.mangaloreHymnsUpdated.collectLatest {
                if (currentSection == AppSection.MT) reloadFromLocal()
            }
        }
        loadHymns()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    private fun loadHymns() {
        viewModelScope.launch {
            _isLoading.value = true
            setHymns(repository.loadHymns(currentSection))
            applySortAndFilter()
            _currentSectionState.value = currentSection
            _isLoading.value = false
        }
    }

    private suspend fun reloadFromLocal() {
        val hymns = repository.loadHymns(currentSection)
        if (hymns.isNotEmpty()) {
            setHymns(hymns)
            applySortAndFilter()
            _currentSectionState.value = currentSection
        }
    }

    private var syncJob: kotlinx.coroutines.Job? = null

    fun refreshHymns() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Loading
            val result = if (currentSection == AppSection.MT) {
                repository.fetchAndUpdateMangaloreHymns()
            } else {
                repository.fetchAndUpdateHymns()
            }
            if (result.errorMessage != null) {
                _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Error(result.errorMessage)
            } else {
                _syncState.value = com.reyzie.hymns.ui.widgets.SyncState.Success
                if (result.data.isNotEmpty()) {
                    setHymns(result.data)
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
        _allHymns.value = when (_sortOrder.value) {
            SortOrder.NUMBER -> _allHymns.value.sortedBy { it.number }
            SortOrder.TITLE -> _allHymns.value.sortedBy { it.title }
            SortOrder.METER -> _allHymns.value.sortedBy { it.signature }
        }
        applyFilter()
    }

    /** Sets a newly loaded song list and starts preparing its search index in the background. */
    private fun setHymns(hymns: List<Hymn>) {
        searchIndex.prepare(hymns)
        _allHymns.value = hymns
    }

    /**
     * An empty query shows the sorted list. Otherwise the best matches come first, whatever the
     * sort; in meter mode they are grouped by meter. Waits for the index if it is still building,
     * then updates the list by itself.
     */
    private fun applyFilter() {
        filterJob?.cancel()
        val query = _searchQuery.value
        val sorted = _allHymns.value
        if (query.isBlank()) {
            showHymns(sorted)
            return
        }
        filterJob = viewModelScope.launch {
            val results = try {
                val index = searchIndex.await()
                if (index == null) sorted else withContext(Dispatchers.Default) { searchOrSorted(index, query, sorted) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "hymn search failed", e)
                sorted
            }
            showHymns(results)
        }
    }

    private fun showHymns(hymns: List<Hymn>) {
        if (_sortOrder.value == SortOrder.METER) {
            val groups = groupBySignature(hymns) { it.signature }
            _groupedHymns.value = groups
            _meterKeys.value = groups.keys.sorted()
            _filteredHymns.value = groups.values.flatten()
        } else {
            _filteredHymns.value = hymns
        }
    }

    fun meterIndexForKey(key: String): Int = _groupedHymns.value.keys.toList().let { keys ->
        if (key in keys) keys.indexOf(key) else _meterKeys.value.indexOf(key)
    }
}
