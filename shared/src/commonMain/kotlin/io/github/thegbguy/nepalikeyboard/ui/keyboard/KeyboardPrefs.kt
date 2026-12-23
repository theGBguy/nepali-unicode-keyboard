package io.github.thegbguy.nepalikeyboard.ui.keyboard

import io.github.thegbguy.nepalikeyboard.domain.model.LanguageMode
import io.github.thegbguy.nepalikeyboard.ui.keyboard.layouts.NepaliLayout

/**
 * Letter-key heights in dp (points on iOS); the digit row is 6 shorter. Three presets, or any height
 * in [MIN]..[MAX] set by dragging in Settings.
 */
object KeyHeight {
    const val SHORT = 36
    const val NORMAL = 42
    const val TALL = 48
    const val MIN = 28
    const val MAX = 64

    private val presets = mapOf("SHORT" to SHORT, "NORMAL" to NORMAL, "TALL" to TALL)

    /** Presets are stored by name, as in versions that had nothing else; other heights as a number. */
    fun encode(height: Int): String = presets.entries.firstOrNull { it.value == height }?.key ?: height.toString()

    fun decode(stored: String?): Int = presets[stored] ?: stored?.toIntOrNull()?.coerceIn(MIN, MAX) ?: NORMAL

    /** [height], or less if the strip and the tallest layout would take more than [share] of the screen. */
    fun fit(height: Int, screenHeight: Int, share: Float): Int {
        val rows = NepaliLayout.getLayout().rows.size
        val fitting = ((screenHeight * share - STRIP) / rows - ROW_GAP).toInt()
        return minOf(height, fitting.coerceAtLeast(MIN))
    }

    private const val STRIP = 40
    private const val ROW_GAP = 7
}

/** Size of the letters on the keys, times the normal size. */
enum class LetterSize(val scale: Float) {
    NORMAL(1f), LARGE(1.2f), LARGEST(1.4f);

    companion object {
        fun fromName(name: String?): LetterSize = entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

/** How the keyboard looks and feels; read by the keyboard view. */
data class KeyFeel(
    /** Key height in portrait; see [KeyHeight]. */
    val height: Int = KeyHeight.NORMAL,
    val vibrate: Boolean = true,
    val sound: Boolean = false,
    val theme: KeyboardTheme = KeyboardTheme.SYSTEM,
    /** Off draws flat keys: no key fill or shadow, the letters straight on the background. */
    val keyBorders: Boolean = true,
    /** Key height in landscape; 0 until it's set, which uses [height]. */
    val landscapeHeight: Int = 0,
    val letterSize: LetterSize = LetterSize.NORMAL,
    /** How long a key is held for its corner character, in ms; 0 until it's set, for the platform's own time. */
    val longPressMs: Int = 0
) {
    /**
     * Font size for a letter normally drawn at [size] on a key [keyHeight] tall. Large letters stay
     * within the key, so short keys may not reach the full size.
     */
    fun fontSize(size: Float, keyHeight: Float): Float = maxOf(size, minOf(size * letterSize.scale, keyHeight * 0.65f))

    /**
     * How far down to draw [text] once it's enlarged to [fontSize] from [size]. Devanagari hangs from
     * a line at the top of the letter, which would run into the corner hint. Every letter moves, with
     * a hint or not, so a row keeps one line; signs that hang below (ु ू ृ ्) would leave the key.
     */
    fun letterDrop(text: String, size: Float, fontSize: Float): Float {
        val letter = text.firstOrNull()?.let { it in '\u0900'..'\u0963' && it !in '\u0941'..'\u0944' && it != '\u094D' } == true
        return if (letter) (fontSize - size) * 0.55f else 0f
    }

    fun height(landscape: Boolean): Int = if (landscape && landscapeHeight > 0) landscapeHeight else height
}

/** Keyboard settings the view model reads and writes. */
interface KeyboardPrefs {
    /** How the user types Nepali: [LanguageMode.TRANSLITERATION] (Romanized) or [LanguageMode.NEPALI] (traditional layout). */
    var nepaliStyle: LanguageMode

    /** Whether the user last chose Nepali with the language key; restored on the next normal field. */
    var typeNepali: Boolean

    var keyHeight: Int
    var keyHeightLandscape: Int
    var letterSize: LetterSize
    var longPressMs: Int
    var vibrate: Boolean
    var sound: Boolean
    var theme: KeyboardTheme
    var keyBorders: Boolean

    /** Recently used emoji, most recent first. */
    var emojiRecents: List<String>

    /** Whether the clipboard panel keeps copied and pasted text on the phone. */
    var clipboardHistory: Boolean
    /** Whether the strip offers conversions of what's typed (amounts, dates, units). */
    var smartSuggestions: Boolean
    /** Whether English starts a capital where the field asks for one (a new sentence, by default). */
    var autoCapitalise: Boolean

    /** Whether the strip completes and corrects English words as they're typed. */
    var wordSuggestions: Boolean
    /** The user agreed to handwriting (Google model download and ML Kit diagnostics). */
    var handwriting: Boolean

    val feel: KeyFeel get() = KeyFeel(keyHeight, vibrate, sound, theme, keyBorders, keyHeightLandscape, letterSize, longPressMs)
}

/** Used by tests and until the IME service supplies the stored settings. */
class InMemoryKeyboardPrefs(
    override var nepaliStyle: LanguageMode = LanguageMode.TRANSLITERATION,
    override var typeNepali: Boolean = false,
    override var keyHeight: Int = KeyHeight.NORMAL,
    override var vibrate: Boolean = true,
    override var sound: Boolean = false,
    override var emojiRecents: List<String> = emptyList(),
    override var clipboardHistory: Boolean = true,
    override var smartSuggestions: Boolean = true,
    override var autoCapitalise: Boolean = true,
    override var wordSuggestions: Boolean = true,
    override var handwriting: Boolean = false,
    override var theme: KeyboardTheme = KeyboardTheme.SYSTEM,
    override var keyBorders: Boolean = true,
    override var keyHeightLandscape: Int = 0,
    override var letterSize: LetterSize = LetterSize.NORMAL,
    override var longPressMs: Int = 0
) : KeyboardPrefs
