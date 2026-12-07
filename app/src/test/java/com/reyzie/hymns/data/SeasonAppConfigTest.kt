package com.reyzie.hymns.data

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonAppConfigTest {

    private val prefs = FakeSharedPreferences()
    private val repo = AppConfigRepository(AppConfigService(), prefs)

    @Test
    fun `remote fetch asks for both season keys`() {
        assertTrue(AppConfigKeys.SEASON_MODE in AppConfigKeys.FETCHED)
        assertTrue(AppConfigKeys.SEASON_FORCE_PUSH_VERSION in AppConfigKeys.FETCHED)
        assertTrue(AppConfigKeys.CHRISTMAS_FORCE_PUSH_VERSION in AppConfigKeys.FETCHED)
        assertEquals(AppConfigKeys.FETCHED.size, AppConfigKeys.FETCHED.toSet().size)
    }

    @Test
    fun `remote key names are stable`() {
        assertEquals("season_mode", AppConfigKeys.SEASON_MODE)
        assertEquals("season_force_push_version", AppConfigKeys.SEASON_FORCE_PUSH_VERSION)
    }

    @Test
    fun `season mode text is trimmed and blank means missing`() {
        assertEquals("good_friday", parseConfigText(" good_friday \n"))
        assertEquals("Auto", parseConfigText("Auto"))
        assertNull(parseConfigText("   "))
        assertNull(parseConfigText(""))
        assertNull(parseConfigText(null))
    }

    @Test
    fun `push version must be a whole number`() {
        assertEquals(3L, parseConfigLong("3"))
        assertEquals(0L, parseConfigLong(" 0 "))
        assertEquals(3_000_000_000L, parseConfigLong("3000000000"))
        assertNull(parseConfigLong("2.0"))
        assertNull(parseConfigLong("abc"))
        assertNull(parseConfigLong(""))
        assertNull(parseConfigLong(null))
    }

    @Test
    fun `jsonb values arrive as plain strings`() {
        val service = AppConfigService()
        assertEquals("3", service.configValueAsString(JsonPrimitive(3)))
        assertEquals("3000000000", service.configValueAsString(JsonPrimitive(3_000_000_000L)))
        assertEquals("good_friday", service.configValueAsString(JsonPrimitive("good_friday")))
        assertNull(service.configValueAsString(JsonNull))
        assertEquals(3L, parseConfigLong(service.configValueAsString(JsonPrimitive(3))))
    }

    @Test
    fun `empty cache has no season values`() {
        val cached = repo.getCachedRemoteConfig()
        assertNull(cached.seasonMode)
        assertNull(cached.seasonForcePushVersion)
    }

    @Test
    fun `fetched season values are cached`() {
        repo.persistFetchedConfig(RemoteAppConfig(seasonMode = "good_friday", seasonForcePushVersion = 4L))
        val cached = repo.getCachedRemoteConfig()
        assertEquals("good_friday", cached.seasonMode)
        assertEquals(4L, cached.seasonForcePushVersion)
        assertEquals("good_friday", prefs.getString("season_mode_cached", null))
        assertEquals(4L, prefs.getLong("season_force_push_version_cached", -1L))
    }

    @Test
    fun `a fetch without season keys keeps the cached values`() {
        repo.persistFetchedConfig(RemoteAppConfig(seasonMode = "off", seasonForcePushVersion = 2L))
        repo.persistFetchedConfig(RemoteAppConfig(isChristmasTime = false))
        val cached = repo.getCachedRemoteConfig()
        assertEquals("off", cached.seasonMode)
        assertEquals(2L, cached.seasonForcePushVersion)
    }

    @Test
    fun `newer fetched values replace the cache`() {
        repo.persistFetchedConfig(RemoteAppConfig(seasonMode = "lent", seasonForcePushVersion = 0L))
        repo.persistFetchedConfig(RemoteAppConfig(seasonMode = "auto", seasonForcePushVersion = 1L))
        val cached = repo.getCachedRemoteConfig()
        assertEquals("auto", cached.seasonMode)
        assertEquals(1L, cached.seasonForcePushVersion)
    }

    @Test
    fun `coalesce keeps previous season values when a fetch omits them`() {
        val previous = RemoteAppConfig(seasonMode = "eastertide", seasonForcePushVersion = 7L)
        assertEquals(previous.seasonMode, RemoteAppConfig().coalesce(previous).seasonMode)
        assertEquals(7L, RemoteAppConfig().coalesce(previous).seasonForcePushVersion)
        assertEquals("off", RemoteAppConfig(seasonMode = "off").coalesce(previous).seasonMode)
    }

    @Test
    fun `admin local override of season mode applies only when overrides are on`() {
        repo.persistFetchedConfig(RemoteAppConfig(seasonMode = "auto"))
        prefs.edit().putString("app_config_override_season_mode", "ascension").apply()
        assertEquals("auto", repo.getCachedRemoteConfig().seasonMode)
        repo.setLocalOverridesEnabled(true)
        assertEquals("ascension", repo.getCachedRemoteConfig().seasonMode)
        repo.clearOverrides()
        assertEquals("auto", repo.getCachedRemoteConfig().seasonMode)
    }

    @Test
    fun `applied season push version is remembered`() {
        assertNull(repo.appliedSeasonForcePushVersion())
        repo.setAppliedSeasonForcePushVersion(0L)
        assertEquals(0L, repo.appliedSeasonForcePushVersion())
        repo.setAppliedSeasonForcePushVersion(5L)
        assertEquals(5L, repo.appliedSeasonForcePushVersion())
        assertNull(repo.appliedChristmasForcePushVersion())
    }
}
