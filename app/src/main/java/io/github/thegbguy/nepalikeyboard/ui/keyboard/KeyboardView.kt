package io.github.thegbguy.nepalikeyboard.ui.keyboard

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.layout.layout
import io.github.thegbguy.nepalikeyboard.ui.keyboard.components.withNepaliSpeech
import androidx.compose.ui.semantics.text
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import kotlin.math.roundToInt
import io.github.thegbguy.nepalikeyboard.ui.keyboard.layouts.EnglishLayout
import io.github.thegbguy.nepalikeyboard.ui.keyboard.layouts.NepaliLayout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import android.content.Context
import android.media.AudioManager
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.core.view.WindowCompat
import android.content.ContextWrapper
import android.inputmethodservice.InputMethodService
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.thegbguy.nepalikeyboard.domain.voice.messageRes
import io.github.thegbguy.nepalikeyboard.R
import io.github.thegbguy.nepalikeyboard.domain.model.EnterAction
import io.github.thegbguy.nepalikeyboard.domain.model.FieldInfo
import io.github.thegbguy.nepalikeyboard.domain.model.KeyData
import io.github.thegbguy.nepalikeyboard.domain.model.KeyType
import io.github.thegbguy.nepalikeyboard.domain.model.LanguageMode
import io.github.thegbguy.nepalikeyboard.ui.keyboard.layouts.SymbolLayout
import io.github.thegbguy.nepalikeyboard.ui.keyboard.components.ClipboardPanel
import io.github.thegbguy.nepalikeyboard.ui.keyboard.components.HandwritingPanel
import io.github.thegbguy.nepalikeyboard.data.emoji.EmojiData
import io.github.thegbguy.nepalikeyboard.ui.keyboard.components.EmojiPanel
import io.github.thegbguy.nepalikeyboard.ui.keyboard.components.EmojiResults
import io.github.thegbguy.nepalikeyboard.ui.keyboard.components.EmojiSearchBar
import io.github.thegbguy.nepalikeyboard.ui.keyboard.components.KeyboardStrip

private val KeyGap = 5.dp
private val RowGap = 7.dp
private val StripHeight = 40.dp

/**
 * Letter-key height in dp for the phone's orientation. On a short screen (landscape) keys shrink so
 * strip and rows take at most 60% of the height, or 80% once the user has set a landscape height.
 */
internal fun fittingKeyHeight(feel: KeyFeel, screenWidthDp: Int, screenHeightDp: Int): Int {
    val landscape = screenWidthDp > screenHeightDp
    val share = if (landscape && feel.landscapeHeight > 0) 0.8f else 0.6f
    return KeyHeight.fit(feel.height(landscape), screenHeightDp, share)
}

private fun isNumberRow(row: List<KeyData>) =
    row.all { it.keyType == KeyType.CHARACTER && it.primary.singleOrNull()?.isDigit() == true }

private fun rowHeight(row: List<KeyData>, keyHeight: Dp, numberRowKeyHeight: Dp) =
    if (isNumberRow(row)) numberRowKeyHeight else keyHeight
private val KeyShape = RoundedCornerShape(7.dp)
private val PreviewShape = RoundedCornerShape(10.dp)
private const val PressScale = 0.95f
private const val PressTint = 0.12f
private val PreviewWidth = 46.dp
private val PreviewHeight = 56.dp

/**
 * The keyboard: strip, then key rows. Colours follow the system light/dark setting.
 *
 * @param preview Drawn in the app's settings: follows a height being dragged at once, with no
 *   animation and no room kept above it for a taller layout.
 */
