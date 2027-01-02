package ex1

import kotlin.test.*

class FoldTest {
    @Test fun restoresMessage() {
        val m = "Hello, Team! Meet at 10:30. Élève."
        assertEquals(m, unprotect(protect(m)))
    }
    @Test fun knownValue() = assertEquals("Mh", protect("Qa"))
    @Test fun goldenRule() {
        val a = ('a'..'z').joinToString("")
        val out = protect(a)
        assertEquals(26, out.toSet().size)
        a.indices.forEach { assertNotEquals(a[it], out[it]) }
    }
}
