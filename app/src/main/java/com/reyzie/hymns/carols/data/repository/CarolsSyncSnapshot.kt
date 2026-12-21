package com.reyzie.hymns.carols.data.repository

import com.reyzie.hymns.carols.data.model.CarolChurch
import com.reyzie.hymns.carols.data.model.CarolPdf
import com.reyzie.hymns.carols.data.model.CarolSong

data class CarolsSyncSnapshot(
    val churches: List<CarolChurch>,
    val songs: List<CarolSong>,
    val pdfs: List<CarolPdf>,
    val keptLocalOnly: Boolean = false,
    val isAuthenticated: Boolean = false,
    /** True when the cloud could not be reached (no internet, or it timed out) and memory was used. */
    val offline: Boolean = false,
) {
    val isEmpty: Boolean get() = churches.isEmpty()

    /** What to tell the user when the cloud could not be reached; null when it could. */
    fun offlineNotice(): String? = if (offline) offlineNoticeFor(hasSavedSongs = churches.isNotEmpty()) else null

    fun userHint(): String? = when {
        offline && churches.isEmpty() -> offlineNoticeFor(hasSavedSongs = false)
        churches.isNotEmpty() -> null
        !isAuthenticated -> "Sign in to sync community carols, or pull to refresh as a guest."
        keptLocalOnly -> "Could not reach the cloud. Showing your last synced churches."
        else -> "No churches found. Create one with + or check your connection."
    }
}

const val OFFLINE_WITH_MEMORY = "Loaded songs from memory. Connect to the internet."
const val OFFLINE_NO_MEMORY = "No saved songs yet. Connect to the internet to load carols."

fun offlineNoticeFor(hasSavedSongs: Boolean): String = if (hasSavedSongs) OFFLINE_WITH_MEMORY else OFFLINE_NO_MEMORY
