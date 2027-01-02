package ex5

import kotlin.test.*

class RoundsTest {
    @Test fun restoresEveryByte() {
        val data = ByteArray(1000) { it.toByte() }
        assertContentEquals(data, unprotect(protect(data, "k"), "k"))
    }
    @Test fun sameMessageDiffers() {
        val m = "hi".toByteArray()
        assertFalse(protect(m, "k").contentEquals(protect(m, "k")))
    }
    @Test fun wrongKeyFails() {
        val m = "a secret message".toByteArray()
        assertFalse(m.contentEquals(unprotect(protect(m, "right"), "wrong")))
    }
    @Test fun emptyMessage() =
        assertEquals(0, unprotect(protect(ByteArray(0), "k"), "k").size)
}
