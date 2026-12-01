import SwiftUI
import MuslimPlannerCore

enum BrandColor {
    static let emerald = Color(red: 0.043, green: 0.518, blue: 0.341)
    static let emeraldBright = Color(red: 0.196, green: 0.843, blue: 0.294)
    static let gold = Color(red: 0.831, green: 0.659, blue: 0.294)
    static let night = Color(red: 0.043, green: 0.122, blue: 0.102)

    static func accent(for scheme: ColorScheme) -> Color {
        scheme == .dark ? emeraldBright : emerald
    }

    static func surahGradient(_ surahNumber: Int) -> LinearGradient {
        let hue1 = Double((150 + surahNumber * 23) % 360) / 360.0
        let hue2 = Double((190 + surahNumber * 23) % 360) / 360.0
        return LinearGradient(
            colors: [
                Color(hue: hue1, saturation: 0.55, brightness: 0.62),
                Color(hue: hue2, saturation: 0.70, brightness: 0.28),
            ],
            startPoint: .topLeading,
            endPoint: .bottomTrailing
        )
    }

    static func prayerSky(_ type: PrayerType) -> LinearGradient {
        let colors: [Color]
        switch type {
        case .fajr:
            colors = [Color(red: 0.118, green: 0.133, blue: 0.365), Color(red: 0.835, green: 0.482, blue: 0.431)]
        case .dhuhr:
            colors = [Color(red: 0.039, green: 0.400, blue: 0.761), Color(red: 0.337, green: 0.706, blue: 0.961)]
        case .asr:
            colors = [Color(red: 0.788, green: 0.443, blue: 0.118), Color(red: 0.941, green: 0.706, blue: 0.286)]
        case .maghrib:
            colors = [Color(red: 0.298, green: 0.114, blue: 0.341), Color(red: 0.886, green: 0.455, blue: 0.302)]
        case .isha:
            colors = [Color(red: 0.024, green: 0.043, blue: 0.118), Color(red: 0.102, green: 0.208, blue: 0.380)]
        }
        return LinearGradient(colors: colors, startPoint: .topLeading, endPoint: .bottomTrailing)
    }
}

/// Grouped iOS card that stays crisp in both Light (#FFFFFF on #F2F2F7) and Dark (#1C1C1E with subtle rim on #000000).
struct AppleGroupedCard<Content: View>: View {
    @Environment(\.colorScheme) private var colorScheme
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(spacing: 0) {
            content()
        }
        .background(Color(uiColor: .secondarySystemGroupedBackground))
        .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 20, style: .continuous)
                .strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.09 : 0.0), lineWidth: 0.75)
        )
    }
}

struct AppleCheckCircle: View {
    @Environment(\.colorScheme) private var colorScheme
    let checked: Bool

    var body: some View {
        let accent = BrandColor.accent(for: colorScheme)
        ZStack {
            if checked {
                Circle().fill(accent)
                Image(systemName: "checkmark")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundStyle(colorScheme == .dark ? Color.black : Color.white)
            } else {
                Circle()
                    .strokeBorder(Color(uiColor: .tertiaryLabel), lineWidth: 1.8)
            }
        }
        .frame(width: 24, height: 24)
    }
}
