import SwiftUI
import UIKit

/**
 * The keyboard's typing settings, stored in the App Group for the keyboard to read when it next
 * opens. [onChange] runs after each change (the screen reopens the keyboard to show it).
 *
 * The screen matches Android's Settings: Status, Typing, the try-it field, then App, Help and
 * Legal, with the same rows in the same order. It keeps the iOS look: inset grouped sections and
 * SF Symbols.
 */
struct TypingSettings: View {
    var onChange: () -> Void = {}

    @AppStorage(SharedSettings.Key.nepaliStyle, store: SharedSettings.group)
    private var style: NepaliStyle = .romanized
    @AppStorage(SharedSettings.Key.keyHeight, store: SharedSettings.group)
    private var keyHeight = KeySize.normal.rawValue
    @State private var adjustHeight = false
    @AppStorage(SharedSettings.Key.longPress, store: SharedSettings.group)
    private var longPress = SharedSettings.defaultLongPress
    @AppStorage(SharedSettings.Key.letterSize, store: SharedSettings.group)
    private var letterSize: LetterSizeChoice = .normal
    @AppStorage(SharedSettings.Key.theme, store: SharedSettings.group)
    private var theme: KeyboardThemeChoice = .system
    @AppStorage(SharedSettings.Key.keyBorders, store: SharedSettings.group)
    private var keyBorders = true
    @AppStorage(SharedSettings.Key.smartSuggestions, store: SharedSettings.group)
    private var smartSuggestions = true
    @AppStorage(SharedSettings.Key.autoCapitalise, store: SharedSettings.group)
    private var autoCapitalise = true
    @AppStorage(SharedSettings.Key.wordSuggestions, store: SharedSettings.group)
    private var wordSuggestions = true
    @AppStorage(SharedSettings.Key.sound, store: SharedSettings.group)
    private var sound = SharedSettings.defaultSound
    @AppStorage(SharedSettings.Key.vibrate, store: SharedSettings.group)
    private var vibrate = SharedSettings.defaultVibrate
    @AppStorage(SharedSettings.Key.clipboardHistory, store: SharedSettings.group)
    private var clipboardHistory = true
    @AppStorage(SharedSettings.Key.handwriting, store: SharedSettings.group)
    private var handwriting = false
    @State private var confirmHandwriting = false
    @State private var confirmClear = false
    @State private var showGuide = false
    @Environment(\.openURL) private var openURL

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            SettingsGroup("Typing") {
                VStack(alignment: .leading, spacing: 8) {
                    Text("Nepali typing")
                    Picker("Nepali typing", selection: styleBinding) {
                        Text("Romanized").tag(NepaliStyle.romanized)
                        Text("Traditional").tag(NepaliStyle.traditional)
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                }
                .padding(16)
                RowDivider()
                LinkRow(icon: "book", title: "Romanized typing guide", subtitle: "What to type for each letter") { showGuide = true }
                    .sheet(isPresented: $showGuide) { TypingGuideView() }
                RowDivider()
                SwitchRow(icon: "iphone.radiowaves.left.and.right", title: "Vibrate on key press", isOn: $vibrate)
                RowDivider()
                // playInputClick() is silent unless the system setting is on as well
                SwitchRow(icon: "speaker.wave.2", title: "Sound on key press",
                          subtitle: "When keyboard sound is on in iPhone Settings", isOn: $sound)
                RowDivider()
                SwitchRow(icon: "lightbulb", title: "Smart suggestions",
                          subtitle: "Dates, amounts and units as you type", isOn: $smartSuggestions)
                RowDivider()
                SwitchRow(icon: "shift", title: "Auto-capitalisation",
                          subtitle: "Start English sentences with a capital", isOn: $autoCapitalise)
                RowDivider()
                SwitchRow(icon: "text.badge.checkmark", title: "Word suggestions",
                          subtitle: "Complete and correct English words as you type", isOn: $wordSuggestions)
                RowDivider()
                handwritingRow
                RowDivider()
                clipboard
                RowDivider(inset: 16)
                longPressDelay
            }
            // Like Android: how the keyboard looks, right above the try-it field
            SettingsGroup("Look") {
                VStack(alignment: .leading, spacing: 8) {
                    Text("Keyboard height")
                    // A height set by dragging matches no segment, so none is selected
                    Picker("Keyboard height", selection: $keyHeight) {
                        Text("Short").tag(KeySize.short.rawValue)
                        Text("Normal").tag(KeySize.normal.rawValue)
                        Text("Tall").tag(KeySize.tall.rawValue)
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                }
                .padding(16)
                RowDivider(inset: 16)
                LinkRow(icon: "arrow.up.and.down", title: "Adjust height",
                        value: KeySize(rawValue: keyHeight) == nil ? String(localized: "Custom") : nil) {
                    // The keyboard, if the try-it field has it open, would cover the drawing
                    UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
                    adjustHeight = true
                }
                .fullScreenCover(isPresented: $adjustHeight) { AdjustHeightView() }
                RowDivider(inset: 16)
                VStack(alignment: .leading, spacing: 8) {
                    Text("Letter size")
                    Picker("Letter size", selection: $letterSize) {
                        Text("Normal").tag(LetterSizeChoice.normal)
                        Text("Large").tag(LetterSizeChoice.large)
                        Text("Largest").tag(LetterSizeChoice.largest)
                    }
                    .pickerStyle(.segmented)
                    .labelsHidden()
                }
                .padding(16)
                RowDivider(inset: 16)
                VStack(alignment: .leading, spacing: 12) {
                    Text("Theme")
                    ThemePicker(selection: $theme, keyBorders: keyBorders)
                }
                .padding(16)
                RowDivider(inset: 16)
                SwitchRow(icon: "square.dashed", title: "Key borders", subtitle: "Off gives flat keys", isOn: $keyBorders)
            }
            .padding(.top, 28)
            .onChange(of: keyHeight) { _ in onChange() }
            .onChange(of: letterSize) { _ in onChange() }
            .onChange(of: theme) { _ in onChange() }
            .onChange(of: keyBorders) { _ in onChange() }
        }
        .onChange(of: smartSuggestions) { _ in onChange() }
        .onChange(of: autoCapitalise) { _ in onChange() }
        .onChange(of: wordSuggestions) { _ in onChange() }
        .onChange(of: sound) { _ in onChange() }
        .onChange(of: vibrate) { _ in onChange() }
        .onChange(of: clipboardHistory) { _ in onChange() }
    }