@Composable
fun KeyboardView(
    keyboard: KeyboardController = viewModel<KeyboardViewModel>().controller,
    onInsetsChange: (visibleTop: Int, extraTop: Int) -> Unit = { _, _ -> },
    preview: Boolean = false
) {
    val state by keyboard.state.collectAsState()
    val rollover = remember { KeyRollover() }
    val colors = keyboardColors(state.feel)
    LightNavigationButtons(!colors.dark)
    val enterLabel = enterKeyLabel(state.field)
    val spaceLabel = stringResource(
        when (state.currentLanguage) {
            LanguageMode.NEPALI -> R.string.space_traditional
            LanguageMode.TRANSLITERATION -> R.string.space_romanized
            LanguageMode.ENGLISH -> R.string.mode_english
        }
    )

    // Height changes (key height setting, a layout with another row, a panel) animate instead of
    // jumping: keys grow or shrink smoothly, and the keyboard's outline follows with a spring.
    val resize: AnimationSpec<Dp> = if (preview) snap() else tween(220, easing = FastOutSlowInEasing)
    val configuration = LocalConfiguration.current
    // Emoji search words load in the background with the emoji list
    val emojiWords by EmojiData.keywords.collectAsState()
    LaunchedEffect(emojiWords) { keyboard.emojiKeywords = emojiWords }
    val targetKeyHeight = fittingKeyHeight(state.feel, configuration.screenWidthDp, configuration.screenHeightDp).dp
    val keyHeight by animateDpAsState(targetKeyHeight, resize, label = "keyHeight")
    val numberRowKeyHeight = keyHeight - 6.dp

    // A buzz too: someone speaking may not be looking at the strip
    val view = LocalView.current
    LaunchedEffect(state.voiceError) {
        if (state.voiceError != null && state.feel.vibrate) {
            view.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            )
        }
    }

    // A layout with another row (traditional Nepali has six, English five) changes the height. The
    // window never resizes for it (that flickers): a transparent spacer reserves room for the
    // tallest layout and the keys area eases inside it. The service reports the keyboard's top to
    // the app as content insets: right away when it grows, once the animation ends when it shrinks,
    // so the app resizes once and never shows a gap.
    // With a physical keyboard only the strip shows, until the user opens the keys from it
    val stripOnly = state.hardwareKeyboard && !state.keysWithHardwareKeyboard
    val rowsTarget = if (stripOnly) 0.dp else state.currentLayout.rows.fold(0.dp) { sum, row -> sum + rowHeight(row, targetKeyHeight, targetKeyHeight - 6.dp) + RowGap }
    var settledRows by remember { mutableStateOf(rowsTarget) }
    val rowsHeight by animateDpAsState(
        rowsTarget,
        resize,
        label = "rowsHeight",
        finishedListener = { settledRows = it }
    )
    // With only the strip showing there's nothing to reserve room for (it would push the strip
    // off a landscape screen); connecting or removing a keyboard may resize the window once.
    val reservedRows = if (stripOnly || preview) 0.dp else remember(targetKeyHeight) {
        listOf(EnglishLayout.getLayout(), NepaliLayout.getLayout()).maxOf { layout ->
            layout.rows.fold(0.dp) { sum, row -> sum + rowHeight(row, targetKeyHeight, targetKeyHeight - 6.dp) + RowGap }
        }
    }.coerceAtLeast(if (preview) 0.dp else rowsTarget)
    val reportedRows = maxOf(rowsTarget, settledRows)
    val density = LocalDensity.current
    val extraTop = with(density) { (reportedRows - rowsHeight).coerceAtLeast(0.dp).roundToPx() }
    var visibleTop by remember { mutableIntStateOf(-1) }
    LaunchedEffect(visibleTop, extraTop) { if (visibleTop >= 0) onInsetsChange(visibleTop, extraTop) }

    Column(Modifier.fillMaxWidth()) {
    Spacer(Modifier.height((reservedRows - rowsHeight).coerceAtLeast(0.dp)))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .onGloballyPositioned { visibleTop = it.positionInWindow().y.roundToInt() }
    ) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(keyboardBottomInsets)
            .padding(start = 3.dp, end = 3.dp, bottom = 4.dp)
    ) {
        val search = state.emojiSearch
        if (state.showEmoji && search == null) {
            // Same height as the strip and keys it replaces
            val rowsHeight = state.currentLayout.rows.fold(0.dp) { sum, row -> sum + rowHeight(row, keyHeight, numberRowKeyHeight) + RowGap }
            EmojiPanel(
                colors = colors,
                height = StripHeight + rowsHeight - RowGap,
                bottomRowHeight = keyHeight,
                feel = state.feel,
                recents = state.emojiRecents,
                onEmoji = { keyboard.onEmojiClick(it) },
                onBackspace = { keyboard.onEmojiBackspace() },
                onBackspaceRepeatStart = { keyboard.onBackspaceLongPressStart() },
                onBackspaceRepeatEnd = { keyboard.onBackspaceLongPressEnd() },
                onSearch = { keyboard.openEmojiSearch() },
                onClose = { keyboard.closeEmoji() }
            )
            Spacer(Modifier.height(RowGap))
        } else if (state.handwriting != null) {
            val rowsHeight = state.currentLayout.rows.fold(0.dp) { sum, row -> sum + rowHeight(row, keyHeight, numberRowKeyHeight) + RowGap }
            HandwritingPanel(
                colors = colors,
                height = StripHeight + rowsHeight - RowGap,
                bottomRowHeight = keyHeight,
                feel = state.feel,
                enter = enterLabel,
                phase = state.handwriting!!,
                strokes = state.inkStrokes,
                candidates = state.inkCandidates,
                onAccept = { keyboard.onHandwritingAccept() },
                onRetry = { keyboard.onHandwritingRetry() },
                onStroke = { stroke, w, h -> keyboard.onInkStroke(stroke, w, h) },
                onCandidate = { keyboard.onInkCandidate(it) },
                onText = { keyboard.onInkText(it) },
                onSpace = { keyboard.onInkSpace() },
                onEnter = { keyboard.onInkEnter() },
                onBackspace = { keyboard.onInkBackspace() },
                onBackspaceRepeatStart = { keyboard.onBackspaceLongPressStart() },
                onBackspaceRepeatEnd = { keyboard.onBackspaceLongPressEnd() },
                onClose = { keyboard.closeHandwriting() }
            )
            Spacer(Modifier.height(RowGap))
        } else if (state.showClipboard) {
            val rowsHeight = state.currentLayout.rows.fold(0.dp) { sum, row -> sum + rowHeight(row, keyHeight, numberRowKeyHeight) + RowGap }
            ClipboardPanel(
                colors = colors,
                height = StripHeight + rowsHeight - RowGap,
                bottomRowHeight = keyHeight,
                feel = state.feel,
                copied = state.copied,
                items = state.clipItems,
                off = state.clipboardOff,
                onTurnOn = { keyboard.onClipboardTurnOn() },
                onPaste = { keyboard.onClipPaste(it) },
                onPin = { text, pinned -> keyboard.onClipPin(text, pinned) },
                onDelete = { keyboard.onClipDelete(it) },
                onClearAll = { keyboard.onClipClearAll() },
                onBackspace = { keyboard.onEmojiBackspace() },
                onBackspaceRepeatStart = { keyboard.onBackspaceLongPressStart() },
                onBackspaceRepeatEnd = { keyboard.onBackspaceLongPressEnd() },
                onClose = { keyboard.closeClipboard() }
            )
            Spacer(Modifier.height(RowGap))
        } else {
        val buffer = state.transliterationBuffer
        // Searching emoji: the box takes the strip's place, the results the number row's
        if (search != null) EmojiSearchBar(colors, search, StripHeight) { keyboard.closeEmojiSearch() }
        else KeyboardStrip(
            colors = colors,
            suggestions = if (state.showSuggestionBar) state.suggestions else emptyList(),
            primarySuggestion = buffer.primaryCandidate,
            latinText = if (state.showSuggestionBar) buffer.romanizedText else "",
            englishWords = state.englishSuggestions,
            isListening = state.isVoiceListening,
            partialResult = state.partialVoiceResult,
            errorMessage = state.voiceError?.messageRes,
            showMic = state.field.allowsVoice,
            showEmoji = !state.field.isPrivate && !state.field.prefersNumbers,
            showClipboard = !state.field.isPrivate,
            pasteSuggestion = state.pasteSuggestion?.let { if (it.sensitive) "" else it.text },
            smartActions = state.smartActions,
            onSmartActionClick = { keyboard.onSmartActionClick(it) },
            onEmojiClick = { keyboard.openEmoji() },
            onClipboardClick = { keyboard.openClipboard() },
            showHandwriting = !state.field.isPrivate,
            onHandwritingClick = { keyboard.openHandwriting() },
            onPasteClick = { keyboard.onPasteSuggestion() },
            onSettingsClick = { keyboard.openSettings() },
            onSuggestionClick = { keyboard.onSuggestionClick(it) },
            onKeepLatin = { keyboard.onKeepLatin() },
            onMicClick = { keyboard.toggleVoiceInput() },
            modeLabel = if (stripOnly) spaceLabel else null,
            onModeClick = { keyboard.switchLanguage() },
            keysShown = if (state.hardwareKeyboard) !stripOnly else null,
            onToggleKeys = { keyboard.toggleKeysWithHardwareKeyboard() },
            highlightedSuggestion = state.highlightedWord,
            smartHighlighted = state.smartHighlighted
        )

        // The keys area eases to the new layout's height and clips while it does
        Box(Modifier.fillMaxWidth().height(rowsHeight).clipToBounds()) {
        Column(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                // Keys are cells that draw half a gap in from each side, so the rows reach half a gap
                // past the side padding to keep the outer keys where they were
                .layout { measurable, constraints ->
                    val extra = KeyGap.roundToPx()
                    val placeable = measurable.measure(
                        constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra)
                    )
                    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
                }
        ) {
        val resultsRow = if (search != null) state.currentLayout.rows.firstOrNull { isNumberRow(it) } else null
        // No early return out of this loop: returning from a composable's inline lambda left the
        // composition's groups out of step with the layout tree, and closing emoji search (the
        // results row turning back into the number row) crashed in LayoutNode.insertAt.
        if (!stripOnly || rowsHeight > 0.dp) state.currentLayout.rows.forEach { row ->
            if (row === resultsRow && search != null) {
                Box(Modifier.fillMaxWidth().padding(bottom = RowGap)) {
                    EmojiResults(colors, state.feel, search, numberRowKeyHeight) { keyboard.onEmojiClick(it) }
                }
            } else {
                val allCharacters = row.all { it.keyType == KeyType.CHARACTER }
                val isNumberRow = isNumberRow(row)
                // Indent short letter rows (the 9-key home row) by half a key on each side
                val indent = if (allCharacters) ((10f - row.sumOf { it.flex.toDouble() }.toFloat()) / 2f).coerceAtLeast(0f) else 0f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = RowGap),
                ) {
                    if (indent > 0f) Box(Modifier.weight(indent))
                    row.forEach { key ->
                        val alternate = keyAlternate(key, state.isShifted)
                        val isBackspace = key.primary == "⌫"
                        val isLanguageKey = key.primary == "🌐"
                        val isShiftKey = key.primary == "⇧"
                        val visual = keyVisual(key, state, enterLabel, spaceLabel, colors)
                        val alternateLabel = alternate?.let { stringResource(R.string.key_type_alternate, spokenCharacter(it)) }
                        val languageOptions = stringResource(R.string.key_language_options)
                        val capsLock = stringResource(R.string.key_caps_lock)
                        Key(
                            key = key,
                            visual = visual,
                            a11y = KeyA11y(
                                label = visual.description ?: spokenCharacter(visual.text ?: key.primary),
                                state = if (isLanguageKey) languageName(state.currentLanguage) else null,
                                selected = isShiftKey && state.isShifted,
                                actions = when {
                                    isLanguageKey -> listOf(CustomAccessibilityAction(languageOptions) { keyboard.onLanguageLongPress(); true })
                                    isShiftKey && state.currentLanguage == LanguageMode.ENGLISH && !state.isCapsLock ->
                                        listOf(CustomAccessibilityAction(capsLock) { keyboard.onShiftLongPress(); true })
                                    alternate != null && alternateLabel != null -> listOf(CustomAccessibilityAction(alternateLabel) { keyboard.onKeyLongPress(alternate); true })
                                    else -> emptyList()
                                }
                            ),
                            colors = colors,
                            height = if (isNumberRow) numberRowKeyHeight else keyHeight,
                            feel = state.feel,
                            rollover = rollover,
                            onTap = { keyboard.onKeyClick(key) },
                            onLongPress = when {
                                isLanguageKey -> ({ keyboard.onLanguageLongPress() })
                                isShiftKey -> ({ keyboard.onShiftLongPress() })
                                alternate != null -> ({ keyboard.onKeyLongPress(alternate) })
                                else -> null
                            },
                            onRepeatStart = if (isBackspace) ({ keyboard.onBackspaceLongPressStart() }) else null,
                            onRepeatEnd = if (isBackspace) ({ keyboard.onBackspaceLongPressEnd() }) else null,
                            modifier = Modifier.weight(key.flex)
                        )
                    }
                    if (indent > 0f) Box(Modifier.weight(indent))
                }
            }
        }
        }
        }
        }
    }
        if (state.showLanguageMenu) {
            LanguageMenu(
                colors = colors,
                bottomOffset = keyHeight + RowGap + 8.dp,
                style = state.nepaliStyle,
                romanizedAllowed = state.field.allowsTransliteration,
                onStyle = { keyboard.setNepaliStyle(it) },
                onSwitchKeyboard = { keyboard.switchKeyboard() },
                onDismiss = { keyboard.dismissLanguageMenu() }
            )
        }
    }
    }
}

