package ex3

import shared.permutation

/** Extended ASCII is taken as Latin-1 (codes 0..255). */
private fun tables(secret: String, id: String) = run {
    require(secret.isNotEmpty() && id.isNotEmpty()) { "Secret and id are required" }
    // The length prefix keeps ("ab","c") different from ("a","bc").
    permutation(256, "${secret.length}:$secret$id")
}

private fun convert(text: String, map: IntArray): String = text.map {
    require(it.code <= 255) { "Not extended ASCII: ${it.code}" }
    map[it.code].toChar()
}.joinToString("")

fun protect(text: String, secret: String, id: String) =
    convert(text, tables(secret, id).table)
fun unprotect(text: String, secret: String, id: String) =
    convert(text, tables(secret, id).inverse)
