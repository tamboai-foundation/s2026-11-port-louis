package ex1

/** "Keyboard fold": the alphabet in QWERTY order, folded in half. */
private const val ORDER = "qwertyuiopasdfghjklzxcvbnm"

fun protect(text: String): String = text.map { ch ->
    if (ch !in 'a'..'z' && ch !in 'A'..'Z') ch
    else {
        val out = ORDER[25 - ORDER.indexOf(ch.lowercaseChar())]
        if (ch.isUpperCase()) out.uppercaseChar() else out
    }
}.joinToString("")

/** The fold is its own inverse. */
fun unprotect(text: String): String = protect(text)
