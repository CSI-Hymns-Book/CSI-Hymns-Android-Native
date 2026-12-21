package com.reyzie.hymns.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

/**
 * Single entry point for Supabase `app_config` remote flags.
 * Mirrors Flutter usage in ChristmasModeService, ForceUpdateService, and CastService.
 */
data class RemoteAppConfig(
    val isChristmasTime: Boolean? = null,
    val forceUpdateEnabled: Boolean? = null,
    val forceUpdateMinVersion: String? = null,
    val forceUpdateMinBuildNumber: Long? = null,
    val forceUpdateMessage: String? = null,
    val forceUpdateAndroidStoreUrl: String? = null,
    val castEnabled: Boolean? = null,
    val castAppId: String? = null,
    val castReceiverUrl: String? = null,
    /** When true (1), the Page Flip option is shown in Settings and available in hymn detail. */
    val pageFlipVisible: Boolean? = null,
    val adminEmails: String? = null,
    val githubMidiToken: String? = null,
    val isMangaloreHymnsEnabled: Boolean? = null,
    val midiHymnsRanges: String? = null,
    val midiKeerthanesRanges: String? = null,
    val disableOggFallback: String? = null,
    val audioBackupUrl: String? = null,
    val isAdyenEnabled: Boolean? = null,
    val isRazorpayEnabled: Boolean? = null,
    val paymentsEnabled: Boolean? = null,
    val masterRootPasscode: String? = null,
    val presenterModeEnabled: Boolean? = null,
    /** Bumped by an admin to make every device re-download MIDI tunes and the tune list. */
    val midiRefreshVersion: String? = null,
    /** Android package names allowed to open Carols and be returned to (see CarolInterop). */
    val interopAllowedAndroid: String? = null,
    /** Bumped by an admin to force the server's Christmas value onto every device once. */
    val christmasForcePushVersion: Long? = null,
    /** Lent-to-Pentecost theme: "auto", "off" or a season name to force (see SeasonMode). */
    val seasonMode: String? = null,
    /** Bumped by an admin to switch the season theme back on for users who turned it off. */
    val seasonForcePushVersion: Long? = null
) {
    val githubToken: String? get() = githubMidiToken
    val parsedMidiHymns: Set<String> by lazy { parseMeters(midiHymnsRanges) }
    val parsedMidiKeerthanes: Set<Int> by lazy { parseRanges(midiKeerthanesRanges) }

    /** Keep previously known values when a fetch omits a key (null). Explicit false/empty still wins. */
    fun coalesce(previous: RemoteAppConfig): RemoteAppConfig = copy(
        isChristmasTime = isChristmasTime ?: previous.isChristmasTime,
        forceUpdateEnabled = forceUpdateEnabled ?: previous.forceUpdateEnabled,
        forceUpdateMinVersion = forceUpdateMinVersion ?: previous.forceUpdateMinVersion,
        forceUpdateMinBuildNumber = forceUpdateMinBuildNumber ?: previous.forceUpdateMinBuildNumber,
        forceUpdateMessage = forceUpdateMessage ?: previous.forceUpdateMessage,
        forceUpdateAndroidStoreUrl = forceUpdateAndroidStoreUrl ?: previous.forceUpdateAndroidStoreUrl,
        castEnabled = castEnabled ?: previous.castEnabled,
        castAppId = castAppId ?: previous.castAppId,
        castReceiverUrl = castReceiverUrl ?: previous.castReceiverUrl,
        pageFlipVisible = pageFlipVisible ?: previous.pageFlipVisible,
        adminEmails = adminEmails ?: previous.adminEmails,
        githubMidiToken = githubMidiToken ?: previous.githubMidiToken,
        isMangaloreHymnsEnabled = isMangaloreHymnsEnabled ?: previous.isMangaloreHymnsEnabled,
        midiHymnsRanges = midiHymnsRanges ?: previous.midiHymnsRanges,
        midiKeerthanesRanges = midiKeerthanesRanges ?: previous.midiKeerthanesRanges,
        disableOggFallback = disableOggFallback ?: previous.disableOggFallback,
        audioBackupUrl = audioBackupUrl ?: previous.audioBackupUrl,
        isAdyenEnabled = isAdyenEnabled ?: previous.isAdyenEnabled,
        isRazorpayEnabled = isRazorpayEnabled ?: previous.isRazorpayEnabled,
        paymentsEnabled = paymentsEnabled ?: previous.paymentsEnabled,
        masterRootPasscode = masterRootPasscode ?: previous.masterRootPasscode,
        presenterModeEnabled = presenterModeEnabled ?: previous.presenterModeEnabled,
        midiRefreshVersion = midiRefreshVersion ?: previous.midiRefreshVersion,
        interopAllowedAndroid = interopAllowedAndroid ?: previous.interopAllowedAndroid,
        christmasForcePushVersion = christmasForcePushVersion ?: previous.christmasForcePushVersion,
        seasonMode = seasonMode ?: previous.seasonMode,
        seasonForcePushVersion = seasonForcePushVersion ?: previous.seasonForcePushVersion
    )

    override fun toString(): String {
        return "RemoteAppConfig(isChristmasTime=$isChristmasTime, forceUpdateEnabled=$forceUpdateEnabled, castEnabled=$castEnabled, pageFlipVisible=$pageFlipVisible, isMangaloreHymnsEnabled=$isMangaloreHymnsEnabled, hasAdminEmails=${!adminEmails.isNullOrBlank()}, hasGithubToken=${!githubMidiToken.isNullOrBlank()}, hasMasterPasscode=${!masterRootPasscode.isNullOrBlank()})"
    }

    companion object {
        fun parseMeters(metersStr: String?): Set<String> {
            if (metersStr.isNullOrBlank()) return emptySet()
            return metersStr.split(",")
                .map { com.reyzie.hymns.utils.MeterUtils.getNormalizedMeter(it) }
                .filter { it.isNotEmpty() && it != "default" }
                .toSet()
        }

        fun parseRanges(rangeStr: String?): Set<Int> {
            if (rangeStr.isNullOrBlank()) return emptySet()
            val numbers = mutableSetOf<Int>()
            val parts = rangeStr.split(",")
            for (part in parts) {
                val trimmed = part.trim()
                if (trimmed.isEmpty()) continue
                if (trimmed.contains("-")) {
                    val bounds = trimmed.split("-")
                    if (bounds.size == 2) {
                        val start = bounds[0].trim().toIntOrNull()
                        val end = bounds[1].trim().toIntOrNull()
                        if (start != null && end != null && start <= end) {
                            for (i in start..end) {
                                numbers.add(i)
                            }
                        }
                    }
                } else {
                    val num = trimmed.toIntOrNull()
                    if (num != null) {
                        numbers.add(num)
                    }
                }
            }
            return numbers
        }
    }
}

