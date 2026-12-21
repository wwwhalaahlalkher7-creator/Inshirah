package com.inshirah.app.domain.tasbih

/** Input and arithmetic rules shared by the UI, repository, and unit tests. */
object TasbihCounterRules {
    const val MIN_TARGET = 1
    const val MAX_TARGET = 1_000_000
    const val MAX_COUNT = Int.MAX_VALUE

    fun normalizeTitle(value: String): String? = value
        .trim()
        .replace(Regex("\\s+"), " ")
        .takeIf { it.length in 2..60 }

    fun parseTarget(value: String): Int? = value.trim()
        .map { character ->
            when (character) {
                in '\u0660'..'\u0669' -> '0' + (character - '\u0660')
                in '\u06F0'..'\u06F9' -> '0' + (character - '\u06F0')
                else -> character
            }
        }
        .joinToString("")
        .toIntOrNull()
        ?.takeIf { it in MIN_TARGET..MAX_TARGET }

    fun increment(current: Int): Int = if (current >= MAX_COUNT) MAX_COUNT else current.coerceAtLeast(0) + 1

    fun decrement(current: Int): Int = if (current <= 0) 0 else current - 1

    fun progress(current: Int, target: Int): Float =
        (current.coerceAtLeast(0).toFloat() / target.coerceAtLeast(MIN_TARGET).toFloat()).coerceIn(0f, 1f)
}
