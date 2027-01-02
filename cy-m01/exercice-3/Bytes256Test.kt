package ex3

import kotlin.test.*

class Bytes256Test {
    private val all = (0..255).map { it.toChar() }.joinToString("")

    @Test fun allCharactersRoundTrip() =
        assertEquals(all, unprotect(protect(all, "s", "1"), "s", "1"))
    @Test fun goldenRule() = assertEquals(256, protect(all, "s", "1").toSet().size)
    @Test fun differentConversations() = assertEquals(
        1000, (0 until 1000).map { protect(all, "s", "$it") }.toSet().size)
    @Test fun rejectsAbove255() {
        assertFailsWith<IllegalArgumentException> { protect("€", "s", "1") }
    }
}
