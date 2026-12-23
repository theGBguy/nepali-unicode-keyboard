package io.github.thegbguy.nepalikeyboard.ui.keyboard

import io.github.thegbguy.nepalikeyboard.domain.clipboard.ClipItem
import io.github.thegbguy.nepalikeyboard.domain.clipboard.ClipboardSource
import io.github.thegbguy.nepalikeyboard.domain.clipboard.CopiedText
import io.github.thegbguy.nepalikeyboard.domain.clipboard.InMemoryClipboardStorage
import io.github.thegbguy.nepalikeyboard.domain.model.CapsMode
import io.github.thegbguy.nepalikeyboard.domain.model.EnterAction
import io.github.thegbguy.nepalikeyboard.domain.model.FieldInfo
import io.github.thegbguy.nepalikeyboard.domain.model.FieldKind
import io.github.thegbguy.nepalikeyboard.domain.model.KeyData
import io.github.thegbguy.nepalikeyboard.domain.model.KeyType
import io.github.thegbguy.nepalikeyboard.domain.model.LanguageMode
import io.github.thegbguy.nepalikeyboard.domain.voice.VoiceError
import io.github.thegbguy.nepalikeyboard.domain.voice.VoiceInput
import io.github.thegbguy.nepalikeyboard.domain.voice.VoiceListener
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The shared controller against a fake field, so the typing logic is also checked on the iOS
 * simulator. The Android view-model tests in the app cover the same controller in more detail
 * through the InputConnection adapter.
 */
class KeyboardControllerTest {

    private lateinit var keyboard: KeyboardController
    private lateinit var field: FakeEditor

    private val space = KeyData(" ", keyType = KeyType.ACTION)
    private val enter = KeyData("↵", keyType = KeyType.ACTION)
    private val backspace = KeyData("⌫", keyType = KeyType.FUNCTION)
    private val globe = KeyData("🌐", keyType = KeyType.FUNCTION)
    private val shift = KeyData("⇧", keyType = KeyType.MODIFIER)
    private var now = 1_000L

    @BeforeTest
    fun setUp() {
        field = FakeEditor()
        keyboard = KeyboardController().also {
            it.editor = { field }
            it.prefs = InMemoryKeyboardPrefs(typeNepali = false)
            it.clock = { now }
        }
        keyboard.onInputStarted(FieldInfo())
    }

    @AfterTest
    fun tearDown() = keyboard.close()

    private fun type(text: String) = text.forEach { keyboard.onKeyClick(KeyData(it.toString())) }

    private fun language() = keyboard.state.value.currentLanguage

    @Test
    fun `English letters are typed as they are`() {
        type("hi")
        keyboard.onKeyClick(space)
        assertEquals("hi ", field.shown)
    }

    @Test
    fun `a Romanized word is composed in Latin and committed as Devanagari on space`() {
        keyboard.onKeyClick(globe)
        assertEquals(LanguageMode.TRANSLITERATION, language())
        type("namaste")
        assertEquals("", field.text)
        assertEquals("namaste", field.composing)
        assertTrue(keyboard.state.value.showSuggestionBar)

        keyboard.onKeyClick(space)
        assertEquals("नमस्ते ", field.shown)
        assertTrue(keyboard.state.value.transliterationBuffer.isEmpty())
    }

    @Test
    fun `backspace edits the Romanized word before touching the text`() {
        field.text = "a "
        keyboard.onKeyClick(globe)
        type("ghar")
        keyboard.onKeyClick(backspace)
        assertEquals("gha", field.composing)
        assertEquals("a ", field.text)
    }

    @Test
    fun `backspace on the only Romanized letter removes it`() {
        field.text = "a "
        keyboard.onKeyClick(globe)
        type("y")
        keyboard.onKeyClick(backspace)
        assertEquals("a ", field.shown)
        assertTrue(keyboard.state.value.transliterationBuffer.isEmpty())
        keyboard.onKeyClick(backspace)
        assertEquals("a", field.shown)
    }

