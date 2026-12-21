package com.inshirah.app.domain.personal

object PersonalPinRules {
    const val PIN_LENGTH = 6
    private const val LOCKOUT_THRESHOLD = 5
    private const val BASE_LOCKOUT_MILLIS = 30_000L
    private const val MAX_LOCKOUT_MILLIS = 15 * 60_000L
    const val MAX_TRACKED_FAILURES = 10

    fun normalize(value: String): String {
        val normalized = value.map { character ->
            val digit = Character.digit(character, 10)
            require(digit in 0..9) { "The PIN must contain digits only." }
            ('0'.code + digit).toChar()
        }.joinToString("")
        require(normalized.length == PIN_LENGTH) { "The PIN must contain exactly six digits." }
        return normalized
    }

    fun nextFailureCount(previousFailures: Int): Int =
        (previousFailures.coerceIn(0, MAX_TRACKED_FAILURES - 1) + 1)

    fun lockoutDelayMillis(failures: Int): Long {
        if (failures < LOCKOUT_THRESHOLD) return 0L
        val exponent = (failures - LOCKOUT_THRESHOLD).coerceIn(0, 5)
        return (BASE_LOCKOUT_MILLIS * (1L shl exponent)).coerceAtMost(MAX_LOCKOUT_MILLIS)
    }
}