    /**
     * Clipboard history is the one feature that needs Full Access: without it iOS hides the
     * pasteboard from keyboards. The app can't tell whether it's on, so the row just opens the
     * app's page in iPhone Settings (Keyboards → Allow Full Access).
     */
    @ViewBuilder
    private var clipboard: some View {
        SwitchRow(icon: "doc.on.clipboard", title: "Clipboard history",
                  subtitle: "Needs Full Access. Kept on this iPhone only.", isOn: $clipboardHistory)
        RowDivider()
        LinkRow(icon: "lock.open", title: "Full Access") {
            if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
        }
        RowDivider()
        LinkRow(icon: "trash", title: "Clear clipboard history", showsChevron: false) { confirmClear = true }
            .alert("Clear clipboard history?", isPresented: $confirmClear) {
                Button("Clear", role: .destructive) { SharedSettings.clearClipboardHistory() }
                Button("Cancel", role: .cancel) {}
            } message: {
                Text("This removes every saved item, including pinned ones.")
            }
    }

    /** How long to hold a key for its corner character. */
    private var longPressDelay: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("Long-press delay")
                Spacer()
                Text("\(longPress) ms").foregroundStyle(.secondary).monospacedDigit()
            }
            .accessibilityHidden(true)
            Slider(value: Binding(get: { Double(longPress) }, set: { longPress = Int($0) }), in: 200...800, step: 50) {
                Text("Long-press delay")
            } minimumValueLabel: {
                Text("Shorter").font(.footnote).foregroundStyle(.secondary)
            } maximumValueLabel: {
                Text("Longer").font(.footnote).foregroundStyle(.secondary)
            } onEditingChanged: { editing in
                if !editing { onChange() }
            }
            .tint(Color.crimson)
            .accessibilityValue(Text("\(longPress) ms"))
        }
        .padding(16)
    }

    /**
     * Like Android's Settings switch: turning it on asks first (Google model download and ML Kit
     * diagnostics); turning it off makes the keyboard delete the model when it next opens.
     */
    private var handwritingRow: some View {
        SwitchRow(
            icon: "pencil.and.scribble",
            title: "Handwriting (uses Google)",
            subtitle: "Needs Full Access for the model download",
            isOn: Binding(
                get: { handwriting },
                set: { on in
                    if on { confirmHandwriting = true } else { handwriting = false; onChange() }
                }
            )
        )
        .alert("Turn on handwriting?", isPresented: $confirmHandwriting) {
            Button("Turn on") { handwriting = true; onChange() }
            Button("Cancel", role: .cancel) {}
        } message: {
            Text("Writing is recognised on this iPhone. Turning it on downloads Google’s Nepali handwriting model (about 15 MB) once, and Google’s ML Kit then sends Google usage diagnostics such as phone model and app version, never what you write. Turning it off here deletes the model.")
        }
    }

    /** Also stamps the time, so this choice beats an older one made in the keyboard's menu. */
    private var styleBinding: Binding<NepaliStyle> {
        Binding(
            get: { style },
            set: { newValue in
                style = newValue
                SharedSettings.group.set(Date().timeIntervalSince1970, forKey: SharedSettings.Key.nepaliStyleTime)
                onChange()
            }
        )
    }
}

