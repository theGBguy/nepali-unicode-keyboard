package io.github.thegbguy.nepalikeyboard.ui.keyboard

/**
 * Keeps letters in the order they were touched. A key types when it's released (so a long-press
 * can type something else), but fast typists touch the next key before letting go of the last one,
 * and may then lift the two in either order. So touching any key first types the one still held.
 *
 * One per keyboard; main thread only.
 */
class KeyRollover {
    private var held: Press? = null

    /**
     * A key was touched. [type] runs once: on [Press.release], or as soon as another key is touched
     * if this one [rolls]. Keys that change the layout or shift shouldn't roll: they'd change the
     * key under the other finger.
     */
    fun press(rolls: Boolean, type: () -> Unit): Press {
        held?.release()
        return Press(type).also { held = if (rolls) it else null }
    }

    inner class Press internal constructor(private val type: () -> Unit) {
        private var done = false

        /** The finger lifted, or another key was touched: types unless that already happened. */
        fun release() {
            if (finish()) type()
        }

        /** Ends the press without typing, for a long-press or a cancelled touch. False if it has already typed. */
        fun finish(): Boolean {
            if (held === this) held = null
            if (done) return false
            done = true
            return true
        }
    }
}
