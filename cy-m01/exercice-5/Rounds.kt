package ex5

import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import shared.permutation

private const val ROUNDS = 4
private const val NONCE = 16

private fun rotl(b: Int, n: Int) = ((b shl n) or (b ushr (8 - n))) and 0xff

/** Round keys tied to key, nonce and position. */
private fun roundKeys(key: String, nonce: ByteArray, i: Int): IntArray {
    val mac = Mac.getInstance("HmacSHA256")
    mac.init(SecretKeySpec(key.toByteArray(), "HmacSHA256"))
    mac.update(nonce)
    val n = i / 8
    mac.update(byteArrayOf((n shr 24).toByte(), (n shr 16).toByte(), (n shr 8).toByte(), n.toByte()))
    val block = mac.doFinal()
    val start = (i % 8) * ROUNDS
    return IntArray(ROUNDS) { block[start + it].toInt() and 0xff }
}

fun protect(data: ByteArray, key: String): ByteArray {
    require(key.isNotEmpty()) { "A key is required" }
    val nonce = ByteArray(NONCE).also { SecureRandom().nextBytes(it) }
    val table = permutation(256, key).table
    var prev = nonce[0].toInt() and 0xff
    val out = ByteArray(data.size) { i ->
        var x = (data[i].toInt() and 0xff) xor prev          // chaining
        for (k in roundKeys(key, nonce, i)) x = rotl(table[x xor k], 3)
        prev = x
        x.toByte()
    }
    return nonce + out
}

fun unprotect(message: ByteArray, key: String): ByteArray {
    require(key.isNotEmpty()) { "A key is required" }
    require(message.size >= NONCE) { "Message too short" }
    val nonce = message.copyOfRange(0, NONCE)
    val inverse = permutation(256, key).inverse
    var prev = nonce[0].toInt() and 0xff
    return ByteArray(message.size - NONCE) { i ->
        val c = message[NONCE + i].toInt() and 0xff
        var x = c
        for (k in roundKeys(key, nonce, i).reversedArray()) x = inverse[rotl(x, 5)] xor k
        val p = x xor prev
        prev = c
        p.toByte()
    }
}
