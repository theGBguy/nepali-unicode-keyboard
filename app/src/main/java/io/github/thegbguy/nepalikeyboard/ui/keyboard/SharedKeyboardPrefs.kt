package io.github.thegbguy.nepalikeyboard.ui.keyboard

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.thegbguy.nepalikeyboard.data.emoji.EmojiRecents
import io.github.thegbguy.nepalikeyboard.domain.model.LanguageMode

/** Settings stored on the device, plus recently used emoji. Holds no typed text (clipboard items live in their own file). */
class SharedKeyboardPrefs(context: Context) : KeyboardPrefs {
    private val prefs = context.applicationContext.getSharedPreferences("keyboard", Context.MODE_PRIVATE)

    // Held strongly: SharedPreferences keeps listeners in a weak map
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    /** Calls [onChange] when a setting is changed elsewhere, e.g. the style picked in the app. */
    fun observe(onChange: () -> Unit) {
        listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
            .also(prefs::registerOnSharedPreferenceChangeListener)
    }

    fun stopObserving() {
        listener?.let(prefs::unregisterOnSharedPreferenceChangeListener)
        listener = null
    }

    override var nepaliStyle: LanguageMode
        get() = when (prefs.getString(KEY_STYLE, null)) {
            STYLE_TRADITIONAL -> LanguageMode.NEPALI
            else -> LanguageMode.TRANSLITERATION
        }
        set(value) = prefs.edit {
            putString(KEY_STYLE, if (value == LanguageMode.NEPALI) STYLE_TRADITIONAL else STYLE_ROMANIZED)
        }

    /** Nepali by default: that's why someone installs this keyboard. */
    override var typeNepali: Boolean
        get() = prefs.getBoolean(KEY_TYPE_NEPALI, true)
        set(value) = prefs.edit { putBoolean(KEY_TYPE_NEPALI, value) }

    override var keyHeight: Int
        get() = KeyHeight.decode(prefs.getString(KEY_HEIGHT, null))
        set(value) = prefs.edit { putString(KEY_HEIGHT, KeyHeight.encode(value)) }

    /** 0 until it's set: landscape then uses [keyHeight]. */
    override var keyHeightLandscape: Int
        get() = prefs.getString(KEY_HEIGHT_LANDSCAPE, null)?.let(KeyHeight::decode) ?: 0
        set(value) = prefs.edit {
            if (value == 0) remove(KEY_HEIGHT_LANDSCAPE) else putString(KEY_HEIGHT_LANDSCAPE, KeyHeight.encode(value))
        }

    override var letterSize: LetterSize
        get() = LetterSize.fromName(prefs.getString(KEY_LETTER_SIZE, null))
        set(value) = prefs.edit { putString(KEY_LETTER_SIZE, value.name) }

    /** 0 until it's set: Android's own touch-and-hold delay applies. */
    override var longPressMs: Int
        get() = prefs.getInt(KEY_LONG_PRESS, 0)
        set(value) = prefs.edit { putInt(KEY_LONG_PRESS, value) }

    /** Light tick on each key, on by default. Android's own touch-feedback setting still applies. */
    override var vibrate: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE, true)
        set(value) = prefs.edit { putBoolean(KEY_VIBRATE, value) }

    /** Key click sound, off by default. Plays at the phone's touch-sound volume. */
    override var sound: Boolean
        get() = prefs.getBoolean(KEY_SOUND, false)
        set(value) = prefs.edit { putBoolean(KEY_SOUND, value) }

    /** Follows the phone's light/dark setting by default. */
    override var theme: KeyboardTheme
        get() = KeyboardTheme.fromName(prefs.getString(KEY_THEME, null))
        set(value) = prefs.edit { putString(KEY_THEME, value.name) }

    override var keyBorders: Boolean
        get() = prefs.getBoolean(KEY_KEY_BORDERS, true)
        set(value) = prefs.edit { putBoolean(KEY_KEY_BORDERS, value) }

    override var emojiRecents: List<String>
        get() = EmojiRecents.decode(prefs.getString(KEY_EMOJI_RECENTS, null))
        set(value) = prefs.edit { putString(KEY_EMOJI_RECENTS, EmojiRecents.encode(value)) }

    /** On by default. Turning it off in Settings also deletes the saved items. */
    override var clipboardHistory: Boolean
        get() = prefs.getBoolean(KEY_CLIPBOARD_HISTORY, true)
        set(value) = prefs.edit { putBoolean(KEY_CLIPBOARD_HISTORY, value) }

    /** On by default. */
    override var smartSuggestions: Boolean
        get() = prefs.getBoolean(KEY_SMART_SUGGESTIONS, true)
        set(value) = prefs.edit { putBoolean(KEY_SMART_SUGGESTIONS, value) }

    /** On by default. */
    override var autoCapitalise: Boolean
        get() = prefs.getBoolean(KEY_AUTO_CAPITALISE, true)
        set(value) = prefs.edit { putBoolean(KEY_AUTO_CAPITALISE, value) }

    /** On by default. */
    override var wordSuggestions: Boolean
        get() = prefs.getBoolean(KEY_WORD_SUGGESTIONS, true)
        set(value) = prefs.edit { putBoolean(KEY_WORD_SUGGESTIONS, value) }

    /** Off until the user agrees in the keyboard or in Settings. */
    override var handwriting: Boolean
        get() = prefs.getBoolean(KEY_HANDWRITING, false)
        set(value) = prefs.edit { putBoolean(KEY_HANDWRITING, value) }

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_KEY_BORDERS = "key_borders"
        const val KEY_CLIPBOARD_HISTORY = "clipboard_history"
        const val KEY_SMART_SUGGESTIONS = "smart_suggestions"
        const val KEY_AUTO_CAPITALISE = "auto_capitalise"
        const val KEY_WORD_SUGGESTIONS = "word_suggestions"
        const val KEY_HANDWRITING = "handwriting"
        const val KEY_EMOJI_RECENTS = "emoji_recents"
        const val KEY_HEIGHT = "key_height"
        const val KEY_HEIGHT_LANDSCAPE = "key_height_landscape"
        const val KEY_LETTER_SIZE = "letter_size"
        const val KEY_LONG_PRESS = "long_press_ms"
        const val KEY_VIBRATE = "vibrate"
        const val KEY_SOUND = "sound"
        const val KEY_TYPE_NEPALI = "type_nepali"
        const val KEY_STYLE = "nepali_style"
        const val STYLE_ROMANIZED = "romanized"
        const val STYLE_TRADITIONAL = "traditional"
    }
}