object AppConfigKeys {
    const val IS_CHRISTMAS_TIME = "is_christmas_time"
    const val FORCE_UPDATE_ENABLED = "force_update_enabled"
    const val FORCE_UPDATE_MIN_VERSION = "force_update_min_version"
    const val FORCE_UPDATE_MIN_BUILD_NUMBER = "force_update_min_build_number"
    const val FORCE_UPDATE_MESSAGE = "force_update_message"
    const val FORCE_UPDATE_ANDROID_STORE_URL = "force_update_android_store_url"
    const val CAST_ENABLED = "cast_enabled"
    const val CAST_APP_ID = "cast_app_id"
    const val CAST_RECEIVER_URL = "cast_receiver_url"
    const val PAGE_FLIP_VISIBLE = "page_flip_visible"
    const val ADMIN_EMAILS = "admin_emails"
    const val GITHUB_MIDI_TOKEN = "github_midi_token"
    const val GITHUB_TOKEN = "github_token"
    const val IS_MANGALORE_HYMNS_ENABLED = "is_mangalore_hymns_enabled"
    const val MIDI_HYMNS_RANGES = "midi_hymns_ranges"
    const val MIDI_KEERTHANES_RANGES = "midi_keerthanes_ranges"
    const val DISABLE_OGG_FALLBACK = "disable_ogg_fallback"
    const val AUDIO_BACKUP_URL = "audio_backup_url"
    const val IS_ADYEN_ENABLED = "is_adyen_enabled"
    const val IS_RAZORPAY_ENABLED = "is_razorpay_enabled"
    const val PAYMENTS_ENABLED = "payments_enabled"
    const val MASTER_ROOT_PASSCODE = "master_root_passcode"
    const val PRESENTER_MODE_ENABLED = "presenter_mode_enabled"
    const val MIDI_REFRESH_VERSION = "midi_refresh_version"
    const val INTEROP_ALLOWED_ANDROID = "interop_allowed_android"
    const val CHRISTMAS_FORCE_PUSH_VERSION = "christmas_force_push_version"
    const val SEASON_MODE = "season_mode"
    const val SEASON_FORCE_PUSH_VERSION = "season_force_push_version"

