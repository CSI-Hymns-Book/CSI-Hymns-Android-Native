package com.reyzie.hymns.search

/**
 * Hindi script (Devanagari) laid over the Kannada letters. Unicode puts the two alphabets in the
 * same order, so each Devanagari letter is the Kannada letter 0x380 further on. Speech recognizers
 * without Kannada hear Kannada through Hindi and write it in this script.
 */
object IndicScript {
    private const val DEVANAGARI_FIRST = 0x0900
    private const val DEVANAGARI_LAST = 0x097F
    private const val KANNADA_OFFSET = 0x0380
    private const val DANDA = 0x0964
    private const val DOUBLE_DANDA = 0x0965

    /** True when [cp] is in the Devanagari block. */
    fun isDevanagari(cp: Int): Boolean = cp in DEVANAGARI_FIRST..DEVANAGARI_LAST

    /** [text] with every Devanagari letter swapped for its Kannada twin; dandas become spaces. */
    fun toKannada(text: String): String {
        if (text.none { isDevanagari(it.code) }) return text
        val out = StringBuilder(text.length)
        for (ch in text) {
            val cp = ch.code
            when {
                cp == DANDA || cp == DOUBLE_DANDA -> out.append(' ')
                isDevanagari(cp) -> out.append((cp + KANNADA_OFFSET).toChar())
                else -> out.append(ch)
            }
        }
        return out.toString()
    }
}
