package com.reyzie.hymns.search

import com.reyzie.hymns.carols.domain.KannadaTransliterator
import java.text.Normalizer
import java.util.Locale

/**
 * Text cleaning shared by song search, the same steps as iOS `CarolSearch.plain/phoneticKey/consonantKey`.
 * Pure functions, safe on any thread.
 */
object SearchNormalizer {
    private const val KANNADA_FIRST = 0x0C80
    private const val KANNADA_LAST = 0x0CFF
    private const val KANNADA_DIGIT_ZERO = 0x0CE6
    private const val KANNADA_DIGIT_NINE = 0x0CEF
    private const val LATIN_MARKS_FIRST = 0x0300
    private const val LATIN_MARKS_LAST = 0x036F
    private const val ZWNJ = 0x200C
    private const val ZWJ = 0x200D

    /** Spelling variants folded together, applied in this order. */
    private val soundFolds = listOf(
        "chh" to "k", "sh" to "s", "ch" to "k", "kh" to "k", "gh" to "g", "th" to "t",
        "dh" to "d", "bh" to "b", "ph" to "p", "jh" to "y", "ks" to "x",
    )

    /**
     * Lower case, no Latin accents, single spaces, Kannada and Hindi digits as 0-9, Hindi script as
     * Kannada script. Kannada vowel signs are kept (only Latin combining accents are removed).
     */
    fun plain(text: String): String {
        val mapped = StringBuilder(text.length)
        for (ch in IndicScript.toKannada(text)) {
            val cp = ch.code
            if (cp in KANNADA_DIGIT_ZERO..KANNADA_DIGIT_NINE) mapped.append('0' + (cp - KANNADA_DIGIT_ZERO)) else mapped.append(ch)
        }
        val decomposed = Normalizer.normalize(mapped.toString().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        val unaccented = StringBuilder(decomposed.length)
        for (ch in decomposed) if (ch.code !in LATIN_MARKS_FIRST..LATIN_MARKS_LAST) unaccented.append(ch)
        // Recomposed so Kannada vowel signs read the same in queries and songs (iOS keeps NFD here).
        val composed = Normalizer.normalize(unaccented, Normalizer.Form.NFC)
        return collapseWhitespace(composed)
    }

    private fun collapseWhitespace(text: String): String {
        val out = StringBuilder(text.length)
        var pendingSpace = false
        for (ch in text) {
            if (ch.isWhitespace()) {
                pendingSpace = out.isNotEmpty()
                continue
            }
            if (pendingSpace) out.append(' ')
            pendingSpace = false
            out.append(ch)
        }
        return out.toString()
    }

    /** The words of [query], cleaned the same way the songs are. */
    fun tokens(query: String): List<String> {
        val cleaned = plain(query)
        return if (cleaned.isEmpty()) emptyList() else cleaned.split(' ')
    }

    /**
     * One word as a sound-alike key: Kannada (or Hindi script) becomes roman, then spelling variants
     * are folded together (Jesus = Yesu, "bh" = "b", "ch" = "k") and repeated letters collapse.
     */
    fun phoneticKey(word: String): String {
        val roman = KannadaTransliterator.transliterate(IndicScript.toKannada(word))
        val decomposed = Normalizer.normalize(roman.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        var s = buildString(decomposed.length) {
            for (ch in decomposed) if (ch in 'a'..'z' || ch in '0'..'9') append(ch)
        }
        for ((from, to) in soundFolds) if (s.contains(from)) s = s.replace(from, to)
        val out = StringBuilder(s.length)
        for (ch in s) {
            val folded = when (ch) {
                'c', 'q' -> 'k'
                'w' -> 'v'
                'z', 'j' -> 'y'
                else -> ch
            }
            if (out.isEmpty() || out[out.length - 1] != folded) out.append(folded)
        }
        return out.toString()
    }

    /** [key] (a [phoneticKey]) without its vowels: the loosest key, for speech that gets vowels wrong. */
    fun consonantKey(key: String): String = buildString(key.length) {
        for (ch in key) if (ch != 'a' && ch != 'e' && ch != 'i' && ch != 'o' && ch != 'u') append(ch)
    }

    /** Roughly the number of visible letters in [word]: vowel signs, viramas and joiners do not count. */
    internal fun letterCount(word: String): Int {
        var count = 0
        var i = 0
        while (i < word.length) {
            val cp = word.codePointAt(i)
            if (!isMarkOrJoiner(cp)) count++
            i += Character.charCount(cp)
        }
        return count
    }

    /** True when [ch] belongs inside a word (letters, digits, Kannada or Hindi signs, joiners). */
    internal fun isWordChar(ch: Char): Boolean {
        val cp = ch.code
        return ch.isLetterOrDigit() || cp in KANNADA_FIRST..KANNADA_LAST || IndicScript.isDevanagari(cp) || isMarkOrJoiner(cp)
    }

    private fun isMarkOrJoiner(cp: Int): Boolean {
        if (cp == ZWNJ || cp == ZWJ) return true
        return when (Character.getType(cp).toByte()) {
            Character.NON_SPACING_MARK, Character.COMBINING_SPACING_MARK, Character.ENCLOSING_MARK -> true
            else -> false
        }
    }
}