/**
 * Long-press menu on the language key, drawn inside the keyboard above the bottom row: choose
 * how to type Nepali, or open Android's keyboard picker. Tapping anywhere else closes it.
 */
@Composable
private fun BoxScope.LanguageMenu(
    colors: KeyboardColors,
    bottomOffset: Dp,
    style: LanguageMode,
    romanizedAllowed: Boolean,
    onStyle: (LanguageMode) -> Unit,
    onSwitchKeyboard: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        Modifier
            .matchParentSize()
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .clearAndSetSemantics {}
    )
    val title = stringResource(R.string.key_language)
    Column(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .windowInsetsPadding(keyboardBottomInsets)
            .padding(start = 8.dp, bottom = bottomOffset)
            // TalkBack announces the menu when it opens and offers Dismiss to close it
            .semantics {
                paneTitle = title
                dismiss { onDismiss(); true }
            }
            .width(232.dp)
            .shadow(8.dp, PreviewShape)
            .clip(PreviewShape)
            .background(colors.preview)
            .padding(vertical = 6.dp)
    ) {
        MenuRow(colors, stringResource(R.string.mode_romanized), checked = style == LanguageMode.TRANSLITERATION, enabled = romanizedAllowed) {
            onStyle(LanguageMode.TRANSLITERATION)
        }
        MenuRow(colors, stringResource(R.string.menu_traditional), checked = style == LanguageMode.NEPALI) {
            onStyle(LanguageMode.NEPALI)
        }
        Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(1.dp).background(colors.divider))
        MenuRow(colors, stringResource(R.string.menu_switch_keyboard), icon = R.drawable.ic_ui_keyboard, onClick = onSwitchKeyboard)
    }
}

