package io.github.thegbguy.nepalikeyboard.ui.settings

import androidx.compose.material3.LinearProgressIndicator
import android.view.ViewConfiguration
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.thegbguy.nepalikeyboard.R
import io.github.thegbguy.nepalikeyboard.domain.model.LanguageMode
import io.github.thegbguy.nepalikeyboard.locale.AppLanguage
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyFeel
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyHeight
import io.github.thegbguy.nepalikeyboard.ui.keyboard.LetterSize
import io.github.thegbguy.nepalikeyboard.update.UpdateState
import io.github.thegbguy.nepalikeyboard.ui.keyboard.KeyboardTheme
import io.github.thegbguy.nepalikeyboard.ui.setup.ChoiceOption
import io.github.thegbguy.nepalikeyboard.ui.setup.KeyboardStatus
import io.github.thegbguy.nepalikeyboard.ui.setup.SegmentedChoice
import io.github.thegbguy.nepalikeyboard.ui.setup.StyleChoice
import kotlin.math.roundToInt

private val ScreenPadding = 20.dp
private val CardShape = RoundedCornerShape(20.dp)

/** Everything a settings row can open; MainActivity turns these into intents and screens. */
enum class SettingsLink {
    FIX_KEYBOARD, GUIDE, ADJUST_HEIGHT, PRIVACY, FEEDBACK, RATE, PRIVACY_POLICY, TERMS, LICENCES, SOURCE,
    // More from this developer: their Play listings
    PROPER_PDF, GPS_SIMULATOR, MERO_CONTACTS
}

/**
 * The app's home once setup is done: keyboard status, typing settings with a field to try them,
 * app language, and help and legal links. Follows the ProperPdf pattern: section label, one
 * outlined card per section, monochrome icons, value subtitles.
 */