    @Test
    fun `a full stop ends the Romanized word as a danda`() {
        keyboard.onKeyClick(globe)
        type("namaste.")
        assertEquals("नमस्ते।", field.shown)
    }

    private fun cursorMoved() = keyboard.onCursorMoved(stillComposing = false, hasComposing = false, hasSelection = false)

    private fun stripLabels() = keyboard.state.value.smartActions.map { it.label }

    @Test
    fun `the English full stop stays on offer through the following space`() {
        keyboard.onKeyClick(globe)
        type("ho.")
        cursorMoved()
        assertEquals(listOf("। → ."), stripLabels())
        keyboard.onKeyClick(space)
        cursorMoved()
        assertEquals(listOf("। → ."), stripLabels())
        keyboard.onSmartActionClick(keyboard.state.value.smartActions.single())
        assertEquals("हो. ", field.shown)
    }

    @Test
    fun `a decimal point that becomes a danda on space offers the full stop`() {
        keyboard.onKeyClick(globe)
        type("1.")
        keyboard.onKeyClick(space)
        cursorMoved()
        assertEquals("१। ", field.shown)
        keyboard.onSmartActionClick(keyboard.state.value.smartActions.single())
        assertEquals("१. ", field.shown)
    }

    @Test
    fun `the full stop offer ends with the next word`() {
        keyboard.onKeyClick(globe)
        type("ho.")
        keyboard.onKeyClick(space)
        type("k")
        cursorMoved()
        assertTrue(keyboard.state.value.smartActions.none { it.label == "। → ." })
        keyboard.onKeyClick(space)
        cursorMoved()
        assertTrue(stripLabels().isEmpty())
    }

    @Test
    fun `a vowel sign after अ becomes the vowel letter`() {
        keyboard.prefs.nepaliStyle = LanguageMode.NEPALI
        keyboard.onKeyClick(globe)
        assertEquals(LanguageMode.NEPALI, language())
        type("अा")
        assertEquals("आ", field.shown)
    }

    @Test
    fun `backspace removes a whole emoji`() {
        field.text = "ok 👍🏽"
        keyboard.onKeyClick(backspace)
        assertEquals("ok ", field.shown)
    }

    @Test
    fun `backspace deletes a selection as a whole`() {
        field.selection = "selected"
        keyboard.onKeyClick(backspace)
        assertEquals("", field.selection)
    }

    @Test
    fun `enter runs the field's action or inserts a line or sends a key`() {
        keyboard.onInputStarted(FieldInfo(enterAction = EnterAction.SEND, imeActionId = 4))
        keyboard.onKeyClick(enter)
        assertEquals(listOf(4), field.actions)

        keyboard.onInputStarted(FieldInfo())
        keyboard.onKeyClick(enter)
        assertEquals("\n", field.text)

        keyboard.onInputStarted(FieldInfo(sendsKeyEvents = true))
        keyboard.onKeyClick(enter)
        assertEquals(1, field.enterKeys)
    }

    @Test
    fun `enter commits the Romanized word first`() {
        keyboard.onKeyClick(globe)
        type("ghar")
        keyboard.onKeyClick(enter)
        assertEquals("घर\n", field.shown)
    }

    @Test
    fun `fields that only take ASCII open in English and keep the Nepali choice`() {
        keyboard.onKeyClick(globe)
        assertEquals(LanguageMode.TRANSLITERATION, language())
        keyboard.onInputStarted(FieldInfo(asciiOnly = true))
        assertEquals(LanguageMode.ENGLISH, language())
        keyboard.onInputStarted(FieldInfo())
        assertEquals(LanguageMode.TRANSLITERATION, language())
    }

    @Test
    fun `password fields open in English`() {
        keyboard.prefs.typeNepali = true
        keyboard.onInputStarted(FieldInfo(kind = FieldKind.PASSWORD, isPrivate = true, noLearning = true))
        assertEquals(LanguageMode.ENGLISH, language())
    }

