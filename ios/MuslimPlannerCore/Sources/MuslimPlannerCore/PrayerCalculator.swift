import Foundation

public struct CalculatedPrayer: Equatable, Sendable, Identifiable {
    public var id: PrayerType { type }
    public let type: PrayerType
    public let scheduledAt: Date

    public init(type: PrayerType, scheduledAt: Date) {
        self.type = type
        self.scheduledAt = scheduledAt
    }
}

/// Offline astronomical prayer schedule calculator (Muslim World League: Fajr 18°, Isha 17°; Shafi/Hanafi Asr).
/// Uses standard Jean Meeus solar equations with zero network calls.
public enum PrayerCalculator {
    private static let fajrAngle = 18.0
    private static let ishaAngle = 17.0

    public static func calculate(
        year: Int,
        month: Int,
        day: Int,
        city: CityPreset,
        asrRule: PrayerAsrRule
    ) -> [CalculatedPrayer]? {
        guard city.latitude >= -90, city.latitude <= 90,
              city.longitude >= -180, city.longitude <= 180 else {
            return nil
        }
        let tz = TimeZone(identifier: city.timeZoneId) ?? .current
        var cal = Calendar(identifier: .gregorian)
        cal.timeZone = tz
        guard let startOfDay = cal.date(from: DateComponents(timeZone: tz, year: year, month: month, day: day, hour: 0, minute: 0, second: 0)) else {
            return nil
        }

        let tzHours = Double(tz.secondsFromGMT(for: startOfDay)) / 3600.0
        let jd = julianDay(year: year, month: month, day: day) - city.longitude / (15.0 * 24.0)
        let (decl, eqTime) = sunPosition(jd: jd + 0.5)

        let noonHours = 12.0 + tzHours - (city.longitude / 15.0) - eqTime
        guard let fajrDiff = hourAngleHours(angleBelowHorizon: fajrAngle, latitude: city.latitude, declination: decl),
              let ishaDiff = hourAngleHours(angleBelowHorizon: ishaAngle, latitude: city.latitude, declination: decl),
              let asrDiff = asrHourAngleHours(shadowFactor: asrRule.shadowFactor, latitude: city.latitude, declination: decl),
              let maghribDiff = hourAngleHours(angleBelowHorizon: 0.833, latitude: city.latitude, declination: decl) else {
            return nil
        }

        let fajrH = noonHours - fajrDiff
        let dhuhrH = noonHours + (1.0 / 60.0) // 1-minute post-zenith safety margin
        let asrH = noonHours + asrDiff
        let maghribH = noonHours + maghribDiff
        let ishaH = noonHours + ishaDiff

        func makeDate(_ hours: Double) -> Date {
            startOfDay.addingTimeInterval((hours * 3600.0).rounded())
        }

        return [
            CalculatedPrayer(type: .fajr, scheduledAt: makeDate(fajrH)),
            CalculatedPrayer(type: .dhuhr, scheduledAt: makeDate(dhuhrH)),
            CalculatedPrayer(type: .asr, scheduledAt: makeDate(asrH)),
            CalculatedPrayer(type: .maghrib, scheduledAt: makeDate(maghribH)),
            CalculatedPrayer(type: .isha, scheduledAt: makeDate(ishaH)),
        ]
    }

    private static func julianDay(year: Int, month: Int, day: Int) -> Double {
        var y = year
        var m = month
        if m <= 2 {
            y -= 1
            m += 12
        }
        let a = floor(Double(y) / 100.0)
        let b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * Double(y + 4716)) + floor(30.6001 * Double(m + 1)) + Double(day) + b - 1524.5
    }

    private static func sunPosition(jd: Double) -> (declination: Double, equationOfTimeHours: Double) {
        let d = jd - 2451545.0
        let g = deg2rad(wrapDegrees(357.529 + 0.98560028 * d))
        let q = wrapDegrees(280.459 + 0.98564736 * d)
        let l = deg2rad(wrapDegrees(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
        let e = deg2rad(23.439 - 0.00000036 * d)
        let ra = rad2deg(atan2(cos(e) * sin(l), cos(l))) / 15.0
        let raWrapped = (ra < 0) ? ra + 24.0 : ra
        let decl = rad2deg(asin(sin(e) * sin(l)))
        var eq = q / 15.0 - raWrapped
        if eq > 12.0 { eq -= 24.0 }
        if eq < -12.0 { eq += 24.0 }
        return (decl, eq)
    }

    private static func hourAngleHours(angleBelowHorizon: Double, latitude: Double, declination: Double) -> Double? {
        let latR = deg2rad(latitude)
        let decR = deg2rad(declination)
        let altR = deg2rad(-angleBelowHorizon)
        let cosH = (sin(altR) - sin(latR) * sin(decR)) / (cos(latR) * cos(decR))
        guard cosH >= -1.0, cosH <= 1.0 else { return nil }
        return rad2deg(acos(cosH)) / 15.0
    }

    private static func asrHourAngleHours(shadowFactor: Double, latitude: Double, declination: Double) -> Double? {
        let diff = abs(latitude - declination)
        let altitudeRad = atan(1.0 / (shadowFactor + tan(deg2rad(diff))))
        let latR = deg2rad(latitude)
        let decR = deg2rad(declination)
        let cosH = (sin(altitudeRad) - sin(latR) * sin(decR)) / (cos(latR) * cos(decR))
        guard cosH >= -1.0, cosH <= 1.0 else { return nil }
        return rad2deg(acos(cosH)) / 15.0
    }

    private static func wrapDegrees(_ deg: Double) -> Double {
        var x = deg.truncatingRemainder(dividingBy: 360.0)
        if x < 0 { x += 360.0 }
        return x
    }

    private static func deg2rad(_ d: Double) -> Double { d * .pi / 180.0 }
    private static func rad2deg(_ r: Double) -> Double { r * 180.0 / .pi }
}
