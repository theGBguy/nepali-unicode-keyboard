package io.github.thegbguy.nepalikeyboard.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.thegbguy.nepalikeyboard.R
import io.github.thegbguy.nepalikeyboard.domain.model.FieldInfo
import io.github.thegbguy.nepalikeyboard.domain.model.LanguageMode
import io.github.thegbguy.nepalikeyboard.ui.keyboard.InMemoryKeyboardPrefs
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyFeel
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyHeight
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyboardController
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyboardView
import io.github.thegbguy.nepalikeyboard.ui.keyboard.fittingKeyHeight
import kotlin.math.roundToInt

/**
 * The real keyboard at the bottom of the screen with a handle on its top edge: drag to resize it.
 * Portrait and landscape are set separately, by turning the phone.
 *
 * @param onHeight Saves a key height for the orientation; 0 clears landscape's own height.
 */
@Composable
fun AdjustHeightScreen(
    feel: KeyFeel,
    nepaliStyle: LanguageMode,
    onHeight: (landscape: Boolean, height: Int) -> Unit,
    onDone: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val width = configuration.screenWidthDp
    val screen = configuration.screenHeightDp
    val landscape = width > screen
    val largest = KeyHeight.fit(KeyHeight.MAX, screen, if (landscape) 0.8f else 0.6f)

    val prefs = remember {
        InMemoryKeyboardPrefs(nepaliStyle = nepaliStyle, typeNepali = true, theme = feel.theme, keyBorders = feel.keyBorders, letterSize = feel.letterSize)
    }
    val keyboard = remember { KeyboardController().also { it.prefs = prefs } }
    DisposableEffect(Unit) { onDispose { keyboard.close() } }

    fun show(height: Int) {
        if (landscape) prefs.keyHeightLandscape = height else prefs.keyHeight = height
        keyboard.onPrefsChanged()
    }
    // Starts at the height on screen now, which a short screen may have reduced
    var height by remember(landscape) {
        val now = fittingKeyHeight(feel, width, screen)
        keyboard.onInputStarted(FieldInfo())
        show(now)
        mutableFloatStateOf(now.toFloat())
    }
    fun resize(to: Float) {
        height = to.coerceIn(KeyHeight.MIN.toFloat(), largest.toFloat())
        show(height.roundToInt())
    }
    val isDefault = if (landscape) feel.landscapeHeight == 0 else feel.height == KeyHeight.NORMAL

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                enabled = !isDefault,
                onClick = {
                    onHeight(landscape, if (landscape) 0 else KeyHeight.NORMAL)
                    resize(fittingKeyHeight(if (landscape) feel.copy(landscapeHeight = 0) else feel.copy(height = KeyHeight.NORMAL), width, screen).toFloat())
                }
            ) { Text(stringResource(R.string.adjust_height_reset)) }
            Text(stringResource(R.string.settings_adjust_height), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onDone) { Text(stringResource(R.string.setup_done)) }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Landscape has no room for it once the keyboard is tall
            if (!landscape) {
                Text(stringResource(R.string.adjust_height_hint), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(R.string.adjust_height_rotate),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        val density = LocalDensity.current
        val label = stringResource(R.string.settings_key_height)
        Box(
            Modifier
                .fillMaxWidth()
                .height(32.dp)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        // Every row takes an equal part of the distance, so the edge stays under the finger
                        val rows = keyboard.currentState.currentLayout.rows.size
                        resize(height - with(density) { delta.toDp().value } / rows)
                    },
                    onDragStopped = { onHeight(landscape, height.roundToInt()) }
                )
                .semantics {
                    contentDescription = label
                    progressBarRangeInfo = ProgressBarRangeInfo(height, KeyHeight.MIN.toFloat()..largest.toFloat())
                    setProgress { resize(it); onHeight(landscape, height.roundToInt()); true }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(MaterialTheme.colorScheme.primary))
            Box(Modifier.size(width = 40.dp, height = 5.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
        }
        // Only to look at: touches stop here
        Box(
            Modifier
                .clearAndSetSemantics {}
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                }
        ) { KeyboardView(keyboard = keyboard, preview = true) }
    }
}
