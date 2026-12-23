package io.github.thegbguy.nepalikeyboard.service

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.inputmethodservice.InputMethodService.Insets
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.thegbguy.nepalikeyboard.MainActivity
import io.github.thegbguy.nepalikeyboard.data.clipboard.FileClipboardStorage
import io.github.thegbguy.nepalikeyboard.data.clipboard.SystemClipboardSource
import io.github.thegbguy.nepalikeyboard.data.emoji.EmojiData
import io.github.thegbguy.nepalikeyboard.data.handwriting.MlKitHandwriting
import io.github.thegbguy.nepalikeyboard.domain.model.FieldInfo
import io.github.thegbguy.nepalikeyboard.domain.model.from
import io.github.thegbguy.nepalikeyboard.domain.transliteration.NepaliWordList
import io.github.thegbguy.nepalikeyboard.domain.transliteration.loadAsync
import io.github.thegbguy.nepalikeyboard.domain.english.EnglishWordList
import io.github.thegbguy.nepalikeyboard.domain.english.loadAsync
import io.github.thegbguy.nepalikeyboard.domain.voice.SpeechRecognitionManager
import io.github.thegbguy.nepalikeyboard.locale.AppLanguage
import io.github.thegbguy.nepalikeyboard.ui.keyboard.ComposeKeyboardView
import io.github.thegbguy.nepalikeyboard.ui.keyboard.InputConnectionEditor
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyboardController
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyboardViewModel
import io.github.thegbguy.nepalikeyboard.ui.keyboard.SharedKeyboardPrefs
import io.github.thegbguy.nepalikeyboard.ui.setup.MicPermissionActivity

/**
 * Core InputMethodService for Nepali Keyboard.
 * Implements necessary lifecycle owners to support Jetpack Compose.
 */