@Composable
fun SettingsScreen(
    status: KeyboardStatus,
    nepaliStyle: LanguageMode,
    feel: KeyFeel,
    appLanguage: String,
    versionName: String,
    update: UpdateState,
    onInstallUpdate: () -> Unit,
    tryText: String,
    onTryTextChange: (String) -> Unit,
    onStyleChange: (LanguageMode) -> Unit,
    onHeightChange: (Int) -> Unit,
    onLetterSizeChange: (LetterSize) -> Unit,
    onThemeChange: (KeyboardTheme) -> Unit,
    onKeyBordersChange: (Boolean) -> Unit,
    onVibrateChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onLongPressChange: (Int) -> Unit,
    smartSuggestions: Boolean,
    onSmartSuggestionsChange: (Boolean) -> Unit,
    autoCapitalise: Boolean,
    onAutoCapitaliseChange: (Boolean) -> Unit,
    wordSuggestions: Boolean,
    onWordSuggestionsChange: (Boolean) -> Unit,
    handwriting: Boolean,
    onHandwritingChange: (Boolean) -> Unit,
    clipboardHistory: Boolean,
    onClipboardHistoryChange: (Boolean) -> Unit,
    onClearClipboard: () -> Unit,
    onPickLanguage: () -> Unit,
    onLink: (SettingsLink) -> Unit
) {
    var confirmClearClipboard by rememberSaveable { mutableStateOf(false) }
    var confirmHandwriting by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        SettingsTopBar(scrolled = scroll.value > 0)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(scroll)
                .padding(horizontal = ScreenPadding)
        ) {
            Spacer(Modifier.height(8.dp))

            val ready = status.step == 2
            SettingsCard {
                LinkRow(
                    icon = R.drawable.ic_ui_keyboard,
                    title = stringResource(R.string.ready_keyboard),
                    subtitle = stringResource(if (ready) R.string.ready_on else R.string.ready_off),
                    subtitleColor = if (ready) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                    onClick = if (ready) null else ({ onLink(SettingsLink.FIX_KEYBOARD) })
                )
                if (update != UpdateState.None) {
                    RowDivider()
                    UpdateRow(update, onInstallUpdate)
                }
            }

            Section(stringResource(R.string.settings_section_typing)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_nepali_typing), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    StyleChoice(nepaliStyle, onStyleChange)
                }
                RowDivider()
                LinkRow(R.drawable.ic_ui_menu_book, stringResource(R.string.guide_title), stringResource(R.string.settings_guide_sub)) { onLink(SettingsLink.GUIDE) }
                RowDivider()
                SwitchRow(R.drawable.ic_ui_vibration, stringResource(R.string.settings_vibrate), feel.vibrate, onChange = onVibrateChange)
                RowDivider()
                SwitchRow(R.drawable.ic_ui_volume_up, stringResource(R.string.settings_sound), feel.sound, onChange = onSoundChange)
                RowDivider()
                SwitchRow(R.drawable.ic_ui_lightbulb, stringResource(R.string.settings_smart), smartSuggestions, stringResource(R.string.settings_smart_sub), onSmartSuggestionsChange)
                RowDivider()
                SwitchRow(R.drawable.ic_ui_shift, stringResource(R.string.settings_auto_caps), autoCapitalise, stringResource(R.string.settings_auto_caps_sub), onAutoCapitaliseChange)
                RowDivider()
                SwitchRow(R.drawable.ic_ui_spellcheck, stringResource(R.string.settings_word_suggestions), wordSuggestions, stringResource(R.string.settings_word_suggestions_sub), onWordSuggestionsChange)
                RowDivider()
                // Turning it on first says what goes to Google; turning it off deletes the model.
                SwitchRow(R.drawable.ic_ui_draw, stringResource(R.string.settings_handwriting), handwriting) { on ->
                    if (on) confirmHandwriting = true else onHandwritingChange(false)
                }
                RowDivider()
                SwitchRow(R.drawable.ic_ui_content_paste, stringResource(R.string.settings_clipboard), clipboardHistory, onChange = onClipboardHistoryChange)
                RowDivider()
                LinkRow(R.drawable.ic_ui_delete, stringResource(R.string.settings_clipboard_clear), null) { confirmClearClipboard = true }
                RowDivider(inset = 16.dp)
                LongPressDelay(feel.longPressMs, onLongPressChange)
            }
            if (confirmHandwriting) {
                AlertDialog(
                    onDismissRequest = { confirmHandwriting = false },
                    title = { Text(stringResource(R.string.settings_handwriting_title)) },
                    text = { Text(stringResource(R.string.handwriting_consent)) },
                    confirmButton = {
                        TextButton(onClick = { confirmHandwriting = false; onHandwritingChange(true) }) {
                            Text(stringResource(R.string.settings_handwriting_on))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmHandwriting = false }) { Text(stringResource(R.string.cancel)) }
                    }
                )
            }
            if (confirmClearClipboard) {
                AlertDialog(
                    onDismissRequest = { confirmClearClipboard = false },
                    title = { Text(stringResource(R.string.settings_clipboard_clear_title)) },
                    text = { Text(stringResource(R.string.settings_clipboard_clear_body)) },
                    confirmButton = {
                        TextButton(onClick = { confirmClearClipboard = false; onClearClipboard() }) {
                            Text(stringResource(R.string.settings_clipboard_clear_confirm))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmClearClipboard = false }) { Text(stringResource(R.string.cancel)) }
                    }
                )
            }

            Section(stringResource(R.string.settings_section_look)) {
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_key_height), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    SegmentedChoice(
                        options = listOf(
                            ChoiceOption(KeyHeight.SHORT, stringResource(R.string.settings_height_short)),
                            ChoiceOption(KeyHeight.NORMAL, stringResource(R.string.settings_height_normal)),
                            ChoiceOption(KeyHeight.TALL, stringResource(R.string.settings_height_tall))
                        ),
                        selected = feel.height,
                        onSelect = onHeightChange
                    )
                }
                RowDivider(inset = 16.dp)
                val custom = feel.height !in listOf(KeyHeight.SHORT, KeyHeight.NORMAL, KeyHeight.TALL)
                LinkRow(
                    R.drawable.ic_ui_straighten, stringResource(R.string.settings_adjust_height),
                    if (custom) stringResource(R.string.settings_height_custom) else null
                ) { onLink(SettingsLink.ADJUST_HEIGHT) }
                RowDivider(inset = 16.dp)
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_letter_size), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(10.dp))
                    SegmentedChoice(
                        options = listOf(
                            ChoiceOption(LetterSize.NORMAL, stringResource(R.string.settings_height_normal)),
                            ChoiceOption(LetterSize.LARGE, stringResource(R.string.settings_letters_large)),
                            ChoiceOption(LetterSize.LARGEST, stringResource(R.string.settings_letters_largest))
                        ),
                        selected = feel.letterSize,
                        onSelect = onLetterSizeChange
                    )
                }
                RowDivider(inset = 16.dp)
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(12.dp))
                    ThemePicker(feel.theme, feel.keyBorders, onThemeChange)
                }
                RowDivider(inset = 16.dp)
                SwitchRow(R.drawable.ic_ui_border_outer, stringResource(R.string.settings_key_borders), feel.keyBorders, stringResource(R.string.settings_key_borders_sub), onKeyBordersChange)
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = tryText,
                onValueChange = onTryTextChange,
                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                placeholder = { Text(stringResource(R.string.settings_try_hint)) },
                // Like a messaging app (and iOS's default), so auto-capitalisation can be tried here
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(14.dp)
            )

            Section(stringResource(R.string.settings_section_app)) {
                LinkRow(
                    icon = R.drawable.ic_ui_translate,
                    title = stringResource(R.string.settings_app_language),
                    subtitle = languageName(appLanguage),
                    onClick = onPickLanguage
                )
            }

            Section(stringResource(R.string.settings_section_help)) {
                LinkRow(R.drawable.ic_ui_shield, stringResource(R.string.privacy_title), stringResource(R.string.settings_privacy_sub)) { onLink(SettingsLink.PRIVACY) }
                RowDivider()
                LinkRow(R.drawable.ic_ui_mail, stringResource(R.string.settings_feedback), stringResource(R.string.settings_feedback_sub)) { onLink(SettingsLink.FEEDBACK) }
                RowDivider()
                LinkRow(R.drawable.ic_ui_star, stringResource(R.string.settings_rate), stringResource(R.string.settings_rate_sub)) { onLink(SettingsLink.RATE) }
            }

            // App names stay in English: they're the names on Google Play.
            Section(stringResource(R.string.settings_section_more_apps)) {
                LinkRow(R.drawable.app_icon_properpdf, "ProperPDF", stringResource(R.string.settings_app_properpdf_sub), appIcon = true) { onLink(SettingsLink.PROPER_PDF) }
                RowDivider()
                LinkRow(R.drawable.app_icon_gps_simulator, "GPS Simulator", stringResource(R.string.settings_app_gps_simulator_sub), appIcon = true) { onLink(SettingsLink.GPS_SIMULATOR) }
                RowDivider()
                LinkRow(R.drawable.app_icon_mero_contacts, "Mero Contacts", stringResource(R.string.settings_app_mero_contacts_sub), appIcon = true) { onLink(SettingsLink.MERO_CONTACTS) }
            }

            Section(stringResource(R.string.settings_section_legal)) {
                LinkRow(R.drawable.ic_ui_policy, stringResource(R.string.settings_privacy_policy), null) { onLink(SettingsLink.PRIVACY_POLICY) }
                RowDivider()
                LinkRow(R.drawable.ic_ui_gavel, stringResource(R.string.settings_terms), null) { onLink(SettingsLink.TERMS) }
                RowDivider()
                LinkRow(R.drawable.ic_ui_info, stringResource(R.string.settings_licences), stringResource(R.string.settings_version, versionName)) { onLink(SettingsLink.LICENCES) }
                RowDivider()
                LinkRow(R.drawable.ic_ui_code, stringResource(R.string.settings_source), stringResource(R.string.settings_source_sub)) { onLink(SettingsLink.SOURCE) }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/**
 * Plain toolbar: the app icon and "Nepali Keyboard settings" centred, with a hairline under it
 * once the page scrolls.
 */
@Composable
private fun SettingsTopBar(scrolled: Boolean) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).padding(horizontal = ScreenPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // The adaptive icon's layers drawn by hand: Compose can't paint <adaptive-icon>.
            // The foreground is 108 units with the visible part in the middle 72, hence 1.5x.
            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(colorResource(R.color.ic_launcher_background)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.requiredSize(39.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
        }
        HorizontalDivider(color = if (scrolled) MaterialTheme.colorScheme.outline else Color.Transparent)
    }
}

