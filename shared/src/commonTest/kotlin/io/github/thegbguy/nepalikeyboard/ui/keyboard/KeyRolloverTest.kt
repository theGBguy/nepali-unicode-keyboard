package io.github.thegbguy.nepalikeyboard.ui.keyboard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class KeyRolloverTest {
    private val rollover = KeyRollover()
    private var typed = ""

    private fun touch(key: String, rolls: Boolean = true) = rollover.press(rolls) { typed += key }

    @Test
    fun `overlapping keys type in the order they were touched`() {
        val k = touch("k")
        val a = touch("a")
        assertEquals("k", typed)
        a.release()
        k.release()
        assertEquals("ka", typed)
    }

    @Test
    fun `a key on its own types on release`() {
        val k = touch("k")
        assertEquals("", typed)
        k.release()
        assertEquals("k", typed)
    }

    @Test
    fun `a long-press replaces the key unless it has already typed`() {
        val k = touch("k")
        assertTrue(k.finish())
        k.release()
        assertEquals("", typed)

        val g = touch("g")
        touch("h")
        assertFalse(g.finish())
        assertEquals("g", typed)
    }

    @Test
    fun `shift waits for its release`() {
        val shift = touch("⇧", rolls = false)
        touch("a").release()
        assertEquals("a", typed)
        shift.release()
        assertEquals("a⇧", typed)
    }
}
