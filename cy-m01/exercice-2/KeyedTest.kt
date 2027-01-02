package ex2

import kotlin.test.*

class KeyedTest {
    private val a = ('a'..'z').joinToString("")

    @Test fun restoresMessage() {
        val m = "Meet me at the Library, 5pm!"
        assertEquals(m, unprotect(protect(m, "mango"), "mango"))
    }
    @Test fun goldenRule() {
        repeat(100) { assertEquals(26, protect(a, "k$it").toSet().size) }
    }
    @Test fun farMoreThan25() {
        assertEquals(1000, (0 until 1000).map { protect(a, "k$it") }.toSet().size)
    }
    @Test fun emptyKeyRefused() {
        assertFailsWith<IllegalArgumentException> { protect("a", "") }
    }
}