/** App, Help, More from this developer and Legal: the same rows as Android's Settings. */
struct AboutSettings: View {
    @State private var page: InfoPage?
    @Environment(\.openURL) private var openURL

    static let supportEmail = "nepali.indie.dev@gmail.com"
    static let privacyPolicy = URL(string: "https://nepali-indie-dev.github.io/nepali-keyboard/privacy-policy.html")!
    static let terms = URL(string: "https://nepali-indie-dev.github.io/nepali-keyboard/terms-of-service.html")!
    static let sourceCode = URL(string: "https://github.com/theGBguy/nepali-unicode-keyboard")!
    /** Opens the App Store's review page for this app. */
    static let rate = URL(string: "https://apps.apple.com/app/id6831912584?action=write-review")!
    static let properPdf = URL(string: "https://apps.apple.com/app/id6760956540")!
    static let properImage = URL(string: "https://apps.apple.com/app/id6778331646")!
    static let kmlKmzViewer = URL(string: "https://apps.apple.com/app/id6818108327")!

    var body: some View {
        VStack(spacing: 0) {
            SettingsGroup("App") {
                // iOS keeps each app's language in the app's page in iPhone Settings
                LinkRow(icon: "globe", title: "App language", value: Self.languageName) { openSettings() }
            }
            SettingsGroup("Help") {
                LinkRow(icon: "checkmark.shield", title: "Privacy", subtitle: "What the keyboard can and can’t do") {
                    page = .privacy
                }
                RowDivider()
                LinkRow(icon: "envelope", title: "Send feedback", subtitle: "Report a wrong word or a bug") {
                    if let url = Self.feedbackURL { openURL(url) }
                }
                RowDivider()
                LinkRow(icon: "star", title: "Rate on the App Store", subtitle: "Helps other Nepali speakers find it") {
                    openURL(Self.rate)
                }
            }
            .padding(.top, 28)
            // The developer's iPhone apps; their names stay in English, as on the App Store
            SettingsGroup("More from this developer") {
                LinkRow(icon: "ProperPDFIcon", title: "ProperPDF", subtitle: "Merge, split, sign and shrink PDFs", appIcon: true) {
                    openURL(Self.properPdf)
                }
                RowDivider()
                LinkRow(icon: "ProperImageIcon", title: "ProperImage", subtitle: "Turn HEIC photos into JPG and resize them",
                        appIcon: true) {
                    openURL(Self.properImage)
                }
                RowDivider()
                LinkRow(icon: "KmlKmzViewerIcon", title: "KML KMZ Viewer", subtitle: "Open KML and KMZ files on Apple Maps",
                        appIcon: true) {
                    openURL(Self.kmlKmzViewer)
                }
            }
            .padding(.top, 28)
            SettingsGroup("Legal") {
                LinkRow(icon: "hand.raised", title: "Privacy policy") { openURL(Self.privacyPolicy) }
                RowDivider()
                LinkRow(icon: "doc.text", title: "Terms of use") { openURL(Self.terms) }
                RowDivider()
                LinkRow(icon: "info.circle", title: "Licences and credits", subtitle: "Version \(Self.version)") {
                    page = .licences
                }
                RowDivider()
                LinkRow(icon: "chevron.left.forwardslash.chevron.right", title: "Source code",
                        subtitle: "Open source on GitHub") { openURL(Self.sourceCode) }
            }
            .padding(.top, 28)
        }
        .sheet(item: $page) { page in
            switch page {
            case .privacy: PrivacyView()
            case .licences: LicencesView()
            }
        }
    }

    private func openSettings() {
        if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
    }

    /** The language the app is showing, named in its own language like Android's. */
    private static var languageName: String {
        Bundle.main.preferredLocalizations.first == "ne" ? "नेपाली" : "English"
    }

    static var version: String {
        Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""
    }