    @Test
    fun `clear all clears the phone's current copy unless it's pinned`() {
        val clipboard = object : ClipboardSource {
            var copied: CopiedText? = CopiedText("copied", sensitive = false)
            override fun read() = copied
            override fun observe(onCopy: (() -> Unit)?) {}
            override fun recentCopyId(withinMillis: Long): Long? = null
            override fun clear() {
                copied = null
            }
        }
        val storage = InMemoryClipboardStorage(listOf(ClipItem("older", time = 1)))
        keyboard.clipboardSource = clipboard
        keyboard.clipboardStorage = storage

        keyboard.openClipboard()
        keyboard.onClipClearAll()
        assertNull(clipboard.copied)
        assertEquals(emptyList(), storage.load())
    }

    @Test
    fun `with history off the clipboard panel offers to turn it on and reads nothing`() {
        var reads = 0
        val clipboard = object : ClipboardSource {
            override fun read(): CopiedText? { reads++; return CopiedText("copied", sensitive = false) }
            override fun observe(onCopy: (() -> Unit)?) {}
            override fun recentCopyId(withinMillis: Long): Long? = null
            override fun clear() {}
        }
        val storage = InMemoryClipboardStorage()
        val prefs = InMemoryKeyboardPrefs(typeNepali = false, clipboardHistory = false)
        keyboard.prefs = prefs
        keyboard.clipboardSource = clipboard
        keyboard.clipboardStorage = storage

        keyboard.openClipboard()
        assertTrue(keyboard.currentState.showClipboard)
        assertTrue(keyboard.currentState.clipboardOff)
        assertNull(keyboard.currentState.copied)
        assertEquals(0, reads)

        keyboard.onClipboardTurnOn()
        assertTrue(prefs.clipboardHistory)
        assertFalse(keyboard.currentState.clipboardOff)
        assertEquals("copied", keyboard.currentState.copied?.text)
        assertEquals(listOf("copied"), storage.load().map { it.text })
    }

    @Test
    fun `closing the panel forgets the history-off card`() {
        keyboard.prefs = InMemoryKeyboardPrefs(typeNepali = false, clipboardHistory = false)
        keyboard.openClipboard()
        keyboard.closeClipboard()
        assertFalse(keyboard.currentState.clipboardOff)
    }

