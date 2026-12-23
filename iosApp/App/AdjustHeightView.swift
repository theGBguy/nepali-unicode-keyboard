import SwiftUI
import UIKit

/**
 * A drawing of the keyboard at the bottom of the screen with a handle on its top edge: drag to
 * resize it. The app is portrait only, so the orientation to set is a choice at the top (Android's
 * screen follows the phone). The keyboard reads the heights the next time it opens.
 */
struct AdjustHeightView: View {
    @AppStorage(SharedSettings.Key.keyHeight, store: SharedSettings.group)
    private var portraitHeight = KeySize.normal.rawValue
    /** Empty until it's set: landscape then uses the portrait height. */
    @AppStorage(SharedSettings.Key.keyHeightLandscape, store: SharedSettings.group)
    private var landscapeHeight = ""
    @AppStorage(SharedSettings.Key.theme, store: SharedSettings.group)
    private var theme: KeyboardThemeChoice = .system
    @AppStorage(SharedSettings.Key.keyBorders, store: SharedSettings.group)
    private var keyBorders = true
    @AppStorage(SharedSettings.Key.nepaliStyle, store: SharedSettings.group)
    private var style: NepaliStyle = .romanized
    @AppStorage(SharedSettings.Key.letterSize, store: SharedSettings.group)
    private var letterSize: LetterSizeChoice = .normal
    @State private var landscape = false
    /** The height when the drag began. */
    @State private var dragStart: Int?
    @Environment(\.dismiss) private var dismiss
    @Environment(\.colorScheme) private var scheme

    private var height: Int {
        let stored = landscape && !landscapeHeight.isEmpty ? landscapeHeight : portraitHeight
        return min(KeySize.height(stored: stored), largest)
    }

    /** In landscape the keyboard takes at most 80% of the screen (the shared `KeyHeight.fit`). */
    private var largest: Int {
        guard landscape else { return KeySize.range.upperBound }
        let screen = UIScreen.main.bounds.size
        let fitting = (min(screen.width, screen.height) * 0.8 - 40) / 6 - 7
        return min(max(Int(fitting), KeySize.range.lowerBound), KeySize.range.upperBound)
    }

    private var isDefault: Bool {
        landscape ? landscapeHeight.isEmpty : portraitHeight == KeySize.normal.rawValue
    }

    private func set(_ height: Int) {
        let stored = KeySize.stored(height: min(max(height, KeySize.range.lowerBound), largest))
        if landscape { landscapeHeight = stored } else { portraitHeight = stored }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                Picker("Orientation", selection: $landscape) {
                    Text("Portrait").tag(false)
                    Text("Landscape").tag(true)
                }
                .pickerStyle(.segmented)
                .labelsHidden()
                .padding(.horizontal, 20)
                .padding(.top, 8)
                Spacer(minLength: 0)
                Text("Drag the handle up or down.")
                    .foregroundStyle(.secondary)
                Spacer(minLength: 0)
                handle
                KeyboardDrawing(height: CGFloat(height), traditional: style == .traditional,
                                swatch: theme.swatch(dark: scheme == .dark), keyBorders: keyBorders,
                                letterSize: max(21, min(21 * letterSize.scale, CGFloat(height) * 0.65)))
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .navigationTitle("Adjust height")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Reset") {
                        if landscape { landscapeHeight = "" } else { portraitHeight = KeySize.normal.rawValue }
                    }
                    .disabled(isDefault)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
        .tint(Color.crimson)
    }

    private var handle: some View {
        Capsule()
            .fill(Color.crimson)
            .frame(width: 40, height: 5)
            .frame(maxWidth: .infinity)
            .frame(height: 32)
            .overlay(alignment: .bottom) { Color.crimson.frame(height: 2) }
            .contentShape(Rectangle())
            .gesture(
                // Global, because the handle moves with the drag
                DragGesture(minimumDistance: 0, coordinateSpace: .global)
                    .onChanged { drag in
                        let start = dragStart ?? height
                        dragStart = start
                        // Every row takes an equal part of the distance, so the edge stays under the finger
                        let rows = CGFloat(KeyboardDrawing.rows(traditional: style == .traditional).count + 1)
                        set(start - Int((drag.translation.height / rows).rounded()))
                    }
                    .onEnded { _ in dragStart = nil }
            )
            .accessibilityElement()
            .accessibilityLabel(Text("Keyboard height"))
            .accessibilityValue(Text(verbatim: "\(height)"))
            .accessibilityAdjustableAction { direction in
                switch direction {
                case .increment: set(height + 1)
                case .decrement: set(height - 1)
                @unknown default: break
                }
            }
    }
}

/** The keyboard's rows at a key height, with the sizes of the keyboard's `KeyboardMetrics`. */
struct KeyboardDrawing: View {
    let height: CGFloat
    let traditional: Bool
    let swatch: ThemeSwatch
    let keyBorders: Bool
    /** Already fitted to the key, like the shared `KeyFeel.fontSize`. */
    let letterSize: CGFloat

    /** The rows above the bottom one; ⇧ and ⌫ stand for those keys. */
    static func rows(traditional: Bool) -> [[String]] {
        let rows = traditional
            ? ["१ २ ३ ४ ५ ६ ७ ८ ९ ०", "ञ घ ङ झ छ ट ठ ड ढ ण", "ध भ च त थ ग ष य उ े", "ब क म ा न ज व प ि स", "⇧ श ह अ ख द ल फ र ु ⌫"]
            : ["1 2 3 4 5 6 7 8 9 0", "q w e r t y u i o p", "a s d f g h j k l", "⇧ z x c v b n m ⌫"]
        return rows.map { $0.components(separatedBy: " ") }
    }

    var body: some View {
        VStack(spacing: 7) {
            Color.clear.frame(height: 33)
            ForEach(Array(Self.rows(traditional: traditional).enumerated()), id: \.offset) { index, row in
                HStack(spacing: 5) {
                    ForEach(row, id: \.self) { label in
                        switch label {
                        case "⇧": key(symbol: "shift")
                        case "⌫": key(symbol: "delete.left")
                        default: key(label, size: letterSize)
                        }
                    }
                }
                .padding(.horizontal, row.count == 9 && row[0] != "⇧" ? 20 : 0)
                .frame(height: index == 0 ? height - 6 : height)
            }
            HStack(spacing: 5) {
                key("?123", size: 14, function: true).frame(width: 50)
                key("🇳🇵", size: 20, function: true).frame(width: 44)
                key("")
                key(symbol: "return", accent: true).frame(width: 50)
            }
            .frame(height: height)
        }
        .padding(.horizontal, 3)
        .padding(.bottom, 11)
        .background(Color(hex: swatch.background).ignoresSafeArea(edges: .bottom))
        .accessibilityHidden(true)
    }

    private func key(_ label: String = "", symbol: String? = nil, size: CGFloat = 21, function: Bool = false,
                     accent: Bool = false) -> some View {
        let face = accent ? swatch.accent : (function || symbol != nil ? swatch.functionKey : swatch.key)
        return RoundedRectangle(cornerRadius: 7)
            .fill(keyBorders || accent ? Color(hex: face) : .clear)
            .overlay {
                if let symbol {
                    Image(systemName: symbol).font(.system(size: 19))
                        .foregroundStyle(accent ? Color.white : Color(hex: swatch.keyText))
                } else {
                    Text(verbatim: label).font(.system(size: size)).lineLimit(1).minimumScaleFactor(0.6)
                        .foregroundStyle(Color(hex: swatch.keyText))
                }
            }
    }
}
