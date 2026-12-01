import SwiftUI
import MuslimPlannerCore

private let habitPresets: [(String, String)] = [
    ("Чтение Корана · 15 минут", "Ежедневная связь с Книгой Аллаха"),
    ("Утренний и вечерний зикр", "После Фаджра и Асра"),
    ("Духа-намаз", "2–4 ракаата утром"),
    ("Истигфар 100 раз", "Очищение сердца в течение дня"),
]

struct HabitsView: View {
    @EnvironmentObject private var store: PlannerStore
    @EnvironmentObject private var player: RecitationAudioPlayer
    @Environment(\.colorScheme) private var colorScheme

    @State private var showAdd = false
    @State private var draftTitle = ""
    @State private var draftSubtitle = ""

    var body: some View {
        let completedCount = store.habits.filter { store.isHabitCompletedToday($0) }.count
        let totalCount = store.habits.count
        let ratio = totalCount > 0 ? Double(completedCount) / Double(totalCount) : 0
        let accent = BrandColor.accent(for: colorScheme)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("ПОСТОЯНСТВО")
                                .font(.caption.weight(.medium))
                                .foregroundStyle(.secondary)
                            Text("Привычки")
                                .font(.system(size: 34, weight: .bold))
                        }
                        Spacer()
                        Button {
                            draftTitle = ""
                            draftSubtitle = ""
                            showAdd = true
                        } label: {
                            Image(systemName: "plus")
                                .font(.headline.weight(.bold))
                                .foregroundStyle(colorScheme == .dark ? Color.black : Color.white)
                                .frame(width: 38, height: 38)
                                .background(accent)
                                .clipShape(Circle())
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)

                    HStack(spacing: 18) {
                        ZStack {
                            Circle()
                                .stroke(Color.white.opacity(0.16), lineWidth: 7)
                            Circle()
                                .trim(from: 0, to: ratio)
                                .stroke(BrandColor.emeraldBright, style: StrokeStyle(lineWidth: 7, lineCap: .round))
                                .rotationEffect(.degrees(-90))
                            Text("\(Int(ratio * 100))%")
                                .font(.subheadline.weight(.semibold))
                                .foregroundStyle(.white)
                        }
                        .frame(width: 68, height: 68)

                        VStack(alignment: .leading, spacing: 4) {
                            Text("Ритм сегодняшнего дня")
                                .font(.title3.weight(.semibold))
                                .foregroundStyle(.white)
                            Text(totalCount == 0 ? "Добавьте благие привычки одним нажатием" : "Выполнено \(completedCount) из \(totalCount) привычек")
                                .font(.subheadline)
                                .foregroundStyle(.white.opacity(0.78))
                        }
                        Spacer()
                    }
                    .padding(22)
                    .background(
                        LinearGradient(
                            colors: [BrandColor.night, Color(red: 0.055, green: 0.35, blue: 0.25)],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                    )
                    .clipShape(RoundedRectangle(cornerRadius: 26, style: .continuous))
                    .overlay(
                        RoundedRectangle(cornerRadius: 26, style: .continuous)
                            .strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.14 : 0.0), lineWidth: 0.8)
                    )
                    .padding(.horizontal, 16)

                    Text("Рекомендуемые")
                        .font(.title3.weight(.semibold))
                        .padding(.horizontal, 20)

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(habitPresets, id: \.0) { preset in
                                Button {
                                    store.addHabit(title: preset.0, subtitle: preset.1)
                                } label: {
                                    Text("+ \(preset.0)")
                                        .font(.footnote.weight(.medium))
                                        .foregroundStyle(accent)
                                        .padding(.horizontal, 14)
                                        .padding(.vertical, 9)
                                        .background(Color(uiColor: .secondarySystemGroupedBackground))
                                        .clipShape(Capsule())
                                        .overlay(
                                            Capsule().strokeBorder(Color.white.opacity(colorScheme == .dark ? 0.10 : 0.0), lineWidth: 0.75)
                                        )
                                }
                            }
                        }
                        .padding(.horizontal, 16)
                    }

                    Text("Ежедневный трекер")
                        .font(.title3.weight(.semibold))
                        .padding(.horizontal, 20)

                    AppleGroupedCard {
                        if store.habits.isEmpty {
                            VStack(spacing: 6) {
                                Text("Малые дела, совершаемые постоянно")
                                    .font(.headline)
                                    .foregroundStyle(.primary)
                                Text("Выберите готовую привычку выше или создайте свою")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            .padding(24)
                            .frame(maxWidth: .infinity)
                            .contentShape(Rectangle())
                            .onTapGesture { showAdd = true }
                        } else {
                            ForEach(Array(store.habits.enumerated()), id: \.element.id) { index, habit in
                                let done = store.isHabitCompletedToday(habit)
                                HStack(spacing: 14) {
                                    AppleCheckCircle(checked: done)
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(habit.title)
                                            .font(.body.weight(.semibold))
                                            .foregroundStyle(.primary)
                                        if let sub = habit.subtitle {
                                            Text(sub)
                                                .font(.caption)
                                                .foregroundStyle(.secondary)
                                        }
                                    }
                                    Spacer()
                                    Button {
                                        store.deleteHabit(habit)
                                    } label: {
                                        Image(systemName: "archivebox")
                                            .font(.footnote)
                                            .foregroundStyle(.secondary)
                                    }
                                }
                                .padding(.horizontal, 16)
                                .padding(.vertical, 13)
                                .contentShape(Rectangle())
                                .onTapGesture { store.toggleHabit(habit) }

                                if index < store.habits.count - 1 {
                                    Divider().padding(.leading, 54)
                                }
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                }
                .padding(.bottom, player.current == nil ? 32 : 108)
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .toolbar(.hidden, for: .navigationBar)
            .alert("Новая привычка", isPresented: $showAdd) {
                TextField("Название", text: $draftTitle)
                TextField("Описание (необязательно)", text: $draftSubtitle)
                Button("Отмена", role: .cancel) {}
                Button("Сохранить") {
                    store.addHabit(title: draftTitle, subtitle: draftSubtitle)
                }
            }
        }
    }
}