@Composable
private fun MenuRow(
    colors: KeyboardColors,
    label: String,
    checked: Boolean = false,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics { if (checked) selected = true }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(22.dp), contentAlignment = Alignment.Center) {
            val iconRes = icon ?: if (checked) R.drawable.ic_ui_check else null
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (checked) colors.accent else colors.keyText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = if (enabled) colors.keyText else colors.hint,
            fontSize = 15.sp,
            fontWeight = if (checked) FontWeight.Medium else FontWeight.Normal
        )
    }
}

/** How a key is drawn: a label or an icon, an optional corner hint, and its colours. */
data class KeyVisual(
    val text: String? = null,
    @param:DrawableRes val icon: Int? = null,
    val hint: String? = null,
    val background: Color,
    val content: Color,
    val fontSize: TextUnit = 21.sp,
    val description: String? = null,
    val showsPreview: Boolean = false
)

/**
 * The character a long-press types, shown as the key's corner hint: the Nepali shift character,
 * or the first long-press symbol. Uppercase Latin letters don't count (shift already gives them).
 */
private fun keyAlternate(key: KeyData, isShifted: Boolean): String? {
    if (key.keyType != KeyType.CHARACTER || isShifted) return null
    val shift = key.shift
    if (shift != null && shift != key.primary && shift != key.primary.uppercase()) return shift
    return key.longPress?.firstOrNull { it != key.primary }
}

