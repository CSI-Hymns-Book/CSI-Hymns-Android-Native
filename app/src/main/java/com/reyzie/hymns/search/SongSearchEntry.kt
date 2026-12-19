package com.reyzie.hymns.search

/** Where one search word was found in a song; a higher [level] is a better place. */
internal enum class SearchHit(val level: Int) { NONE(0), BODY(1), HEADING(2), NUMBER(3) }

/**
 * Everything searchable about one song, worked out once so each keystroke is cheap. Texts start
 * with a space so "a word starting with x" is a plain substring search for " x".
 */
internal class SongSearchEntry private constructor(
    private val plainAll: String,
    private val phoneticAll: String,
    private val consonantAll: String,
    private val plainHeading: String,
    private val phoneticHeading: String,
    private val number: String,
) {
    fun hit(word: QueryWord): SearchHit {
        if (word.isNumeric) {
            // A number looks at the song number and heading only, never the verse numbers in lyrics.
            if (number == word.token) return SearchHit.NUMBER
            return if (number.startsWith(word.token) || plainHeading.contains(word.token)) SearchHit.HEADING else SearchHit.NONE
        }
        if (word.foundIn(phoneticHeading, plainHeading)) return SearchHit.HEADING
        if (word.foundIn(phoneticAll, plainAll)) return SearchHit.BODY
        val consonants = word.consonants ?: return SearchHit.NONE
        return if (consonantAll.contains(consonants)) SearchHit.BODY else SearchHit.NONE
    }

    companion object {
        /** Builds an entry; [wordKeys] caches each distinct word's sound key across many songs. */
        fun build(fields: SongSearchFields, wordKeys: MutableMap<String, String>): SongSearchEntry {
            val headingKeys = phoneticWords(fields.heading, wordKeys)
            val allKeys = headingKeys + phoneticWords(fields.body, wordKeys)
            return SongSearchEntry(
                plainAll = " " + SearchNormalizer.plain(fields.heading + "\n" + fields.body),
                phoneticAll = " " + allKeys.joinToString(" "),
                consonantAll = " " + allKeys.joinToString(" ") { SearchNormalizer.consonantKey(it) },
                plainHeading = " " + SearchNormalizer.plain(fields.heading),
                phoneticHeading = " " + headingKeys.joinToString(" "),
                number = SearchNormalizer.plain(fields.number),
            )
        }

        private fun phoneticWords(text: String, wordKeys: MutableMap<String, String>): List<String> {
            val keys = ArrayList<String>()
            var start = -1
            for (i in 0..text.length) {
                val inWord = i < text.length && SearchNormalizer.isWordChar(text[i])
                if (inWord && start < 0) start = i
                if (!inWord && start >= 0) {
                    val word = text.substring(start, i)
                    val key = wordKeys.getOrPut(word) { SearchNormalizer.phoneticKey(word) }
                    if (key.isNotEmpty()) keys.add(key)
                    start = -1
                }
            }
            return keys
        }
    }
}

/** One cleaned query word with everything a match needs, prepared once per search. */
internal class QueryWord(val token: String) {
    val isNumeric: Boolean = token.isNotEmpty() && token.all { it in '0'..'9' }
    private val plainNeedle: String =
        if (SearchNormalizer.letterCount(token) >= INSIDE_WORD_KEY_LENGTH) token else " $token"
    private val key: String = SearchNormalizer.phoneticKey(token)
    private val keyNeedle: String? = when {
        key.length < MIN_KEY_LENGTH -> null
        key.length >= INSIDE_WORD_KEY_LENGTH -> key
        else -> " $key"
    }
    val consonants: String? = SearchNormalizer.consonantKey(key).takeIf { it.length >= MIN_CONSONANTS }

    /** Found as typed in [plainText], or by sound in [phoneticText]. */
    fun foundIn(phoneticText: String, plainText: String): Boolean =
        plainText.contains(plainNeedle) || (keyNeedle != null && phoneticText.contains(keyNeedle))

    private companion object {
        /** A word or key this long may sit inside a compound word; a shorter one has to start a word. */
        const val INSIDE_WORD_KEY_LENGTH = 4
        const val MIN_KEY_LENGTH = 2
        const val MIN_CONSONANTS = 3
    }
}
