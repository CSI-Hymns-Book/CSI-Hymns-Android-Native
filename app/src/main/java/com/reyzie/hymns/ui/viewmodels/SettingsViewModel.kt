package com.reyzie.hymns.ui.viewmodels

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reyzie.hymns.carols.data.repository.CarolsRepository
import com.reyzie.hymns.cast.CastService
import com.reyzie.hymns.data.AppConfigRepository
import com.reyzie.hymns.data.ChristmasForcePushOutcome
import com.reyzie.hymns.data.decideChristmasForcePush
import com.reyzie.hymns.data.RemoteAppConfig
import com.reyzie.hymns.ui.christmas.ChristmasEffectsLevel
import com.reyzie.hymns.ui.christmas.eggs.ChristmasSecret
import com.reyzie.hymns.ui.season.SeasonDay
import com.reyzie.hymns.ui.season.SeasonMode
import com.reyzie.hymns.ui.season.SeasonPushState
import com.reyzie.hymns.ui.season.afterFetch
import com.reyzie.hymns.ui.season.resolveSeason
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE)
    private val carolsRepository = CarolsRepository.getInstance(application)
    private val appConfigRepository = AppConfigRepository(context = application)

    private val _remoteAppConfig = MutableStateFlow(appConfigRepository.getCachedRemoteConfig())
    val remoteAppConfig: StateFlow<RemoteAppConfig> = _remoteAppConfig.asStateFlow()

    private val _seasonThemeEnabled = MutableStateFlow(prefs.getBoolean(KEY_SEASON_THEME, true))
    /** User switch "Season theme": Automatic (true) or Off. */
    val seasonThemeEnabled: StateFlow<Boolean> = _seasonThemeEnabled.asStateFlow()

    private val _today = MutableStateFlow(LocalDate.now())

    /** The Lent-to-Pentecost day to theme, or null for the normal app. */
    val seasonDay: StateFlow<SeasonDay?> by lazy {
        combine(_remoteAppConfig, _seasonThemeEnabled, _isChristmasMode, _today) { config, enabled, christmas, today ->
            resolveSeason(today, SeasonMode.parse(config.seasonMode), enabled, christmas)
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            resolveSeason(
                _today.value,
                SeasonMode.parse(_remoteAppConfig.value.seasonMode),
                _seasonThemeEnabled.value,
                _isChristmasMode.value,
            ),
        )
    }

    init {
        refreshAppConfig()
        if (prefs.getBoolean("christmas_mode", false)) {
            syncChristmasCarols()
        }
    }

    fun refreshAppConfig() {
        viewModelScope.launch {
            val previous = _remoteAppConfig.value
            val previousFingerprint = com.reyzie.hymns.data.MidiFileCache.configFingerprint(previous)
            try {
                val remote = appConfigRepository.fetchRemoteConfig().coalesce(previous)
                val newFingerprint = com.reyzie.hymns.data.MidiFileCache.configFingerprint(remote)
                if (newFingerprint != previousFingerprint) {
                    com.reyzie.hymns.data.MidiFileCache.getInstance(getApplication()).invalidateAll()
                    com.reyzie.hymns.data.HymnsRepository(getApplication()).invalidateMidiFileNameCache()
                }
                _remoteAppConfig.value = remote
                CastService.getInstance().applyRemoteConfig(getApplication(), remote)
                applyChristmasFromRemote(remote.isChristmasTime, remote.christmasForcePushVersion)
                applySeasonForcePush(remote.seasonForcePushVersion)
            } catch (e: Exception) {
                android.util.Log.e("SettingsViewModel", "Error fetching app_config, falling back to local/cached", e)
                val fallback = appConfigRepository.getCachedRemoteConfig().coalesce(previous)
                _remoteAppConfig.value = fallback
                loadLocalChristmasMode()
            }
        }
    }

    /** Re-check the date (e.g. when the app returns to the foreground after midnight). */
    fun refreshSeasonDate() {
        _today.value = LocalDate.now()
    }

    fun setSeasonThemeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SEASON_THEME, enabled).apply()
        _seasonThemeEnabled.value = enabled
    }

    /** True once this device has played the given one-time intro (Easter dawn, Ascension). */
    fun hasSeenSeasonIntro(key: String): Boolean = prefs.getBoolean(KEY_SEASON_INTRO_PREFIX + key, false)

    fun markSeasonIntroSeen(key: String) {
        prefs.edit().putBoolean(KEY_SEASON_INTRO_PREFIX + key, true).apply()
    }

    private fun applySeasonForcePush(serverVersion: Long?) {
        val before = SeasonPushState(_seasonThemeEnabled.value, appConfigRepository.appliedSeasonForcePushVersion())
        val after = before.afterFetch(serverVersion)
        if (after.userEnabled != before.userEnabled) setSeasonThemeEnabled(after.userEnabled)
        if (after.appliedVersion != before.appliedVersion) {
            after.appliedVersion?.let(appConfigRepository::setAppliedSeasonForcePushVersion)
        }
    }

    private fun applyChristmasFromRemote(remoteValue: Boolean?, forcePushVersion: Long?) {
        when (val outcome = decideChristmasForcePush(
            serverVersion = forcePushVersion,
            appliedVersion = appConfigRepository.appliedChristmasForcePushVersion(),
            serverChristmas = remoteValue,
        )) {
            is ChristmasForcePushOutcome.AdoptVersion ->
                appConfigRepository.setAppliedChristmasForcePushVersion(outcome.version)
            is ChristmasForcePushOutcome.ForceApply -> {
                appConfigRepository.clearManualChristmasOverride()
                appConfigRepository.setAppliedChristmasForcePushVersion(outcome.version)
            }
            ChristmasForcePushOutcome.NoOp -> Unit
        }
        if (appConfigRepository.hasManualChristmasOverride()) {
            _isChristmasMode.value = prefs.getBoolean("christmas_mode", false)
            return
        }
        if (remoteValue != null) {
            setChristmasModeLocal(remoteValue, fromRemote = true)
        } else {
            loadLocalChristmasMode()
        }
    }

    private fun loadLocalChristmasMode() {
        val cached = appConfigRepository.cachedChristmasRemote()
        if (!appConfigRepository.hasManualChristmasOverride() && cached != null) {
            setChristmasModeLocal(cached, fromRemote = true)
            return
        }
        val hasKey = prefs.contains("christmas_mode")
        if (!hasKey) {
            val calendar = java.util.Calendar.getInstance()
            val month = calendar.get(java.util.Calendar.MONTH) + 1
            val day = calendar.get(java.util.Calendar.DAY_OF_MONTH)
            val isSeason = month == 12 || (month == 1 && day <= 6)
            setChristmasModeLocal(isSeason, fromRemote = false)
        } else {
            _isChristmasMode.value = prefs.getBoolean("christmas_mode", false)
        }
    }

    private fun setChristmasModeLocal(enabled: Boolean, fromRemote: Boolean) {
        prefs.edit().putBoolean("christmas_mode", enabled).apply()
        _isChristmasMode.value = enabled
        if (enabled) {
            syncChristmasCarols()
        }
    }

    private fun syncChristmasCarols() {
        viewModelScope.launch {
            try {
                carolsRepository.refresh()
            } catch (e: Exception) {
                android.util.Log.w("SettingsViewModel", "Christmas carols sync failed", e)
            }
        }
    }

    private val _themeMode = MutableStateFlow(ThemeMode.valueOf(prefs.getString("theme_mode", ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name))
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _isAmoledBlack = MutableStateFlow(prefs.getBoolean("amoled_black", false))
    val isAmoledBlack: StateFlow<Boolean> = _isAmoledBlack.asStateFlow()

    private val _themeColor = MutableStateFlow(
        prefs.getInt("theme_color", AppConfigRepository.DEFAULT_THEME_COLOR)
    )
    val themeColor: StateFlow<Int> = _themeColor.asStateFlow()

    private val _isPageFlipEnabled = MutableStateFlow(prefs.getBoolean("page_flip", false))
    val isPageFlipEnabled: StateFlow<Boolean> = _isPageFlipEnabled.asStateFlow()

    private val _isChristmasMode = MutableStateFlow(prefs.getBoolean("christmas_mode", false))
    val isChristmasMode: StateFlow<Boolean> = _isChristmasMode.asStateFlow()

    private val _christmasEffects = MutableStateFlow(
        ChristmasEffectsLevel.fromKey(prefs.getString(KEY_CHRISTMAS_EFFECTS, null))
    )
    val christmasEffects: StateFlow<ChristmasEffectsLevel> = _christmasEffects.asStateFlow()

    private val _christmasEasterEggs = MutableStateFlow(prefs.getBoolean(KEY_CHRISTMAS_EASTER_EGGS, true))
    val christmasEasterEggs: StateFlow<Boolean> = _christmasEasterEggs.asStateFlow()

    private val _christmasSecretsFound = MutableStateFlow(
        ChristmasSecret.fromStored(prefs.getStringSet(KEY_CHRISTMAS_SECRETS, emptySet()).orEmpty())
    )
    val christmasSecretsFound: StateFlow<Set<ChristmasSecret>> = _christmasSecretsFound.asStateFlow()

    private val _christmasGiftsOpened = MutableStateFlow(prefs.getInt(KEY_CHRISTMAS_GIFTS, 0))

    /** How many of Santa's gifts have been opened so far (five open the Gift collector secret). */
    val christmasGiftsOpened: StateFlow<Int> = _christmasGiftsOpened.asStateFlow()

    fun setChristmasGiftsOpened(count: Int) {
        prefs.edit().putInt(KEY_CHRISTMAS_GIFTS, count).apply()
        _christmasGiftsOpened.value = count
    }

    fun addChristmasSecret(secret: ChristmasSecret) {
        val updated = _christmasSecretsFound.value + secret
        if (updated == _christmasSecretsFound.value) return
        prefs.edit().putStringSet(KEY_CHRISTMAS_SECRETS, updated.map { it.name }.toSet()).apply()
        _christmasSecretsFound.value = updated
    }

    /** Forgets every easter egg found so far, so they can all be discovered again. */
    fun resetChristmasSecrets() {
        prefs.edit().remove(KEY_CHRISTMAS_SECRETS).remove(KEY_CHRISTMAS_GIFTS).apply()
        _christmasSecretsFound.value = emptySet()
        _christmasGiftsOpened.value = 0
    }

    fun setChristmasEffects(level: ChristmasEffectsLevel) {
        prefs.edit().putString(KEY_CHRISTMAS_EFFECTS, level.name).apply()
        _christmasEffects.value = level
    }

    fun setChristmasEasterEggs(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CHRISTMAS_EASTER_EGGS, enabled).apply()
        _christmasEasterEggs.value = enabled
    }

    private val _privacyAccepted = MutableStateFlow(prefs.getInt("privacy_accepted", -1))
    val privacyAccepted: StateFlow<Int> = _privacyAccepted.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _themeMode.value = mode
    }

    fun setAmoledBlack(enabled: Boolean) {
        prefs.edit().putBoolean("amoled_black", enabled).apply()
        _isAmoledBlack.value = enabled
    }

    fun setThemeColor(color: Int) {
        prefs.edit().putInt("theme_color", color).apply()
        _themeColor.value = color
    }

    fun setPageFlipEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("page_flip", enabled).apply()
        _isPageFlipEnabled.value = enabled
    }

    fun setChristmasMode(enabled: Boolean) {
        appConfigRepository.setManualChristmasOverride(true)
        prefs.edit().putBoolean("christmas_mode", enabled).apply()
        _isChristmasMode.value = enabled
        if (enabled) {
            syncChristmasCarols()
        }
    }

    fun setPrivacyAccepted(accepted: Int) {
        prefs.edit().putInt("privacy_accepted", accepted).apply()
        _privacyAccepted.value = accepted
    }

    private val _isLocalOverridesEnabled = MutableStateFlow(appConfigRepository.isLocalOverridesEnabled())
    val isLocalOverridesEnabled: StateFlow<Boolean> = _isLocalOverridesEnabled.asStateFlow()

    fun setLocalOverridesEnabled(enabled: Boolean) {
        appConfigRepository.setLocalOverridesEnabled(enabled)
        _isLocalOverridesEnabled.value = enabled
        refreshAppConfig()
    }

    fun saveConfigValue(key: String, value: Any?, onComplete: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                appConfigRepository.saveConfigValue(key, value)
                refreshAppConfig()
                onComplete(null)
            } catch (e: Exception) {
                android.util.Log.e("SettingsViewModel", "Failed to save config value for key=$key", e)
                onComplete(e.localizedMessage ?: e.message ?: e.toString())
            }
        }
    }

    fun clearLocalOverrides() {
        appConfigRepository.clearOverrides()
        _isLocalOverridesEnabled.value = false
        appConfigRepository.setLocalOverridesEnabled(false)
        refreshAppConfig()
    }

    private val _midiInstrument = MutableStateFlow(prefs.getInt("midi_instrument", 16))
    val midiInstrument: StateFlow<Int> = _midiInstrument.asStateFlow()

    fun onMidiInstrumentChanged(instrument: Int) {
        _midiInstrument.value = instrument
        prefs.edit().putInt("midi_instrument", instrument).apply()
    }

    private companion object {
        const val KEY_CHRISTMAS_EFFECTS = "christmas_effects"
        const val KEY_CHRISTMAS_EASTER_EGGS = "christmas_easter_eggs"
        const val KEY_CHRISTMAS_SECRETS = "christmas_secrets_found"
        const val KEY_CHRISTMAS_GIFTS = "christmas_gifts_opened"
        const val KEY_SEASON_THEME = "season_theme"
        const val KEY_SEASON_INTRO_PREFIX = "season_intro_seen_"
    }
}