    @Test
    fun `moving the cursor away from the Romanized word ends it`() {
        keyboard.onKeyClick(globe)
        type("ghar")
        keyboard.onCursorMoved(stillComposing = true, hasComposing = true, hasSelection = false)
        assertEquals("ghar", keyboard.currentState.transliterationBuffer.romanizedText)

        keyboard.onCursorMoved(stillComposing = false, hasComposing = true, hasSelection = false)
        assertTrue(keyboard.currentState.transliterationBuffer.isEmpty())
        assertEquals("ghar", field.text) // kept as typed, like Android's finishComposingText
        type("a")
        assertEquals("a", field.composing)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `watchState reports the current state and each change`() = runTest {
        val watched = KeyboardController { backgroundScope }.also { it.editor = { field } }
        val seen = mutableListOf<LanguageMode>()
        val watch = watched.watchState { seen += it.currentLanguage }
        runCurrent()
        watched.onKeyClick(globe)
        runCurrent()
        watch.cancel()
        watched.onKeyClick(globe)
        runCurrent()
        assertEquals(listOf(LanguageMode.ENGLISH, LanguageMode.TRANSLITERATION), seen)
    }

    /** Taps Shift twice, [gap] ms apart. */
    private fun doubleTapShift(gap: Long) {
        keyboard.onKeyClick(shift)
        now += gap
        keyboard.onKeyClick(shift)
    }

    /** Types [text] with the keys of the layout on screen, so Shift gives their capitals. */
    private fun typeKeys(text: String) = text.forEach { c ->
        keyboard.onKeyClick(keyboard.state.value.currentLayout.rows.flatten().first { it.primary == c.toString() })
    }

    @Test
    fun `a double tap on Shift at phone speed locks caps`() {
        doubleTapShift(350)
        assertTrue(keyboard.state.value.isCapsLock)
    }

    @Test
    fun `a slow second tap on Shift turns it off instead of locking`() {
        doubleTapShift(500)
        assertFalse(keyboard.state.value.isCapsLock)
        assertFalse(keyboard.state.value.isShifted)
    }

    @Test
    fun `holding Shift locks caps`() {
        keyboard.onShiftLongPress()
        assertTrue(keyboard.state.value.isCapsLock)
        assertTrue(keyboard.state.value.isShifted)
    }

    @Test
    fun `a single Shift tap capitalises one letter`() {
        keyboard.onKeyClick(shift)
        typeKeys("hi")
        assertEquals("Hi", field.shown)
    }

    @Test
    fun `letters stay capital while caps is locked`() {
        keyboard.onShiftLongPress()
        typeKeys("nepal")
        assertEquals("NEPAL", field.shown)
        assertTrue(keyboard.state.value.isCapsLock)
    }

    @Test
    fun `a tap on Shift while locked unlocks caps`() {
        doubleTapShift(350)
        now += 2_000
        keyboard.onKeyClick(shift)
        assertFalse(keyboard.state.value.isCapsLock)
        assertFalse(keyboard.state.value.isShifted)
        typeKeys("ok")
        assertEquals("ok", field.shown)
    }

    @Test
    fun `switching language clears caps lock`() {
        keyboard.onShiftLongPress()
        keyboard.onKeyClick(globe)
        assertEquals(LanguageMode.TRANSLITERATION, language())
        assertFalse(keyboard.state.value.isCapsLock)
        assertFalse(keyboard.state.value.isShifted)
        typeKeys("namaste")
        assertEquals("namaste", field.composing)
    }

    @Test
    fun `caps can't be locked while typing Nepali`() {
        keyboard.onKeyClick(globe)
        doubleTapShift(100)
        assertFalse(keyboard.state.value.isCapsLock)
        keyboard.onShiftLongPress()
        assertFalse(keyboard.state.value.isCapsLock)
        assertTrue(keyboard.state.value.isShifted) // the hold still counts as a Shift tap
    }

    /** Starts a field that asks for [mode], like a message box asking for sentence capitals. */
    private fun startField(mode: CapsMode = CapsMode.SENTENCES) = keyboard.onInputStarted(FieldInfo(capsMode = mode))

    /** Types [text] with the on-screen keys: letters from the layout (so Shift applies), the rest as is. */
    private fun typeText(text: String) = text.forEach { c ->
        val key = if (c == ' ') space
        else keyboard.state.value.currentLayout.rows.flatten().firstOrNull { it.primary == c.toString() } ?: KeyData(c.toString())
        keyboard.onKeyClick(key)
    }

    @Test
    fun `a sentence field starts with a capital`() {
        startField()
        assertTrue(keyboard.state.value.isShifted)
        typeText("hi there")
        assertEquals("Hi there", field.shown)
    }

    @Test
    fun `a new sentence after a full stop and a space gets a capital`() {
        startField()
        typeText("hi. how are you? fine")
        assertEquals("Hi. How are you? Fine", field.shown)
    }

    @Test
    fun `deleting back to the start of a sentence turns Shift on again`() {
        startField()
        typeText("ok. y")
        assertFalse(keyboard.state.value.isShifted)
        keyboard.onKeyClick(backspace)
        assertTrue(keyboard.state.value.isShifted)
    }

    @Test
    fun `turning Shift off at the start of a sentence sticks until the text changes`() {
        startField()
        keyboard.onKeyClick(shift)
        assertFalse(keyboard.state.value.isShifted)
        keyboard.onCursorMoved(stillComposing = true, hasComposing = false, hasSelection = false) // iOS reports every tap
        assertFalse(keyboard.state.value.isShifted)
        typeText("iphone. a")
        assertEquals("iphone. A", field.shown)
    }

    @Test
    fun `a double tap at the start of a sentence locks caps`() {
        startField()
        doubleTapShift(300)
        assertTrue(keyboard.state.value.isCapsLock)
        typeText("ok")
        assertEquals("OK", field.shown)
    }

    @Test
    fun `Shift then a letter then Shift is not a double tap`() {
        keyboard.onKeyClick(shift)
        typeText("i")
        now += 200
        keyboard.onKeyClick(shift)
        assertFalse(keyboard.state.value.isCapsLock)
        assertTrue(keyboard.state.value.isShifted)
    }

    @Test
    fun `no capitals when the setting is off`() {
        keyboard.prefs = InMemoryKeyboardPrefs(typeNepali = false, autoCapitalise = false)
        startField()
        assertFalse(keyboard.state.value.isShifted)
        typeText("hi. there")
        assertEquals("hi. there", field.shown)
    }

    @Test
    fun `no capitals where the field doesn't ask for them`() {
        startField(CapsMode.NONE)
        typeText("hi. there")
        assertEquals("hi. there", field.shown)
    }

    @Test
    fun `Romanized typing is never capitalised`() {
        startField()
        keyboard.onKeyClick(globe)
        assertEquals(LanguageMode.TRANSLITERATION, language())
        assertFalse(keyboard.state.value.isShifted)
        typeText("namaste")
        assertEquals("namaste", field.composing)
        keyboard.onKeyClick(space)
        keyboard.onKeyClick(globe)
        assertFalse(keyboard.state.value.isShifted) // back in English, mid-sentence after नमस्ते
        typeText(". ")
        assertTrue(keyboard.state.value.isShifted)
    }

    @Test
    fun `a name field capitalises each word`() {
        startField(CapsMode.WORDS)
        typeText("ram bahadur")
        assertEquals("Ram Bahadur", field.shown)
    }

    @Test
    fun `an all-capitals field types capitals`() {
        startField(CapsMode.CHARACTERS)
        typeText("ba 1")
        assertEquals("BA 1", field.shown)
        assertFalse(keyboard.state.value.isCapsLock)
    }

    private class FakeVoice : VoiceInput {
        lateinit var events: VoiceListener
        var starts = 0
        override fun isRecognitionAvailable() = true
        override fun setListener(listener: VoiceListener) { events = listener }
        override fun startListening() { starts++ }
        override fun stopListening() {}
        override fun destroy() {}
    }

    @Test
    fun `a voice error stays until a key is pressed or voice is tried again`() {
        val voice = FakeVoice()
        keyboard.setVoiceInput(voice) { true }
        keyboard.toggleVoiceInput()
        voice.events.onReadyForSpeech()
        voice.events.onError(VoiceError.NOT_UNDERSTOOD)
        assertEquals(VoiceError.NOT_UNDERSTOOD, keyboard.state.value.voiceError)
        assertFalse(keyboard.state.value.isVoiceListening)

        keyboard.toggleVoiceInput()
        assertEquals(2, voice.starts)
        assertNull(keyboard.state.value.voiceError)

        voice.events.onError(VoiceError.NO_SPEECH)
        type("a")
        assertNull(keyboard.state.value.voiceError)
        assertEquals("a", field.shown)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `holding backspace keeps deleting until it's released`() = runTest {
        val repeating = KeyboardController { backgroundScope }.also { it.editor = { field } }
        field.text = "abcdefghij"
        repeating.onBackspaceLongPressStart()
        advanceTimeBy(499)
        runCurrent()
        assertEquals("abcdefghij", field.text) // nothing before the initial delay
        advanceTimeBy(1)
        runCurrent()
        assertEquals("abcdefghi", field.text)
        advanceTimeBy(100)
        runCurrent()
        assertEquals("abcdefgh", field.text)
        repeating.onBackspaceLongPressEnd()
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals("abcdefgh", field.text)
    }
}