    /** A mail draft with the version and device filled in, to help with bug reports (as on Android). */
    private static var feedbackURL: URL? {
        var system = utsname()
        uname(&system)
        let model = withUnsafeBytes(of: system.machine) { String(decoding: $0.prefix { $0 != 0 }, as: UTF8.self) }
        var mail = URLComponents()
        mail.scheme = "mailto"
        mail.path = supportEmail
        mail.queryItems = [
            URLQueryItem(name: "subject", value: String(localized: "Nepali Unicode Keyboard feedback")),
            URLQueryItem(name: "body", value: "\n\n—\n\(String(localized: "Version \(version)")) · iOS \(UIDevice.current.systemVersion) · \(model)")
        ]
        return mail.url
    }
}

enum InfoPage: Identifiable {
    case privacy, licences
    var id: Self { self }
}

// MARK: - Building blocks

/** An inset grouped section, drawn by hand so the screen stays one ScrollView (the try-it field relies on it). */
struct SettingsGroup<Content: View>: View {
    private let title: LocalizedStringKey?
    private let content: Content

    init(_ title: LocalizedStringKey? = nil, @ViewBuilder content: () -> Content) {
        self.title = title
        self.content = content()
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            if let title {
                Text(title)
                    .font(.footnote)
                    .textCase(.uppercase)
                    .foregroundStyle(.secondary)
                    .accessibilityAddTraits(.isHeader)
                    .padding(.leading, 16)
                    .padding(.bottom, 7)
            }
            VStack(alignment: .leading, spacing: 0) { content }
                .background(Color(uiColor: .secondarySystemGroupedBackground))
                .clipShape(RoundedRectangle(cornerRadius: 10, style: .continuous))
        }
    }
}

/** The divider between rows, starting at the title like iOS's own lists. */
struct RowDivider: View {
    var inset: CGFloat = 54
    var body: some View { Divider().padding(.leading, inset) }
}

/** Icon, title and an optional subtitle: the left side of every row. */
struct RowLabel: View {
    let icon: String
    let title: LocalizedStringKey
    var subtitle: LocalizedStringKey?
    var subtitleColor: Color = .secondary
    /** [icon] names another app's icon in the asset catalog, not an SF Symbol. */
    var appIcon = false

    var body: some View {
        // An app icon is a bit larger; the text stays lined up with the other rows
        HStack(spacing: appIcon ? 8 : 14) {
            if appIcon {
                Image(icon)
                    .resizable()
                    .frame(width: 30, height: 30)
                    .clipShape(RoundedRectangle(cornerRadius: 7, style: .continuous))
                    .accessibilityHidden(true)
            } else {
                Image(systemName: icon)
                    .font(.body)
                    .foregroundStyle(.primary)
                    .frame(width: 24)
                    .accessibilityHidden(true)
            }
            VStack(alignment: .leading, spacing: 2) {
                Text(title).foregroundStyle(.primary)
                if let subtitle {
                    Text(subtitle).font(.footnote).foregroundStyle(subtitleColor)
                }
            }
        }
    }
}

struct SwitchRow: View {
    let icon: String
    let title: LocalizedStringKey
    var subtitle: LocalizedStringKey?
    @Binding var isOn: Bool

    var body: some View {
        Toggle(isOn: $isOn) { RowLabel(icon: icon, title: title, subtitle: subtitle) }
            .tint(Color.crimson)
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .frame(minHeight: 48)
    }
}

/** A row that opens something. [value] is shown on the right in grey, like iOS's own value rows. */
struct LinkRow: View {
    let icon: String
    let title: LocalizedStringKey
    var subtitle: LocalizedStringKey?
    var value: String?
    var showsChevron = true
    var appIcon = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 8) {
                RowLabel(icon: icon, title: title, subtitle: subtitle, appIcon: appIcon)
                Spacer(minLength: 8)
                if let value {
                    Text(verbatim: value).foregroundStyle(.secondary)
                }
                if showsChevron {
                    Image(systemName: "chevron.right")
                        .font(.footnote.weight(.semibold))
                        .foregroundStyle(.tertiary)
                        .accessibilityHidden(true)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .frame(minHeight: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(RowButtonStyle())
    }
}

/** The grey press highlight of iOS list rows. */
struct RowButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .background(configuration.isPressed ? Color(uiColor: .systemGray4) : .clear)
    }
}

#Preview {
    ScrollView {
        VStack(spacing: 28) {
            TypingSettings()
            AboutSettings()
        }
        .padding(20)
    }
    .background(Color(uiColor: .systemGroupedBackground))
}
