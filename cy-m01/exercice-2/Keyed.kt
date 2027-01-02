package ex2

import shared.permutation

private fun convert(text: String, map: IntArray): String = text.map { ch ->
    when (ch) {
        in 'a'..'z' -> 'a' + map[ch - 'a']
        in 'A'..'Z' -> 'A' + map[ch - 'A']
        else -> ch
    }
}.joinToString("")

private fun tables(key: String) =
    permutation(26, key.also { require(it.isNotEmpty()) { "A key is required" } })

fun protect(text: String, key: String) = convert(text, tables(key).table)
fun unprotect(text: String, key: String) = convert(text, tables(key).inverse)