@Composable
private fun keyVisual(
    key: KeyData,
    state: KeyboardState,
    enter: EnterKeyLabel,
    spaceLabel: String,
    colors: KeyboardColors
): KeyVisual {
    val nepaliKeys = state.currentLanguage == LanguageMode.NEPALI
    return when (key.primary) {
        "↵" -> KeyVisual(
            text = enter.text, icon = enter.icon, background = colors.accent, content = colors.onAccent,
            fontSize = 13.sp, description = enter.description
        )
        "⌫" -> KeyVisual(
            icon = R.drawable.ic_ui_backspace, background = colors.functionKey, content = colors.keyText,
            description = stringResource(R.string.key_delete)
        )
        "⇧" -> KeyVisual(
            icon = if (state.isCapsLock) R.drawable.ic_ui_shift_lock else R.drawable.ic_ui_shift,
            background = colors.functionKey,
            content = if (state.isShifted) colors.accent else colors.keyText,
            description = stringResource(if (state.isCapsLock) R.string.key_caps_lock else R.string.key_shift)
        )
        // The flag of the language being typed, like Hamro Keyboard.
        "🌐" -> KeyVisual(
            text = if (state.currentLanguage == LanguageMode.ENGLISH) "🇬🇧" else "🇳🇵",
            background = colors.functionKey, content = colors.keyText, fontSize = 20.sp,
            description = stringResource(R.string.key_language)
        )
        " " -> KeyVisual(
            text = spaceLabel, background = colors.key, content = colors.hint, fontSize = 12.sp,
            description = stringResource(R.string.key_space)
        )
        "?123", SymbolLayout.PAGE_ONE, SymbolLayout.PAGE_TWO -> KeyVisual(
            text = if (key.primary == "?123" && nepaliKeys) "?१२३" else key.primary,
            background = colors.functionKey, content = colors.keyText, fontSize = 14.sp,
            description = stringResource(if (key.primary == "?123") R.string.key_numbers else R.string.key_more_symbols)
        )
        "ABC" -> KeyVisual(
            text = if (nepaliKeys) "कखग" else "ABC",
            background = colors.functionKey, content = colors.keyText, fontSize = 14.sp,
            description = stringResource(R.string.key_letters)
        )
        else -> KeyVisual(
            text = key.getOutput(state.isShifted),
            hint = keyAlternate(key, state.isShifted),
            background = if (key.keyType == KeyType.CHARACTER) colors.key else colors.functionKey,
            content = colors.keyText,
            fontSize = if (key.primary.length > 2) 14.sp else 21.sp,
            showsPreview = key.keyType == KeyType.CHARACTER
        )
    }
}