class NepaliIMEService : InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val savedStateRegistryController: SavedStateRegistryController by lazy(
        LazyThreadSafetyMode.NONE
    ) {
        SavedStateRegistryController.create(this)
    }

    private var lifecycleRegistry: LifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()

    // Speech recognition manager for voice typing
    private var speechRecognitionManager: SpeechRecognitionManager? = null

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    private fun handleLifecycleEvent(event: Lifecycle.Event) =
        lifecycleRegistry.handleLifecycleEvent(event)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        // Load the Romanized-typing word list in the background
        NepaliWordList.loadAsync(this)
        EnglishWordList.loadAsync(this)
        EmojiData.loadAsync(this)

        keyboard.prefs = keyboardPrefs
        keyboard.clipboardSource = SystemClipboardSource(this).also { source ->
            // Android only tells the default keyboard (or the focused app) about copies
            source.observe { keyboard.onSystemCopy() }
        }
        keyboard.clipboardStorage = FileClipboardStorage.shared(this)
        // Nothing from ML Kit runs until the user opens handwriting and agrees
        keyboard.handwritingRecognizer = MlKitHandwriting.shared(this)
        keyboardPrefs.observe { keyboard.onPrefsChanged() }
        keyboard.onRequestMicPermission = { MicPermissionActivity.start(this) }
        MicPermissionActivity.onResult = { granted -> keyboard.onMicPermissionResult(granted) }
        keyboard.onRequestShowKeyboard = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) requestShowSelf(0)
        }
        keyboard.onOpenSettings = {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            )
        }
        keyboard.onSwitchKeyboard = {
            getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
        }

        // Initialize speech recognition manager
        speechRecognitionManager = SpeechRecognitionManager(this)
    }

    override fun onCreateInputView(): View {
        val view = ComposeKeyboardView(this, speechRecognitionManager)
        keyboardView = view

        // Configure window to not overlap with system navigation bar
        window?.window?.let { window ->
            // Draw the keyboard behind the navigation bar so its background fills that strip;
            // KeyboardView pads its keys by the navigation-bar inset.
            WindowCompat.setDecorFitsSystemWindows(window, false)
            @Suppress("DEPRECATION")
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // No grey scrim behind 3-button navigation
                window.isNavigationBarContrastEnforced = false
            }
            window.decorView.let { decorView ->
                decorView.setViewTreeLifecycleOwner(this)
                decorView.setViewTreeViewModelStoreOwner(this)
                decorView.setViewTreeSavedStateRegistryOwner(this)
            }
        }

        return view
    }

    private var keyboardView: ComposeKeyboardView? = null

    /**
     * The input view keeps the height of the tallest layout (the spare room on top is transparent)
     * so switching layouts never resizes the window. Tell the app where the keys actually start,
     * and let touches above them through.
     */
    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val view = keyboardView ?: return
        if (isFullscreenMode || !view.isShown || view.keyboardTop < 0) return
        val bottom = window?.window?.decorView?.height ?: return
        val contentTop = (view.keyboardTop - view.extraTop).coerceAtLeast(0)
        outInsets.contentTopInsets = contentTop
        outInsets.visibleTopInsets = contentTop
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(0, view.keyboardTop, view.width, bottom)
    }

    private val keyboardPrefs by lazy { SharedKeyboardPrefs(this) }

    private val keyboard: KeyboardController
        get() = ViewModelProvider(this)[KeyboardViewModel::class.java].controller

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        keyboardView?.refreshLanguage()
        keyboard.editor = { currentInputConnection?.let(::InputConnectionEditor) }
        keyboard.onHardwareKeyboardChanged(hasHardwareKeyboard())
        keyboard.onInputStarted(FieldInfo.from(info), restarting)
    }

    /**
     * Every focused field, shown or not. With a physical keyboard the user can type into a field
     * while the keyboard is hidden, so the controller must know the field (English in password
     * fields) even then.
     */
    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        if (!hasHardwareKeyboard() || isInputViewShown) return
        keyboard.editor = { currentInputConnection?.let(::InputConnectionEditor) }
        keyboard.onHardwareKeyboardChanged(true)
        keyboard.onHiddenInputStarted(FieldInfo.from(attribute), restarting)
    }

    /**
     * Never take over the screen with Android's landscape extract view (a full-screen copy of the
     * text box above the keys); keys shrink to fit instead, and a physical keyboard needs only the strip.
     */
    override fun onEvaluateFullscreenMode(): Boolean = false

    // Physical keyboard

    private val hardwareKeys = AndroidHardwareKeys { keyboard }

    /** A physical keyboard is plugged in (USB, Bluetooth) and not folded away. */
    private fun hasHardwareKeyboard(): Boolean {
        val config = resources.configuration
        return config.keyboard != Configuration.KEYBOARD_NOKEYS &&
            config.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES
    }

    /** Show the strip even with a physical keyboard: it carries the Romanized suggestions. */
    override fun onEvaluateInputViewShown(): Boolean = super.onEvaluateInputViewShown() || hasHardwareKeyboard()

    /** Android doesn't show a keyboard implicitly when a physical one is connected; the strip should. */
    override fun onShowInputRequested(flags: Int, configChange: Boolean): Boolean =
        super.onShowInputRequested(flags, configChange) || hasHardwareKeyboard()

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        keyboard.onHardwareKeyboardChanged(hasHardwareKeyboard())
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (currentInputConnection != null &&
            hardwareKeys.onKeyDown(keyCode, event.metaState, event.getUnicodeChar(event.metaState), event.repeatCount)
        ) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        hardwareKeys.onKeyUp(keyCode) || super.onKeyUp(keyCode, event)

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        keyboard.onSelectionChanged(newSelStart, newSelEnd, candidatesStart, candidatesEnd)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keyboard.onInputFinished()
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        keyboardPrefs.stopObserving()
        keyboard.clipboardSource?.observe(null)
        speechRecognitionManager?.destroy()
        speechRecognitionManager = null
        MicPermissionActivity.onResult = null
        super.onDestroy()
        // The process outlives the service when the user switches to another keyboard. Let go of
        // everything that points at this one, or its whole view tree stays in memory until they
        // switch back. After super, which still finishes the current field through the controller.
        keyboardView?.disposeComposition()
        keyboardView = null
        store.clear()
    }
}
