import Foundation
import XCTest
@testable import MuslimPlannerCore

final class MuslimPlannerCoreTests: XCTestCase {
    func testRecitationCatalogHas30ShortSurahsAndAllUnder20Min() {
        XCTAssertEqual(RecitationCatalog.shortSurahs.count, 30)
        XCTAssertEqual(RecitationCatalog.extendedUnderTwentyMin.count, 13)
        XCTAssertEqual(RecitationCatalog.all.count, 43)
        let uniqueNumbers = Set(RecitationCatalog.all.map(\.surahNumber))
        XCTAssertEqual(uniqueNumbers.count, RecitationCatalog.all.count)
        XCTAssertTrue(RecitationCatalog.all.allSatisfy { $0.durationSeconds > 0 && $0.durationSeconds <= RecitationCatalog.maxDurationSeconds })
        XCTAssertTrue(RecitationCatalog.all.allSatisfy { $0.bundleFileExtension == "m4a" })
    }

    func testPrayerScheduleOrdersFivePrayersChronologically() {
        let bishkek = CityPreset.all.first { $0.name == "Бишкек" }!
        guard let prayers = PrayerCalculator.calculate(year: 2026, month: 11, day: 26, city: bishkek, asrRule: .hanafi) else {
            XCTFail("Expected non-nil prayer schedule")
            return
        }
        XCTAssertEqual(prayers.map(\.type), [.fajr, .dhuhr, .asr, .maghrib, .isha])
        for i in 0..<(prayers.count - 1) {
            XCTAssertLessThan(prayers[i].scheduledAt, prayers[i + 1].scheduledAt)
        }
    }

    func testHanafiAsrIsLaterThanShafiAsr() {
        let osh = CityPreset.all.first { $0.name == "Ош" }!
        let hanafi = PrayerCalculator.calculate(year: 2026, month: 11, day: 26, city: osh, asrRule: .hanafi)!
        let shafi = PrayerCalculator.calculate(year: 2026, month: 11, day: 26, city: osh, asrRule: .shafi)!
        XCTAssertGreaterThan(hanafi[2].scheduledAt, shafi[2].scheduledAt)
    }

    func testBackupCodecRoundtripAndTamperRejection() throws {
        let snapshot = PortableSnapshot(tasks: [
            PortableTaskBackup(id: "1", title: "Утренний азкар", plannedDateIso: "2026-11-26", completed: true),
        ])
        let bytes = try PortableBackupCodec.export(snapshot: snapshot)
        let restored = try PortableBackupCodec.decode(bytes)
        XCTAssertEqual(restored, snapshot)

        var tampered = String(data: bytes, encoding: .utf8)!
        tampered = tampered.replacingOccurrences(of: "Утренний азкар", with: "Подмена")
        XCTAssertThrowsError(try PortableBackupCodec.decode(Data(tampered.utf8))) { error in
            XCTAssertEqual(error as? BackupCodecError, .checksumMismatch)
        }
    }
}
