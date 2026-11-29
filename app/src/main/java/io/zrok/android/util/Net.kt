package io.zrok.android.util

/** Helpers to parse the "host:port" targets used by tunnel backends. */
object Net {

    fun hostOf(target: String): String =
        target.substringBefore("://")
            .substringBeforeLast(':')
            .removeSurrounding("[", "]")

    fun portOf(target: String): Int =
        target.substringAfterLast(':')
            .filter { it.isDigit() }
            .toIntOrNull() ?: 0

    fun isValidHostPort(target: String): Boolean {
        if (target.isBlank() || !target.contains(':')) return false
        return portOf(target) in 1..65535
    }
}
