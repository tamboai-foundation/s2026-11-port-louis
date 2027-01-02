package ex4

import kotlin.test.*

class PowerTest {
    private val p = Params(k = 45, e = 7, iv = 99)

    @Test fun restoresAccentsAndEmoji() {
        val m = "Bonjour l’équipe 👋"
        assertEquals(m, unprotect(protect(m, p), p))
    }
    @Test fun everyValidExponent() {
        for (e in 3..255 step 2) {
            val q = p.copy(e = e)
            assertEquals("abc xyz", unprotect(protect("abc xyz", q), q))
        }
    }
    @Test fun repeatedLettersVary() =
        assertTrue(protect("aaaaaaaa", p).toSet().size > 1)
    @Test fun evenExponentRefused() {
        assertFailsWith<IllegalArgumentException> { p.copy(e = 4) }
    }
}
