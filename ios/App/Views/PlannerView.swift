import SwiftUI
import MuslimPlannerCore

private let quickTaskTemplates = [
    "Утренний и вечерний азкар",
    "Прослушать 3 короткие суры",
    "Чтение суры Аль-Мульк перед сном",
    "Позвонить родителям",
    "Садака дня",
]

struct PlannerView: View {
    @EnvironmentObject private var store: PlannerStore
    @EnvironmentObject private var player: RecitationAudioPlayer
    @Environment(\.colorScheme) private var colorScheme

    @State private var showEditor = false
    @State private var editingTask: PlannerTaskItem?
    @State private var draftTitle = ""
    @State private var draftNotes = ""

    var body: some View {
        let dayTasks = store.tasks(for: store.selectedPlannerDate)
        let accent = BrandColor.accent(for: colorScheme)

        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    HStack {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("ЕЖЕДНЕВНИК")
                                .font(.caption.weight(.medium))
                                .foregroundStyle(.secondary)
                            Text("Планы")
                                .font(.system(size: 34, weight: .bold))
                        }
                        Spacer()
                        Button {
                            openNewTask()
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

                    AppleGroupedCard {
                        HStack {
                            Button {
                                store.selectedPlannerDate = store.selectedPlannerDate.addingTimeInterval(-86_400)
                            } label: {
                                Image(systemName: "chevron.left")
                                    .foregroundStyle(.primary)
                                    .frame(width: 36, height: 36)
                            }
                            Spacer()
                            VStack(spacing: 2) {
                                Text(formattedDate(store.selectedPlannerDate))
                                    .font(.headline)
                                    .foregroundStyle(.primary)
                                if store.isoDate(store.selectedPlannerDate) == store.isoDate(Date()) {
                                    Text("Сегодня")
                                        .font(.caption2.weight(.semibold))
                                        .foregroundStyle(accent)
                                }
                            }
                            Spacer()
                            Button {
                                store.selectedPlannerDate = store.selectedPlannerDate.addingTimeInterval(86_400)
                            } label: {
                                Image(systemName: "chevron.right")
                                    .foregroundStyle(.primary)
                                    .frame(width: 36, height: 36)
                            }
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 10)
                    }
                    .padding(.horizontal, 16)

                    Text("Быстрое добавление")
                        .font(.title3.weight(.semibold))
                        .padding(.horizontal, 20)

                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(quickTaskTemplates, id: \.self) { template in
                                Button {
                                    store.addTask(title: template, date: store.selectedPlannerDate)
                                } label: {
                                    Text("+ \(template)")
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

                    HStack {
                        Text("Задачи")
                            .font(.title3.weight(.semibold))
                        Spacer()
                        if !dayTasks.isEmpty {
                            Text("\(dayTasks.filter(\.isCompleted).count) из \(dayTasks.count)")
                                .font(.subheadline)
                                .foregroundStyle(.secondary)
                        }
                    }
                    .padding(.horizontal, 20)

                    AppleGroupedCard {
                        if dayTasks.isEmpty {
                            VStack(spacing: 6) {
                                Text("Список на этот день чист")
                                    .font(.headline)
                                    .foregroundStyle(.primary)
                                Text("Нажмите +, чтобы добавить задачу между намазами")
                                    .font(.caption)
                                    .foregroundStyle(.secondary)
                            }
                            .padding(24)
                            .frame(maxWidth: .infinity)
                            .contentShape(Rectangle())
                            .onTapGesture { openNewTask() }
                        } else {
                            ForEach(Array(dayTasks.enumerated()), id: \.element.id) { index, task in
                                HStack(spacing: 12) {
                                    Button {
                                        store.toggleTask(task)
                                    } label: {
                                        AppleCheckCircle(checked: task.isCompleted)
                                    }
                                    .buttonStyle(.plain)

                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(task.title)
                                            .font(.body)
                                            .foregroundStyle(task.isCompleted ? .secondary : .primary)
                                            .strikethrough(task.isCompleted)
                                        if let notes = task.notes {
                                            Text(notes)
                                                .font(.caption)
                                                .foregroundStyle(.secondary)
                                        }
                                    }
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .contentShape(Rectangle())
                                    .onTapGesture { openEdit(task) }

                                    Button {
                                        openEdit(task)
                                    } label: {
                                        Image(systemName: "pencil")
                                            .font(.footnote.weight(.semibold))
                                            .foregroundStyle(.secondary)
                                            .frame(width: 30, height: 30)
                                            .background(Color(uiColor: .tertiarySystemFill))
                                            .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
                                    }
                                    .buttonStyle(.plain)

                                    Button {
                                        store.deleteTask(task)
                                    } label: {
                                        Image(systemName: "trash")
                                            .font(.footnote.weight(.semibold))
                                            .foregroundStyle(.red)
                                            .frame(width: 30, height: 30)
                                            .background(Color.red.opacity(0.14))
                                            .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
                                    }
                                    .buttonStyle(.plain)
                                }
                                .padding(.horizontal, 16)
                                .padding(.vertical, 12)

                                if index < dayTasks.count - 1 {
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
            .sheet(isPresented: $showEditor) {
                taskEditorSheet
                    .presentationDetents([.height(290)])
                    .presentationDragIndicator(.visible)
            }
        }
    }

    private var taskEditorSheet: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("Название задачи", text: $draftTitle)
                    TextField("Заметка (необязательно)", text: $draftNotes)
                }
                if let existing = editingTask {
                    Section {
                        Button(role: .destructive) {
                            store.deleteTask(existing)
                            showEditor = false
                        } label: {
                            HStack {
                                Spacer()
                                Text("Удалить план")
                                Spacer()
                            }
                        }
                    }
                }
            }
            .navigationTitle(editingTask == nil ? "Новый план" : "Редактировать план")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Отмена") { showEditor = false }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Сохранить") {
                        if let existing = editingTask {
                            store.updateTask(existing, title: draftTitle, notes: draftNotes)
                        } else {
                            store.addTask(title: draftTitle, notes: draftNotes, date: store.selectedPlannerDate)
                        }
                        showEditor = false
                    }
                    .disabled(draftTitle.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
                }
            }
        }
    }

    private func openNewTask() {
        editingTask = nil
        draftTitle = ""
        draftNotes = ""
        showEditor = true
    }

    private func openEdit(_ task: PlannerTaskItem) {
        editingTask = task
        draftTitle = task.title
        draftNotes = task.notes ?? ""
        showEditor = true
    }

    private func formattedDate(_ date: Date) -> String {
        let fmt = DateFormatter()
        fmt.locale = Locale(identifier: "ru_RU")
        fmt.dateFormat = "EEEE, d MMMM"
        return fmt.string(from: date)
    }
}