/** Letters, digits, space and Enter; see [KeyRollover]. */
private val KeyData.rolls: Boolean
    get() = keyType == KeyType.CHARACTER || primary == " " || primary == "↵"

/** What TalkBack reads and offers for a key. */
private data class KeyA11y(
    val label: String,
    val state: String? = null,
    val selected: Boolean = false,
    val actions: List<CustomAccessibilityAction> = emptyList()
)

private val vowelForSign = mapOf(
    "ा" to "आ", "ि" to "इ", "ी" to "ई", "ु" to "उ", "ू" to "ऊ", "ृ" to "ऋ",
    "े" to "ए", "ै" to "ऐ", "ो" to "ओ", "ौ" to "औ"
)

/**
 * What TalkBack says for a character key. Devanagari vowel signs and marks alone are silent or
 * garbled in speech, so they get names; capital Latin letters say so.
 */
@Composable
private fun spokenCharacter(text: String): String = when (text) {
    "्" -> stringResource(R.string.key_halanta)
    "ं" -> stringResource(R.string.key_anusvara)
    "ँ" -> stringResource(R.string.key_chandrabindu)
    "ः" -> stringResource(R.string.key_visarga)
    else -> vowelForSign[text]?.let { stringResource(R.string.key_vowel_sign, it) }
        ?: if (text.length == 1 && text != text.lowercase()) stringResource(R.string.key_capital, text) else text
}

/** The current input mode, the language key's TalkBack state. */
@Composable
private fun languageName(mode: LanguageMode): String = stringResource(
    when (mode) {
        LanguageMode.NEPALI -> R.string.key_mode_traditional
        LanguageMode.TRANSLITERATION -> R.string.key_mode_romanized
        else -> R.string.key_mode_english
    }
)

/**
 * One key. Taps fire on release, or once the next key is touched ([KeyRollover]); a long-press types the corner hint; backspace deletes on
 * touch-down and repeats while held. Each press gives a light haptic tick, and character keys
 * show a preview bubble above the finger.
 *
 * TalkBack activates it through its click action and reaches the long-press through custom actions.
 */
