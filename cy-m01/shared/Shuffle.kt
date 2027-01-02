package shared

import java.security.MessageDigest

class Tables(val table: IntArray, val inverse: IntArray)

/** Fisher-Yates shuffle driven by SHA-256, so the same seed gives the same table. */
fun permutation(size: Int, seed: String): Tables {
    var counter = 0
    var pool = ByteArray(0)
    var at = 0
    fun below(n: Int): Int {
        val limit = 0x100000000L - (0x100000000L % n) // no modulo bias
        var v: Long
        do {
            if (at + 4 > pool.size) {
                pool = MessageDigest.getInstance("SHA-256")
                    .digest("$seed\u0000${counter++}".toByteArray())
                at = 0
            }
            v = 0L
            repeat(4) { v = (v shl 8) or (pool[at++].toLong() and 0xff) }
        } while (v >= limit)
        return (v % n).toInt()
    }
    val table = IntArray(size) { it }
    for (i in size - 1 downTo 1) {
        val j = below(i + 1)
        table[i] = table[j].also { table[j] = table[i] }
    }
    val inverse = IntArray(size)
    table.forEachIndexed { i, v -> inverse[v] = i }
    return Tables(table, inverse)
}
