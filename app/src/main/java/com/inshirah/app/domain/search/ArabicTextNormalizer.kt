package com.inshirah.app.domain.search

/** Shared Arabic normalization for local search. It changes search keys only, never displayed text. */
object ArabicTextNormalizer {
    private val marks = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

    fun normalize(value: String): String = value
        .replace(marks, "")
        .replace('أ', 'ا')
        .replace('إ', 'ا')
        .replace('آ', 'ا')
        .replace('ٱ', 'ا')
        .replace('ؤ', 'و')
        .replace('ئ', 'ي')
        .replace('ى', 'ي')
        .replace('ة', 'ه')
        .replace("ـ", "")
        .replace(Regex("[٠-٩]")) { match ->
            ('0'.code + (match.value[0].code - '٠'.code)).toChar().toString()
        }
        .replace(Regex("\\s+"), " ")
        .trim()

    fun tokens(value: String): Set<String> = normalize(value)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .map { token -> token.removePrefix("ال") }
        .filter { it.length >= 2 }
        .toSet()
}