    /** Every key [AppConfigRepository.fetchRemoteConfig] asks the server for. */
    internal val FETCHED: List<String> = listOf(
        IS_CHRISTMAS_TIME,
        FORCE_UPDATE_ENABLED,
        FORCE_UPDATE_MIN_VERSION,
        FORCE_UPDATE_MIN_BUILD_NUMBER,
        FORCE_UPDATE_MESSAGE,
        FORCE_UPDATE_ANDROID_STORE_URL,
        CAST_ENABLED,
        CAST_APP_ID,
        CAST_RECEIVER_URL,
        PAGE_FLIP_VISIBLE,
        ADMIN_EMAILS,
        GITHUB_MIDI_TOKEN,
        GITHUB_TOKEN,
        IS_MANGALORE_HYMNS_ENABLED,
        MIDI_HYMNS_RANGES,
        MIDI_KEERTHANES_RANGES,
        DISABLE_OGG_FALLBACK,
        AUDIO_BACKUP_URL,
        IS_ADYEN_ENABLED,
        IS_RAZORPAY_ENABLED,
        PAYMENTS_ENABLED,
        MASTER_ROOT_PASSCODE,
        PRESENTER_MODE_ENABLED,
        MIDI_REFRESH_VERSION,
        INTEROP_ALLOWED_ANDROID,
        CHRISTMAS_FORCE_PUSH_VERSION,
        SEASON_MODE,
        SEASON_FORCE_PUSH_VERSION
    )
}