@Composable
private fun languageName(tag: String) = stringResource(
    when (tag) {
        AppLanguage.ENGLISH -> R.string.language_english
        AppLanguage.NEPALI -> R.string.language_nepali
        else -> R.string.language_system
    }
)

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp)
    )
    SettingsCard(content)
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .border(1.dp, MaterialTheme.colorScheme.outline, CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
        content = content
    )
}

@Composable
private fun RowDivider(inset: Dp = 56.dp) = HorizontalDivider(Modifier.padding(start = inset), color = MaterialTheme.colorScheme.outline)

@Composable
private fun LinkRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String?,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    appIcon: Boolean = false,
    onClick: (() -> Unit)?
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (appIcon) {
            // Another app's own icon, a bit larger, with the text still lined up with the other rows
            Image(
                painterResource(icon), null,
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.width(8.dp))
        } else {
            Icon(painterResource(icon), null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = subtitleColor) }
        }
        if (onClick != null) {
            Icon(painterResource(R.drawable.ic_ui_chevron_right), null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** How long to hold a key for its corner character. Shows the phone's own delay until it's moved. */
@Composable
private fun LongPressDelay(ms: Int, onChange: (Int) -> Unit) {
    val current = if (ms > 0) ms else ViewConfiguration.getLongPressTimeout()
    var shown by remember(current) { mutableFloatStateOf(current.toFloat()) }
    val title = stringResource(R.string.settings_long_press)
    val value = stringResource(R.string.settings_long_press_ms, shown.roundToInt())
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = shown,
            onValueChange = { shown = (it / 50).roundToInt() * 50f },
            onValueChangeFinished = { onChange(shown.roundToInt()) },
            valueRange = 200f..800f,
            colors = SliderDefaults.colors(inactiveTrackColor = MaterialTheme.colorScheme.outline),
            modifier = Modifier.semantics { contentDescription = title; stateDescription = value }
        )
        Row {
            Text(stringResource(R.string.settings_long_press_shorter), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.settings_long_press_longer), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SwitchRow(
    @DrawableRes icon: Int,
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = Color.White,
                checkedIconColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerLowest
            )
        )
    }
}

