import Foundation
import NepaliKeyboardShared

/**
 * Keyboard settings. The app's Settings write to the App Group, which the keyboard can only read
 * without Full Access: its writes are dropped silently, though this process's defaults cache
 * still shows them. So:
 * - key height, theme, key borders, smart suggestions, sound, vibration and clipboard history come from the group;
 * - Nepali style is set in two places (the app's Settings and the keyboard's language menu). Each
 *   copy has a timestamp and the newer one wins. With Full Access the keyboard also writes the
 *   group, so the app shows the keyboard's choice;
 * - what only the keyboard changes (current language, emoji recents...) stays in its own defaults.
 */
final class DefaultsKeyboardPrefs: NSObject, KeyboardPrefs {
    private let local: UserDefaults
    private let group: UserDefaults
    private let canWriteGroup: () -> Bool
    private let now: () -> Date

    init(
        local: UserDefaults = .standard,
        group: UserDefaults = SharedSettings.group,
        canWriteGroup: @escaping () -> Bool,
        now: @escaping () -> Date = Date.init
    ) {
        self.local = local
        self.group = group
        self.canWriteGroup = canWriteGroup
        self.now = now
    }

    // MARK: Shared with the app

    var nepaliStyle: LanguageMode {
        get {
            let key = SharedSettings.Key.nepaliStyle
            let time = SharedSettings.Key.nepaliStyleTime
            let fromApp = group.string(forKey: key)
            let fromKeyboard = local.string(forKey: key)
            let style = local.double(forKey: time) > group.double(forKey: time) ? fromKeyboard : (fromApp ?? fromKeyboard)
            return style == NepaliStyle.traditional.rawValue ? .nepali : .transliteration
        }
        set {
            let value = (newValue == .nepali ? NepaliStyle.traditional : .romanized).rawValue
            let time = now().timeIntervalSince1970
            for defaults in canWriteGroup() ? [local, group] : [local] {
                defaults.set(value, forKey: SharedSettings.Key.nepaliStyle)
                defaults.set(time, forKey: SharedSettings.Key.nepaliStyleTime)
            }
        }
    }

    var keyHeight: Int32 {
        get { KeyHeight.shared.decode(stored: group.string(forKey: SharedSettings.Key.keyHeight)) }
        // The app sets it; the keyboard never does
        set { if canWriteGroup() { group.set(KeyHeight.shared.encode(height: newValue), forKey: SharedSettings.Key.keyHeight) } }
    }

    /** 0 until it's set: landscape then uses [keyHeight]. An empty string (Reset) counts as not set. */
    var keyHeightLandscape: Int32 {
        get {
            let stored = group.string(forKey: SharedSettings.Key.keyHeightLandscape) ?? ""
            return stored.isEmpty ? 0 : KeyHeight.shared.decode(stored: stored)
        }
        set {
            let stored = newValue == 0 ? "" : KeyHeight.shared.encode(height: newValue)
            if canWriteGroup() { group.set(stored, forKey: SharedSettings.Key.keyHeightLandscape) }
        }
    }

    var letterSize: LetterSize {
        get { LetterSize.companion.fromName(name: group.string(forKey: SharedSettings.Key.letterSize)) }
        set { if canWriteGroup() { group.set(newValue.name, forKey: SharedSettings.Key.letterSize) } }
    }

    var longPressMs: Int32 {
        get { Int32(group.object(forKey: SharedSettings.Key.longPress) as? Int ?? SharedSettings.defaultLongPress) }
        set { if canWriteGroup() { group.set(Int(newValue), forKey: SharedSettings.Key.longPress) } }
    }

    /** Set in the app; follows light/dark mode by default. */
    var theme: KeyboardTheme {
        get { KeyboardTheme.companion.fromName(name: group.string(forKey: SharedSettings.Key.theme)) }
        set { if canWriteGroup() { group.set(newValue.name, forKey: SharedSettings.Key.theme) } }
    }

    var keyBorders: Bool {
        get { group.object(forKey: SharedSettings.Key.keyBorders) as? Bool ?? true }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.keyBorders) } }
    }

    var smartSuggestions: Bool {
        get { group.object(forKey: SharedSettings.Key.smartSuggestions) as? Bool ?? true }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.smartSuggestions) } }
    }

    var autoCapitalise: Bool {
        get { group.object(forKey: SharedSettings.Key.autoCapitalise) as? Bool ?? true }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.autoCapitalise) } }
    }

    var wordSuggestions: Bool {
        get { group.object(forKey: SharedSettings.Key.wordSuggestions) as? Bool ?? true }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.wordSuggestions) } }
    }

    var sound: Bool {
        get { group.object(forKey: SharedSettings.Key.sound) as? Bool ?? SharedSettings.defaultSound }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.sound) } }
    }

    var vibrate: Bool {
        get { group.object(forKey: SharedSettings.Key.vibrate) as? Bool ?? SharedSettings.defaultVibrate }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.vibrate) } }
    }

    // MARK: The keyboard's own

    var typeNepali: Bool {
        get { local.object(forKey: "type_nepali") as? Bool ?? true }
        set { local.set(newValue, forKey: "type_nepali") }
    }

    var emojiRecents: [String] {
        get { EmojiRecents.shared.decode(stored: local.string(forKey: "emoji_recents")) }
        set { local.set(EmojiRecents.shared.encode(recents: newValue), forKey: "emoji_recents") }
    }

    /** Set in the app; history needs Full Access as well. */
    var clipboardHistory: Bool {
        get { group.object(forKey: SharedSettings.Key.clipboardHistory) as? Bool ?? true }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.clipboardHistory) } }
    }

    /**
     * Turned on in the keyboard (which needs Full Access for handwriting, so it can write the
     * group) or in the app; turning it off in the app deletes the model when the keyboard next opens.
     */
    var handwriting: Bool {
        get { group.bool(forKey: SharedSettings.Key.handwriting) }
        set { if canWriteGroup() { group.set(newValue, forKey: SharedSettings.Key.handwriting) } }
    }

    var feel: KeyFeel {
        KeyFeel(height: keyHeight, vibrate: vibrate, sound: sound, theme: theme, keyBorders: keyBorders,
                landscapeHeight: keyHeightLandscape, letterSize: letterSize,
                longPressMs: longPressMs)
    }
}
