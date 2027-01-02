package ex4

/** y = k * x^e mod 257, where x mixes the byte with the previous result. */
private const val P = 257

private fun modPow(base: Int, exp: Int): Int {
    var r = 1
    var b = base % P
    var e = exp
    while (e > 0) {
        if (e % 2 == 1) r = r * b % P
        b = b * b % P
        e /= 2
    }
    return r
}

data class Params(val k: Int, val e: Int, val iv: Int) {
    init {
        require(k in 1..256) { "k must be 1..256" }
        require(e in 3..255 && e % 2 == 1) { "e must be odd, 3..255" }
        require(iv in 0..255) { "iv must be 0..255" }
    }
}

fun protect(text: String, p: Params): List<Int> {
    var prev = p.iv
    return text.toByteArray(Charsets.UTF_8).map { byte ->
        val x = ((byte.toInt() and 0xff) + prev) % 256 + 1 // 1..256
        val y = p.k * modPow(x, p.e) % P                   // 1..256
        prev = y - 1
        y
    }
}

fun unprotect(numbers: List<Int>, p: Params): String {
    val d = (1..255 step 2).first { p.e * it % 256 == 1 } // inverse of e
    val kInv = modPow(p.k, P - 2)                         // Fermat
    var prev = p.iv
    val bytes = numbers.map { y ->
        val x = modPow(y * kInv % P, d)
        val byte = (x - 1 - prev + 256) % 256
        prev = y - 1
        byte.toByte()
    }
    return bytes.toByteArray().toString(Charsets.UTF_8)
}
