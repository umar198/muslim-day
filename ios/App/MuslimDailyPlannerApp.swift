import SwiftUI
import MuslimPlannerCore

@main
struct MuslimDailyPlannerApp: App {
    @StateObject private var store = PlannerStore()
    @StateObject private var player = RecitationAudioPlayer()

    var body: some Scene {
        WindowGroup {
            RootTabView()
                .environmentObject(store)
                .environmentObject(player)
                .preferredColorScheme(store.preferredColorScheme)
        }
    }
}
