import Foundation
import CoreGraphics

/**
 * Settings the app and the keyboard share through the App Group. The app writes them; the
 * keyboard reads them each time it opens. Without Full Access iOS gives the keyboard read-only
 * access to the group (its writes are silently dropped), so anything the keyboard itself changes
 * is stored in its own defaults as well (see the keyboard's `DefaultsKeyboardPrefs`).
 *
 * Keys and values match Android's SharedPreferences, so the shared Kotlin code sees the same names.
 */
enum SharedSettings {
    static let groupID = "group.io.github.thegbguy.nepalikeyboard"

    /** The group's defaults; the app's own defaults if the group isn't available (unsigned builds). */
    static let group: UserDefaults = UserDefaults(suiteName: groupID) ?? .standard

    enum Key {
        static let nepaliStyle = "nepali_style"
        /** When [nepaliStyle] was last set, in seconds since 1970, so the newer of two copies wins. */
        static let nepaliStyleTime = "nepali_style_time"
        static let keyHeight = "key_height"
        static let keyHeightLandscape = "key_height_landscape"
        static let letterSize = "letter_size"
        static let longPress = "long_press_ms"
        static let theme = "theme"
        static let keyBorders = "key_borders"
        static let smartSuggestions = "smart_suggestions"
        static let autoCapitalise = "auto_capitalise"
        static let wordSuggestions = "word_suggestions"
        static let sound = "sound"
        static let vibrate = "vibrate"
        static let clipboardHistory = "clipboard_history"
        /** Handwriting is on: the user agreed to the model download (in the keyboard or the app). */
        static let handwriting = "handwriting"
    }

    /**
     * The keyboard's clipboard history (Android's text format). Only the keyboard writes it, and
     * only with Full Access; the app can delete it.
     */
    static var clipboardFile: URL? {
        FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: groupID)?
            .appendingPathComponent("clipboard.txt")
    }

    static func clearClipboardHistory() {
        guard let file = clipboardFile else { return }
        try? FileManager.default.removeItem(at: file)
    }

    static var hasClipboardHistory: Bool {
        guard let file = clipboardFile else { return false }
        return FileManager.default.fileExists(atPath: file.path)
    }

    /**
     * iOS defaults, which differ from Android's: the click plays only when the system's Keyboard
     * Feedback → Sound is on too, like Apple's keyboard; haptics start off, like Keyboard
     * Feedback → Haptic.
     */
    static let defaultSound = true
    static let defaultVibrate = false
    /** How long a key is held for its corner character, in ms. */
    static let defaultLongPress = 400
}

/** How Nepali is typed; stored as Android's values. */
enum NepaliStyle: String, CaseIterable {
    case romanized
    case traditional
}

/** Size of the letters on the keys; stored as the shared `LetterSize` enum's names. */
enum LetterSizeChoice: String, CaseIterable {
    case normal = "NORMAL"
    case large = "LARGE"
    case largest = "LARGEST"

    var scale: CGFloat {
        switch self {
        case .normal: return 1
        case .large: return 1.2
        case .largest: return 1.4
        }
    }
}

/**
 * Key heights as the app stores them, in the shared `KeyHeight`'s format: a preset's name, or a
 * number for a height set by dragging. (The app doesn't link the shared Kotlin code.)
 */
enum KeySize: String, CaseIterable {
    case short = "SHORT"
    case normal = "NORMAL"
    case tall = "TALL"

    var height: Int {
        switch self {
        case .short: return 36
        case .normal: return 42
        case .tall: return 48
        }
    }

    static let range = 28...64

    static func height(stored: String) -> Int {
        if let preset = KeySize(rawValue: stored) { return preset.height }
        return Int(stored).map { min(max($0, range.lowerBound), range.upperBound) } ?? KeySize.normal.height
    }

    static func stored(height: Int) -> String {
        allCases.first { $0.height == height }?.rawValue ?? String(height)
    }
}