/** Follow the phone, English or Nepali. Each option is named in its own language. */
@Composable
fun LanguageDialog(current: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_app_language)) },
        text = {
            Column(Modifier.selectableGroup()) {
                listOf(
                    AppLanguage.SYSTEM to stringResource(R.string.language_system),
                    AppLanguage.ENGLISH to stringResource(R.string.language_english),
                    AppLanguage.NEPALI to stringResource(R.string.language_nepali)
                ).forEach { (tag, name) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .selectable(selected = tag == current, role = Role.RadioButton) { onPick(tag) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = tag == current, onClick = null, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    )
}

/** Credits and licences. The word list's CC BY-SA 4.0 attribution is required. */
@Composable
fun LicencesScreen(onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_ui_arrow_back), stringResource(R.string.back))
            }
            Text(stringResource(R.string.settings_licences), style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            listOf(
                R.string.licences_words_title to R.string.licences_words_body,
                R.string.licences_words_en_title to R.string.licences_words_en_body,
                R.string.licences_emoji_title to R.string.licences_emoji_body,
                R.string.licences_calendar_title to R.string.licences_calendar_body,
                R.string.licences_libraries_title to R.string.licences_libraries_body
            ).forEachIndexed { i, (title, body) ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * A Play update in the status card: a download bar while it downloads, then "Update ready ·
 * Restart". Restarting installs it (the keyboard closes and reopens with the new version).
 */
@Composable
private fun UpdateRow(update: UpdateState, onInstall: () -> Unit) {
    val ready = update == UpdateState.Ready
    val progress = (update as? UpdateState.Downloading)?.progress
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (ready) Modifier.clickable(onClick = onInstall) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painterResource(if (ready) R.drawable.ic_ui_system_update else R.drawable.ic_ui_download),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = if (ready) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(16.dp))
            Text(
                stringResource(if (ready) R.string.update_ready else R.string.update_downloading),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            when {
                ready -> Text(stringResource(R.string.update_restart), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                progress != null -> Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (update is UpdateState.Downloading) {
            if (progress != null) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), drawStopIndicator = {})
            else LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}
