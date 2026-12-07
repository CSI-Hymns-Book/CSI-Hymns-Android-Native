package com.reyzie.hymns.carols.domain

import com.reyzie.hymns.carols.data.model.CarolSong

const val LYRICS_CREDIT_LABEL = "Lyrics Composition By"
const val MUSIC_CREDIT_LABEL = "Music Composition By"

/** Trims a credit typed in the form; a blank one means "not given" and is stored as null. */
fun normalizeCredit(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }

/** The credits that were filled in for [song], as label to name pairs, in display order. */
fun creditLines(song: CarolSong): List<Pair<String, String>> = listOfNotNull(
    normalizeCredit(song.lyricsBy)?.let { LYRICS_CREDIT_LABEL to it },
    normalizeCredit(song.musicBy)?.let { MUSIC_CREDIT_LABEL to it },
)
