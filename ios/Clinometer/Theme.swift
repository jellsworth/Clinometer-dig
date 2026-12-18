// PARITY: twin of android/app/src/main/java/dev/trailtools/clinometer/Theme.kt
import SwiftUI

/// Visual language: a field instrument. Matte black housing, an off-white
/// engraved scale, a single safety-orange hairline, monospaced figures.
///
/// PARITY: colors and sizes here must match shared/design-tokens.json and
/// android/.../Theme.kt. Run `python3 tools/check_parity.py` after changes.
enum Theme {
    // Housing & panels
    static let housing   = Color(hex: 0x121314)
    static let panel     = Color(hex: 0x1C1D20)
    static let bezel     = Color(hex: 0x4D4D4D)
    static let bezelDark = Color(hex: 0x292929)

    // Scale (the "drum" you read through the window)
    static let scale     = Color(hex: 0xF2EDE0)
    static let ink       = Color(hex: 0x141414)

    // Signals
    static let accent    = Color(hex: 0xFF5C1F)  // safety orange
    static let ok        = Color(hex: 0x5CDB75)
    static let warn      = Color(hex: 0xFFC238)
    static let zero      = Color(hex: 0x38BDF8)  // sky blue: ZERO is set

    // Text on housing
    static let readout   = Color(hex: 0xF2EDE0)
    static let label     = Color(hex: 0x949494)

    // Scale drum geometry (points)
    static let pointsPerDegree: CGFloat = 9
    static let tapeWidth: CGFloat = 112
    static let maxTapeHeight: CGFloat = 320

    static func mono(_ size: CGFloat, weight: Font.Weight = .regular) -> Font {
        .system(size: size, weight: weight, design: .monospaced)
    }

    /// Small engraved-style caption: uppercase, wide tracking.
    static let caption = Font.system(size: 10, weight: .semibold, design: .monospaced)
}

extension Color {
    /// 0xRRGGBB, sRGB.
    init(hex: UInt32) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: 1
        )
    }
}

extension View {
    /// Engraved caption styling used for all instrument labels.
    func engravedLabel(_ color: Color = Theme.label) -> some View {
        self.font(Theme.caption)
            .tracking(1.6)
            .textCase(.uppercase)
            .foregroundStyle(color)
    }
}

enum Format {
    /// "+08.4" style: always signed, fixed width, so digits don't jump around.
    static func signed(_ value: Double, decimals: Int = 1, width: Int = 5) -> String {
        let v = abs(value) < 0.05 ? 0 : value   // avoid "-0.0"
        return String(format: "%+0\(width).\(decimals)f", v)
    }
}