@Composable
private fun Key(
    key: KeyData,
    visual: KeyVisual,
    a11y: KeyA11y,
    colors: KeyboardColors,
    height: Dp,
    feel: KeyFeel,
    rollover: KeyRollover,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)?,
    onRepeatStart: (() -> Unit)?,
    onRepeatEnd: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val tap by rememberUpdatedState(onTap)
    val longPress by rememberUpdatedState(onLongPress)
    val repeatStart by rememberUpdatedState(onRepeatStart)
    val repeatEnd by rememberUpdatedState(onRepeatEnd)
    // The gesture block below only restarts when its keys change, so read the settings and the
    // key through updated state; otherwise keys that never restart (space, ⌫, ↵, digits) keep
    // the sound/vibrate values from when they were first drawn.
    val currentFeel by rememberUpdatedState(feel)
    val currentKey by rememberUpdatedState(key)
    val repeating = onRepeatStart != null
    // Press feedback: a quick tint (in fast, out slower) and a slight shrink that springs back.
    // The tint mixes in the text colour, so it darkens keys in light mode and lightens them in dark.
    // Flat keys (key borders off) have no fill at rest, only the press tint; Enter keeps its accent.
    val flat = colors.flatKeys && visual.background != colors.accent
    val face = if (flat) colors.background else visual.background
    val background by animateColorAsState(
        targetValue = when {
            pressed -> lerp(face, colors.keyText, PressTint)
            flat -> colors.background.copy(alpha = 0f)
            else -> visual.background
        },
        animationSpec = tween(if (pressed) 60 else 150),
        label = "keyBackground"
    )
    val scale by animateFloatAsState(
        targetValue = if (pressed) PressScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "keyScale"
    )

    // No minimum touch target: Compose would otherwise widen these narrow keys to 48 dp for
    // touches and TalkBack, and the widened bounds overlap, so TalkBack's focus box sat off the key.
    // The keys tile the row instead (each draws half a gap in), so touches in the gaps still land.
    val viewConfiguration = LocalViewConfiguration.current
    val cellConfiguration = remember(viewConfiguration) {
        object : ViewConfiguration by viewConfiguration {
            override val minimumTouchTargetSize = DpSize.Zero
        }
    }
    CompositionLocalProvider(LocalViewConfiguration provides cellConfiguration) {
    Box(
        modifier = modifier
            .height(height)
            // TalkBack's double-tap never reaches the gesture below: give it a click action, and
            // what a long-press does as custom actions. The corner hint is part of this one node.
            .clearAndSetSemantics {
                // Text with a locale span, so Devanagari is spoken in a voice that can read it
                text = withNepaliSpeech(a11y.label)
                a11y.state?.let { stateDescription = it }
                if (a11y.selected) selected = true
                onClick { tap(); true }
                if (a11y.actions.isNotEmpty()) customActions = a11y.actions
            }
            // Not keyed on whether there's a long-press: typing the held key can turn shift off,
            // which gives this key its corner hint back and would drop the touch already on it
            .pointerInput(key.primary, repeating) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                    pressed = true
                    if (currentFeel.vibrate) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    if (currentFeel.sound) playKeySound(view.context, currentKey)
                    val press = rollover.press(rolls = currentKey.rolls) { if (!repeating) tap() }
                    try {
                        if (repeating) tap()
                        val up = try {
                            withTimeout(currentFeel.longPressMs.takeIf { it > 0 }?.toLong() ?: viewConfiguration.longPressTimeoutMillis) { waitForUpOrCancellation() }
                        } catch (_: PointerEventTimeoutCancellationException) {
                            if (repeating) {
                                repeatStart?.invoke()
                            } else {
                                longPress?.let { if (press.finish()) it() }
                            }
                            // The finger may slide while it holds; only lifting it ends the press
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                            press.release()
                            null
                        }
                        if (up != null) {
                            up.consume()
                            press.release()
                        }
                    } finally {
                        // Nothing more to type if the touch was cancelled
                        press.finish()
                        pressed = false
                        if (repeating) repeatEnd?.invoke()
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = KeyGap / 2)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .shadow(if (colors.keyShadow == Color.Transparent) 0.dp else 0.5.dp, KeyShape)
                .clip(KeyShape)
                .background(background),
            contentAlignment = Alignment.Center
        ) {
            val base = visual.fontSize.value
            val size = if (key.keyType == KeyType.CHARACTER) feel.fontSize(base, height.value) else base
            Box(Modifier.offset(y = feel.letterDrop(visual.text.orEmpty(), base, size).dp)) { KeyContent(visual, size.sp) }
            visual.hint?.let {
                Text(
                    text = it,
                    color = colors.hint,
                    fontSize = 10.sp,
                    lineHeight = 10.sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 4.dp)
                )
            }
        }
        if (pressed && visual.showsPreview) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = -PreviewHeight - 4.dp)
                    .requiredSize(PreviewWidth, PreviewHeight)
                    .shadow(6.dp, PreviewShape)
                    .clip(PreviewShape)
                    .background(colors.preview),
                contentAlignment = Alignment.Center
            ) {
                Text(text = visual.text.orEmpty(), color = colors.keyText, fontSize = 28.sp, maxLines = 1)
            }
        }
    }
    }
}

