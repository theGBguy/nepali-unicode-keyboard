package io.github.thegbguy.nepalikeyboard.ui.keyboard

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KeyHeightTest {
    @Test
    fun `presets keep the names older versions stored`() {
        assertEquals("TALL", KeyHeight.encode(KeyHeight.TALL))
        assertEquals(KeyHeight.TALL, KeyHeight.decode("TALL"))
        assertEquals(KeyHeight.NORMAL, KeyHeight.decode(null))
        assertEquals(KeyHeight.NORMAL, KeyHeight.decode("HUGE"))
    }

    @Test
    fun `other heights are stored as numbers and kept in range`() {
        assertEquals("45", KeyHeight.encode(45))
        assertEquals(45, KeyHeight.decode("45"))
        assertEquals(KeyHeight.MAX, KeyHeight.decode("900"))
    }

    @Test
    fun `keys shrink to fit a short screen`() {
        assertEquals(42, KeyHeight.fit(42, screenHeight = 850, share = 0.6f))
        assertEquals(KeyHeight.MIN, KeyHeight.fit(42, screenHeight = 360, share = 0.6f))
        assertTrue(KeyHeight.fit(64, screenHeight = 390, share = 0.8f) in 35..40)
    }

    @Test
    fun `landscape uses the portrait height until it has its own`() {
        assertEquals(42, KeyFeel().height(landscape = true))
        assertEquals(34, KeyFeel(landscapeHeight = 34).height(landscape = true))
        assertEquals(42, KeyFeel(landscapeHeight = 34).height(landscape = false))
    }
}
