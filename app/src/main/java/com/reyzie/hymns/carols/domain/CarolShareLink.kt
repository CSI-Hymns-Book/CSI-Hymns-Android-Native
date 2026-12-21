package com.reyzie.hymns.carols.domain

import com.reyzie.hymns.carols.data.model.CarolChurch
import com.reyzie.hymns.carols.data.model.CarolSong
import java.net.URI

/** What a shared carol link points at: a song, a church, or (both null) the whole church list. */
data class CarolShareTarget(val churchId: String? = null, val songId: String? = null) {
    /** True when everything the link names is in these lists. */
    fun isIn(churches: List<CarolChurch>, songs: List<CarolSong>): Boolean =
        (songId == null || songs.any { it.id.equals(songId, ignoreCase = true) }) &&
            (churchId == null || churches.any { it.id.equals(churchId, ignoreCase = true) })

    /** The closest screen that can be shown: the song, else its church, else the church list. */
    fun resolve(churches: List<CarolChurch>, songs: List<CarolSong>): CarolShareTarget {
        val song = songs.find { it.id.equals(songId, ignoreCase = true) }
        if (song != null) return CarolShareTarget(song.churchId, song.id)
        return CarolShareTarget(churches.find { it.id.equals(churchId, ignoreCase = true) }?.id)
    }
}

/**
 * The links behind the carol QR codes. The web page they open reads the carols live, so a code
 * printed once keeps showing new songs as they are added.
 */
object CarolShareLink {
    private const val WEB_HOST = "projects.reyziehomelab.com"
    private const val WEB_PATH = "/app-redirection/carols"
    private const val APP_SCHEME = "csihymns"
    private const val APP_HOST = "carol_share"
    private val ID = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    fun webUrl(churchId: String? = null, songId: String? = null): String {
        val query = listOfNotNull(churchId?.let { "church=$it" }, songId?.let { "song=$it" }).joinToString("&")
        val base = "https://$WEB_HOST$WEB_PATH/"
        return if (query.isEmpty()) base else "$base?$query"
    }

    /** Reads a web link or the web page's "open in app" link; null for any other link. */
    fun parse(link: String?): CarolShareTarget? {
        val uri = runCatching { URI(link ?: return null) }.getOrNull() ?: return null
        val isWeb = uri.scheme == "https" && uri.host == WEB_HOST && uri.path?.trimEnd('/') == WEB_PATH
        // URI.host is null for hosts with an underscore, so compare the authority.
        val isApp = uri.scheme == APP_SCHEME && uri.authority == APP_HOST
        if (!isWeb && !isApp) return null
        val params = uri.rawQuery.orEmpty().split('&').associate { it.substringBefore('=') to it.substringAfter('=', "") }
        fun id(name: String) = params[name]?.takeIf { ID.matches(it) }?.lowercase()
        return CarolShareTarget(churchId = id("church"), songId = id("song"))
    }
}