/** Trimmed text value of an app_config row, or null when missing or blank. */
internal fun parseConfigText(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

/** Whole-number value of an app_config row (e.g. a push version), or null when missing or not a number. */
internal fun parseConfigLong(raw: String?): Long? = raw?.trim()?.toLongOrNull()

class AppConfigRepository internal constructor(
    private val appConfigService: AppConfigService,
    private val prefs: SharedPreferences?,
) {
    constructor(appConfigService: AppConfigService = AppConfigService(), context: Context? = null) :
        this(appConfigService, context?.getSharedPreferences("settings_prefs", Context.MODE_PRIVATE))

    companion object {
        private const val PREF_CHRISTMAS_REMOTE = "is_christmas_time_remote"
        private const val PREF_MANGALORE_REMOTE = "is_mangalore_hymns_enabled_remote"
        private const val PREF_MANUAL_CHRISTMAS_OVERRIDE = "manual_christmas_override"
        private const val PREF_CHRISTMAS_FORCE_PUSH_APPLIED = "christmas_force_push_applied"
        private const val PREF_SEASON_FORCE_PUSH_APPLIED = "season_force_push_applied"
        /** Default accent — matches Theme.kt BaselineBlueSeed / Blue40 */
        const val DEFAULT_THEME_COLOR = 0xFF0061A4.toInt()
    }

    suspend fun fetchRemoteConfig(): RemoteAppConfig {
        val raw = appConfigService.fetch(AppConfigKeys.FETCHED)

        val remoteConfig = RemoteAppConfig(
            isChristmasTime = appConfigService.parseBoolean(raw[AppConfigKeys.IS_CHRISTMAS_TIME]),
            forceUpdateEnabled = appConfigService.parseBoolean(raw[AppConfigKeys.FORCE_UPDATE_ENABLED]),
            forceUpdateMinVersion = raw[AppConfigKeys.FORCE_UPDATE_MIN_VERSION]?.trim()?.takeIf { it.isNotEmpty() },
            forceUpdateMinBuildNumber = raw[AppConfigKeys.FORCE_UPDATE_MIN_BUILD_NUMBER]?.trim()?.toLongOrNull(),
            forceUpdateMessage = raw[AppConfigKeys.FORCE_UPDATE_MESSAGE]?.trim()?.takeIf { it.isNotEmpty() },
            forceUpdateAndroidStoreUrl = raw[AppConfigKeys.FORCE_UPDATE_ANDROID_STORE_URL]?.trim()?.takeIf { it.isNotEmpty() },
            castEnabled = appConfigService.parseBoolean(raw[AppConfigKeys.CAST_ENABLED]),
            castAppId = raw[AppConfigKeys.CAST_APP_ID]?.trim()?.takeIf { it.isNotEmpty() },
            castReceiverUrl = raw[AppConfigKeys.CAST_RECEIVER_URL]?.trim()?.takeIf { it.isNotEmpty() },
            pageFlipVisible = appConfigService.parseBoolean(raw[AppConfigKeys.PAGE_FLIP_VISIBLE]),
            adminEmails = raw[AppConfigKeys.ADMIN_EMAILS]
                ?.let { AdminPrefs.prettifyAdminEmailsConfig(it).takeIf { pretty -> pretty.isNotEmpty() } },
            githubMidiToken = (raw[AppConfigKeys.GITHUB_MIDI_TOKEN] ?: raw[AppConfigKeys.GITHUB_TOKEN])?.trim()?.takeIf { it.isNotEmpty() },
            isMangaloreHymnsEnabled = appConfigService.parseBoolean(raw[AppConfigKeys.IS_MANGALORE_HYMNS_ENABLED]),
            midiHymnsRanges = raw[AppConfigKeys.MIDI_HYMNS_RANGES]?.trim(),
            midiKeerthanesRanges = raw[AppConfigKeys.MIDI_KEERTHANES_RANGES]?.trim(),
            disableOggFallback = raw[AppConfigKeys.DISABLE_OGG_FALLBACK]?.trim()?.lowercase(),
            audioBackupUrl = raw[AppConfigKeys.AUDIO_BACKUP_URL]?.trim()?.takeIf { it.isNotEmpty() },
            isAdyenEnabled = appConfigService.parseBoolean(raw[AppConfigKeys.IS_ADYEN_ENABLED]),
            isRazorpayEnabled = appConfigService.parseBoolean(raw[AppConfigKeys.IS_RAZORPAY_ENABLED]),
            paymentsEnabled = appConfigService.parseBoolean(raw[AppConfigKeys.PAYMENTS_ENABLED]),
            masterRootPasscode = raw[AppConfigKeys.MASTER_ROOT_PASSCODE]?.trim()?.takeIf { it.isNotEmpty() },
            presenterModeEnabled = appConfigService.parseBoolean(raw[AppConfigKeys.PRESENTER_MODE_ENABLED]),
            midiRefreshVersion = raw[AppConfigKeys.MIDI_REFRESH_VERSION]?.trim()?.takeIf { it.isNotEmpty() },
            interopAllowedAndroid = raw[AppConfigKeys.INTEROP_ALLOWED_ANDROID]?.trim()?.takeIf { it.isNotEmpty() },
            christmasForcePushVersion = raw[AppConfigKeys.CHRISTMAS_FORCE_PUSH_VERSION]?.trim()?.toLongOrNull(),
            seasonMode = parseConfigText(raw[AppConfigKeys.SEASON_MODE]),
            seasonForcePushVersion = parseConfigLong(raw[AppConfigKeys.SEASON_FORCE_PUSH_VERSION])
        )

        if (!remoteConfig.masterRootPasscode.isNullOrEmpty()) {
            prefs?.edit()?.putString("cached_master_root_passcode", remoteConfig.masterRootPasscode)?.apply()
        }

        // Only persist keys the fetch actually returned. putString(key, null) deletes
        // the key, so writing omitted fields used to wipe MIDI tokens, admin emails,
        // and force-update thresholds after a failed or partial app_config fetch.
        persistFetchedConfig(remoteConfig)
        val merged = remoteConfig.coalesce(readCachedRemoteConfig())

        Log.d(
            "AppConfigRepository",
            "Loaded app_config: christmas=${merged.isChristmasTime}, mangalore=${merged.isMangaloreHymnsEnabled}, cast=${merged.castEnabled}, pageFlipVisible=${merged.pageFlipVisible}, hasAdminEmails=${!merged.adminEmails.isNullOrBlank()}, hasGithubToken=${merged.githubToken != null}"
        )

        return applyLocalOverrides(merged)
    }

    fun getCachedRemoteConfig(): RemoteAppConfig = applyLocalOverrides(readCachedRemoteConfig())

    private fun readCachedRemoteConfig(): RemoteAppConfig {
        return RemoteAppConfig(
            isChristmasTime = if (prefs?.contains("is_christmas_time_cached") == true) prefs.getBoolean("is_christmas_time_cached", false) else cachedChristmasRemote(),
            forceUpdateEnabled = if (prefs?.contains("force_update_enabled_cached") == true) prefs.getBoolean("force_update_enabled_cached", false) else null,
            forceUpdateMinVersion = prefs?.getString("force_update_min_version_cached", null),
            forceUpdateMinBuildNumber = prefs?.getLong("force_update_min_build_number_cached", 0L)?.takeIf { it > 0 },
            forceUpdateMessage = prefs?.getString("force_update_message_cached", null),
            forceUpdateAndroidStoreUrl = prefs?.getString("force_update_android_store_url_cached", null),
            castEnabled = if (prefs?.contains("cast_enabled_cached") == true) prefs.getBoolean("cast_enabled_cached", false) else null,
            castAppId = prefs?.getString("cast_app_id_cached", null),
            castReceiverUrl = prefs?.getString("cast_receiver_url_cached", null),
            pageFlipVisible = if (prefs?.contains("page_flip_visible_cached") == true) prefs.getBoolean("page_flip_visible_cached", false) else null,
            adminEmails = prefs?.getString("admin_emails_cached", null),
            githubMidiToken = prefs?.getString("github_midi_token_cached", null) ?: prefs?.getString("github_token_cached", null),
            isMangaloreHymnsEnabled = if (prefs?.contains("is_mangalore_hymns_enabled_cached") == true) prefs.getBoolean("is_mangalore_hymns_enabled_cached", false) else cachedMangaloreRemote(),
            midiHymnsRanges = prefs?.getString("midi_hymns_ranges_cached", null),
            midiKeerthanesRanges = prefs?.getString("midi_keerthanes_ranges_cached", null),
            disableOggFallback = prefs?.getString("disable_ogg_fallback_cached", null),
            audioBackupUrl = prefs?.getString("audio_backup_url_cached", null),
            isAdyenEnabled = if (prefs?.contains("is_adyen_enabled_cached") == true) prefs.getBoolean("is_adyen_enabled_cached", false) else null,
            isRazorpayEnabled = if (prefs?.contains("is_razorpay_enabled_cached") == true) prefs.getBoolean("is_razorpay_enabled_cached", false) else null,
            paymentsEnabled = if (prefs?.contains("payments_enabled_cached") == true) prefs.getBoolean("payments_enabled_cached", false) else null,
            masterRootPasscode = prefs?.getString("cached_master_root_passcode", null),
            presenterModeEnabled = if (prefs?.contains("presenter_mode_enabled_cached") == true) prefs.getBoolean("presenter_mode_enabled_cached", false) else null,
            midiRefreshVersion = prefs?.getString("midi_refresh_version_cached", null),
            interopAllowedAndroid = prefs?.getString("interop_allowed_android_cached", null),
            christmasForcePushVersion = if (prefs?.contains("christmas_force_push_version_cached") == true) prefs.getLong("christmas_force_push_version_cached", 0L) else null,
            seasonMode = prefs?.getString("season_mode_cached", null),
            seasonForcePushVersion = if (prefs?.contains("season_force_push_version_cached") == true) prefs.getLong("season_force_push_version_cached", 0L) else null
        )
    }

    internal fun persistFetchedConfig(remoteConfig: RemoteAppConfig) {
        prefs?.edit()?.apply {
            if (remoteConfig.isChristmasTime != null) putBoolean("is_christmas_time_cached", remoteConfig.isChristmasTime)
            if (remoteConfig.forceUpdateEnabled != null) putBoolean("force_update_enabled_cached", remoteConfig.forceUpdateEnabled)
            if (remoteConfig.forceUpdateMinVersion != null) putString("force_update_min_version_cached", remoteConfig.forceUpdateMinVersion)
            if (remoteConfig.forceUpdateMinBuildNumber != null) putLong("force_update_min_build_number_cached", remoteConfig.forceUpdateMinBuildNumber)
            if (remoteConfig.forceUpdateMessage != null) putString("force_update_message_cached", remoteConfig.forceUpdateMessage)
            if (remoteConfig.forceUpdateAndroidStoreUrl != null) putString("force_update_android_store_url_cached", remoteConfig.forceUpdateAndroidStoreUrl)
            if (remoteConfig.castEnabled != null) putBoolean("cast_enabled_cached", remoteConfig.castEnabled)
            if (remoteConfig.castAppId != null) putString("cast_app_id_cached", remoteConfig.castAppId)
            if (remoteConfig.castReceiverUrl != null) putString("cast_receiver_url_cached", remoteConfig.castReceiverUrl)
            if (remoteConfig.pageFlipVisible != null) putBoolean("page_flip_visible_cached", remoteConfig.pageFlipVisible)
            if (remoteConfig.adminEmails != null) putString("admin_emails_cached", remoteConfig.adminEmails)
            if (remoteConfig.githubMidiToken != null) {
                putString("github_midi_token_cached", remoteConfig.githubMidiToken)
                putString("github_token_cached", remoteConfig.githubMidiToken)
            }
            if (remoteConfig.isMangaloreHymnsEnabled != null) putBoolean("is_mangalore_hymns_enabled_cached", remoteConfig.isMangaloreHymnsEnabled)
            if (remoteConfig.midiHymnsRanges != null) putString("midi_hymns_ranges_cached", remoteConfig.midiHymnsRanges)
            if (remoteConfig.midiKeerthanesRanges != null) putString("midi_keerthanes_ranges_cached", remoteConfig.midiKeerthanesRanges)
            if (remoteConfig.disableOggFallback != null) putString("disable_ogg_fallback_cached", remoteConfig.disableOggFallback)
            if (remoteConfig.audioBackupUrl != null) putString("audio_backup_url_cached", remoteConfig.audioBackupUrl)
            if (remoteConfig.isAdyenEnabled != null) putBoolean("is_adyen_enabled_cached", remoteConfig.isAdyenEnabled)
            if (remoteConfig.isRazorpayEnabled != null) putBoolean("is_razorpay_enabled_cached", remoteConfig.isRazorpayEnabled)
            if (remoteConfig.paymentsEnabled != null) putBoolean("payments_enabled_cached", remoteConfig.paymentsEnabled)
            if (remoteConfig.presenterModeEnabled != null) putBoolean("presenter_mode_enabled_cached", remoteConfig.presenterModeEnabled)
            if (remoteConfig.midiRefreshVersion != null) putString("midi_refresh_version_cached", remoteConfig.midiRefreshVersion)
            if (remoteConfig.interopAllowedAndroid != null) putString("interop_allowed_android_cached", remoteConfig.interopAllowedAndroid)
            if (remoteConfig.christmasForcePushVersion != null) putLong("christmas_force_push_version_cached", remoteConfig.christmasForcePushVersion)
            if (remoteConfig.seasonMode != null) putString("season_mode_cached", remoteConfig.seasonMode)
            if (remoteConfig.seasonForcePushVersion != null) putLong("season_force_push_version_cached", remoteConfig.seasonForcePushVersion)

            if (remoteConfig.isChristmasTime != null) putBoolean(PREF_CHRISTMAS_REMOTE, remoteConfig.isChristmasTime)
            if (remoteConfig.isMangaloreHymnsEnabled != null) putBoolean(PREF_MANGALORE_REMOTE, remoteConfig.isMangaloreHymnsEnabled)
            apply()
        }
    }

    fun isLocalOverridesEnabled(): Boolean {
        val enabled = prefs?.getBoolean("app_config_use_local_overrides", false) == true
        return enabled
    }

    fun setLocalOverridesEnabled(enabled: Boolean) {
        prefs?.edit()?.putBoolean("app_config_use_local_overrides", enabled)?.commit()
    }

    fun applyLocalOverrides(config: RemoteAppConfig): RemoteAppConfig {
        val enabled = isLocalOverridesEnabled()
        if (!enabled) return config
        val overridden = RemoteAppConfig(
            isChristmasTime = if (prefs?.contains("app_config_override_is_christmas_time") == true) {
                prefs.getBoolean("app_config_override_is_christmas_time", false)
            } else config.isChristmasTime,
            forceUpdateEnabled = if (prefs?.contains("app_config_override_force_update_enabled") == true) {
                prefs.getBoolean("app_config_override_force_update_enabled", false)
            } else config.forceUpdateEnabled,
            forceUpdateMinVersion = prefs?.getString("app_config_override_force_update_min_version", null) ?: config.forceUpdateMinVersion,
            forceUpdateMinBuildNumber = if (prefs?.contains("app_config_override_force_update_min_build_number") == true) {
                prefs.getLong("app_config_override_force_update_min_build_number", 0L)
            } else config.forceUpdateMinBuildNumber,
            forceUpdateMessage = prefs?.getString("app_config_override_force_update_message", null) ?: config.forceUpdateMessage,
            forceUpdateAndroidStoreUrl = prefs?.getString("app_config_override_force_update_android_store_url", null) ?: config.forceUpdateAndroidStoreUrl,
            castEnabled = if (prefs?.contains("app_config_override_cast_enabled") == true) {
                prefs.getBoolean("app_config_override_cast_enabled", false)
            } else config.castEnabled,
            castAppId = prefs?.getString("app_config_override_cast_app_id", null) ?: config.castAppId,
            castReceiverUrl = prefs?.getString("app_config_override_cast_receiver_url", null) ?: config.castReceiverUrl,
            pageFlipVisible = if (prefs?.contains("app_config_override_page_flip_visible") == true) {
                prefs.getBoolean("app_config_override_page_flip_visible", false)
            } else config.pageFlipVisible,
            adminEmails = prefs?.getString("app_config_override_admin_emails", null) ?: config.adminEmails,
            githubMidiToken = prefs?.getString("app_config_override_github_midi_token", null) ?: prefs?.getString("app_config_override_github_token", null) ?: config.githubMidiToken,
            isMangaloreHymnsEnabled = if (prefs?.contains("app_config_override_is_mangalore_hymns_enabled") == true) {
                prefs.getBoolean("app_config_override_is_mangalore_hymns_enabled", false)
            } else config.isMangaloreHymnsEnabled,
            midiHymnsRanges = prefs?.getString("app_config_override_midi_hymns_ranges", null) ?: config.midiHymnsRanges,
            midiKeerthanesRanges = prefs?.getString("app_config_override_midi_keerthanes_ranges", null) ?: config.midiKeerthanesRanges,
            disableOggFallback = prefs?.getString("app_config_override_disable_ogg_fallback", null) ?: config.disableOggFallback,
            audioBackupUrl = prefs?.getString("app_config_override_audio_backup_url", null) ?: config.audioBackupUrl,
            isAdyenEnabled = if (prefs?.contains("app_config_override_is_adyen_enabled") == true) {
                prefs.getBoolean("app_config_override_is_adyen_enabled", false)
            } else config.isAdyenEnabled,
            paymentsEnabled = if (prefs?.contains("app_config_override_payments_enabled") == true) {
                prefs.getBoolean("app_config_override_payments_enabled", false)
            } else config.paymentsEnabled,
            isRazorpayEnabled = config.isRazorpayEnabled,
            masterRootPasscode = config.masterRootPasscode,
            presenterModeEnabled = if (prefs?.contains("app_config_override_presenter_mode_enabled") == true) {
                prefs.getBoolean("app_config_override_presenter_mode_enabled", false)
            } else config.presenterModeEnabled,
            midiRefreshVersion = config.midiRefreshVersion,
            interopAllowedAndroid = config.interopAllowedAndroid,
            christmasForcePushVersion = config.christmasForcePushVersion,
            seasonMode = prefs?.getString("app_config_override_${AppConfigKeys.SEASON_MODE}", null) ?: config.seasonMode,
            seasonForcePushVersion = config.seasonForcePushVersion
        )
        return overridden
    }

    suspend fun saveConfigValue(key: String, value: Any?) = withContext(Dispatchers.IO) {
        val useLocal = isLocalOverridesEnabled()
        val isSensitiveKey = key.contains("token", true) || key.contains("email", true) || key.contains("passcode", true)
        val safeLogVal = if (isSensitiveKey) "[REDACTED]" else value
        android.util.Log.d("AppConfigRepository", "saveConfigValue key=$key, value=$safeLogVal, useLocal=$useLocal")
        if (useLocal) {
            prefs?.edit()?.run {
                val prefKey = "app_config_override_$key"
                when (value) {
                    null -> remove(prefKey)
                    is Boolean -> putBoolean(prefKey, value)
                    is Long -> putLong(prefKey, value)
                    is Int -> putLong(prefKey, value.toLong())
                    else -> putString(prefKey, value.toString())
                }
                commit()
            }
        } else {
            val jsonValue = when (value) {
                null -> JsonNull
                is Boolean -> JsonPrimitive(value)
                is Number -> JsonPrimitive(value)
                is JsonElement -> value
                else -> toJsonbValue(key, value.toString())
            }
            appConfigService.update(key, jsonValue)
        }
    }

    /**
     * Store structured JSON as a real jsonb object/array (not a JSON string with "\n").
     * Plain text keys remain json strings.
     */
    private fun toJsonbValue(key: String, raw: String): JsonElement {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return JsonNull

        val preferStructured = key == AppConfigKeys.ADMIN_EMAILS ||
            trimmed.startsWith("{") ||
            trimmed.startsWith("[")

        if (preferStructured) {
            val normalized = AdminPrefs.normalizeAdminEmailsRaw(trimmed)
            runCatching { Json.parseToJsonElement(normalized) }
                .getOrNull()
                ?.takeIf { it is JsonObject || it is JsonArray }
                ?.let { return it }
        }
        return JsonPrimitive(trimmed)
    }

    fun clearOverrides() {
        prefs?.edit()?.run {
            prefs.all.keys.filter { it.startsWith("app_config_override_") }.forEach {
                remove(it)
            }
            commit()
        }
    }

    fun hasManualChristmasOverride(): Boolean {
        return prefs?.getBoolean(PREF_MANUAL_CHRISTMAS_OVERRIDE, false) == true
    }

    fun setManualChristmasOverride(enabled: Boolean) {
        prefs?.edit()?.putBoolean(PREF_MANUAL_CHRISTMAS_OVERRIDE, enabled)?.apply()
    }

    /** Last force-push version this device applied or adopted; null before the first run of this build. */
    fun appliedChristmasForcePushVersion(): Long? {
        if (prefs == null || !prefs.contains(PREF_CHRISTMAS_FORCE_PUSH_APPLIED)) return null
        return prefs.getLong(PREF_CHRISTMAS_FORCE_PUSH_APPLIED, 0L)
    }

    fun setAppliedChristmasForcePushVersion(version: Long) {
        prefs?.edit()?.putLong(PREF_CHRISTMAS_FORCE_PUSH_APPLIED, version)?.apply()
    }

    /** Last season force-push version this device applied or adopted; null before the first run. */
    fun appliedSeasonForcePushVersion(): Long? {
        if (prefs == null || !prefs.contains(PREF_SEASON_FORCE_PUSH_APPLIED)) return null
        return prefs.getLong(PREF_SEASON_FORCE_PUSH_APPLIED, 0L)
    }

    fun setAppliedSeasonForcePushVersion(version: Long) {
        prefs?.edit()?.putLong(PREF_SEASON_FORCE_PUSH_APPLIED, version)?.apply()
    }

    fun clearManualChristmasOverride() {
        prefs?.edit()?.remove(PREF_MANUAL_CHRISTMAS_OVERRIDE)?.apply()
    }

    fun cachedChristmasRemote(): Boolean? {
        if (prefs == null || !prefs.contains(PREF_CHRISTMAS_REMOTE)) return null
        return prefs.getBoolean(PREF_CHRISTMAS_REMOTE, false)
    }

    fun cachedMangaloreRemote(): Boolean? {
        if (prefs == null || !prefs.contains(PREF_MANGALORE_REMOTE)) return null
        return prefs.getBoolean(PREF_MANGALORE_REMOTE, false)
    }
}
