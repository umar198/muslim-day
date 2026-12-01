import Foundation
import UserNotifications
import MuslimPlannerCore

enum PrayerNotificationManager {
    static func requestPermission() async -> Bool {
        let center = UNUserNotificationCenter.current()
        return (try? await center.requestAuthorization(options: [.alert, .sound, .badge])) ?? false
    }

    static func schedule(cityName: String, prayers: [CalculatedPrayer]) {
        let center = UNUserNotificationCenter.current()
        center.removeAllPendingNotificationRequests()
        let cal = Calendar(identifier: .gregorian)

        for (index, item) in prayers.prefix(10).enumerated() {
            let content = UNMutableNotificationContent()
            content.title = "Время намаза: \(item.type.titleRu)"
            content.body = "Наступило время молитвы (\(cityName))"
            content.sound = .default

            let comps = cal.dateComponents([.year, .month, .day, .hour, .minute, .second], from: item.scheduledAt)
            let trigger = UNCalendarNotificationTrigger(dateMatching: comps, repeats: false)
            let req = UNNotificationRequest(identifier: "prayer-\(index)", content: content, trigger: trigger)
            center.add(req)
        }
    }

    static func cancelAll() {
        UNUserNotificationCenter.current().removeAllPendingNotificationRequests()
    }
}