/** Android's own key-click sounds, at the touch-sound volume. */
private fun playKeySound(context: Context, key: KeyData) {
    val effect = when (key.primary) {
        "⌫" -> AudioManager.FX_KEYPRESS_DELETE
        " " -> AudioManager.FX_KEYPRESS_SPACEBAR
        "↵" -> AudioManager.FX_KEYPRESS_RETURN
        else -> AudioManager.FX_KEYPRESS_STANDARD
    }
    context.getSystemService(AudioManager::class.java)?.playSoundEffect(effect, -1f)
}

@Composable
private fun KeyContent(visual: KeyVisual, fontSize: TextUnit) {
    if (visual.icon != null) {
        Icon(
            painter = painterResource(visual.icon),
            contentDescription = null,
            tint = visual.content,
            modifier = Modifier.size(22.dp)
        )
    } else {
        Text(
            text = visual.text.orEmpty(),
            color = visual.content,
            fontSize = fontSize,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

/** What the Enter key shows for the focused field (icon, or the app's own label), plus its spoken label. */
data class EnterKeyLabel(val text: String?, @param:DrawableRes val icon: Int?, val description: String)

@Composable
fun enterKeyLabel(field: FieldInfo): EnterKeyLabel = when (field.enterAction) {
    EnterAction.NEWLINE -> EnterKeyLabel(null, R.drawable.ic_ui_keyboard_return, stringResource(R.string.key_enter_newline))
    EnterAction.DONE -> EnterKeyLabel(null, R.drawable.ic_ui_check, stringResource(R.string.key_enter_done))
    EnterAction.GO -> EnterKeyLabel(null, R.drawable.ic_ui_arrow_forward, stringResource(R.string.key_enter_go))
    EnterAction.SEARCH -> EnterKeyLabel(null, R.drawable.ic_ui_search, stringResource(R.string.key_enter_search))
    EnterAction.SEND -> EnterKeyLabel(null, R.drawable.ic_ui_send, stringResource(R.string.key_enter_send))
    EnterAction.NEXT -> EnterKeyLabel(null, R.drawable.ic_ui_keyboard_tab, stringResource(R.string.key_enter_next))
    EnterAction.PREVIOUS -> EnterKeyLabel(null, R.drawable.ic_ui_keyboard_tab_rtl, stringResource(R.string.key_enter_previous))
    EnterAction.CUSTOM -> {
        val label = field.actionLabel.orEmpty()
        EnterKeyLabel(label, null, label)
    }
}

/**
 * Space to keep clear at the bottom: the navigation bar, and with gesture navigation the system's
 * keyboard bar (hide and switch-keyboard buttons). Android draws that bar inside the keyboard's own
 * window and reports it as a caption-bar inset; the navigation-bar inset alone only covers the
 * gesture handle, so the bottom row would sit under those buttons.
 */
private val keyboardBottomInsets: WindowInsets
    @Composable get() = WindowInsets.navigationBars.union(WindowInsets.captionBar)

/**
 * The keyboard draws behind the navigation bar, so the bar's buttons must suit the theme's
 * background, not the phone's light/dark setting (a dark theme on a light phone).
 */
@Composable
private fun LightNavigationButtons(light: Boolean) {
    val view = LocalView.current
    SideEffect {
        var context = view.context
        while (context !is InputMethodService && context is ContextWrapper) context = context.baseContext
        val window = (context as? InputMethodService)?.window?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = light
    }
}
