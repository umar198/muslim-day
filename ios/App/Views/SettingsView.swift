import SwiftUI
import UIKit
import UniformTypeIdentifiers
import MuslimPlannerCore

struct BackupFileDocument: FileDocument {
    static var readableContentTypes: [UTType] { [.json] }
    var data: Data

    init(data: Data) { self.data = data }

    init(configuration: ReadConfiguration) throws {
        self.data = configuration.file.regularFileContents ?? Data()
    }

    func fileWrapper(configuration: WriteConfiguration) throws -> FileWrapper {
        FileWrapper(regularFileWithContents: data)
    }
}

struct SettingsView: View {
    @EnvironmentObject private var store: PlannerStore
    @EnvironmentObject private var player: RecitationAudioPlayer
    @Environment(\.colorScheme) private var colorScheme

    @State private var exportDocument: BackupFileDocument?
    @State private var showExporter = false
    @State private var showImporter = false
    @State private var supportCopied = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("ПАРАМЕТРЫ")
                            .font(.caption.weight(.medium))
                            .foregroundStyle(.secondary)
                        Text("Настройки")
                            .font(.system(size: 34, weight: .bold))
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 8)

                    groupHeader("Оформление")
                    AppleGroupedCard {
                        VStack(alignment: .leading, spacing: 12) {
                            HStack(spacing: 14) {
                                iconBadge("paintpalette.fill", color: .blue)
                                Text("Тема интерфейса")
                                    .font(.body)
                                    .foregroundStyle(.primary)
                            }
                            Picker("Тема", selection: Binding(
                                get: { store.theme },
                                set: { store.selectTheme($0) }
                            )) {
                                ForEach(ThemePreference.allCases, id: \.self) { pref in
                                    Text(pref.titleRu).tag(pref)
                                }
                            }
                            .pickerStyle(.segmented)
                        }
                        .padding(16)
                    }
                    .padding(.horizontal, 16)

                    groupHeader("Намаз и уведомления")
                    AppleGroupedCard {
                        Toggle(isOn: Binding(
                            get: { store.notificationsEnabled },
                            set: { store.setNotifications($0) }
                        )) {
                            HStack(spacing: 14) {
                                iconBadge("bell.badge.fill", color: .orange)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text("Напоминания о намазах")
                                        .font(.body)
                                        .foregroundStyle(.primary)
                                    Text("Локальные уведомления (\(store.selectedCity.name))")
                                        .font(.caption)
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }
                        .tint(.green)
                        .padding(16)
                    }
                    .padding(.horizontal, 16)

                    groupHeader("Аудиотека Корана")
                    AppleGroupedCard {
                        infoRow(icon: "mic.fill", color: BrandColor.emerald, title: "Чтец", value: RecitationCatalog.reciterName)
                        Divider().padding(.leading, 60)
                        infoRow(icon: "checkmark.icloud.fill", color: .green, title: "Встроено офлайн", value: "\(RecitationCatalog.all.count) суры · AAC")
                    }
                    .padding(.horizontal, 16)

                    groupHeader("Резервное копирование")
                    AppleGroupedCard {
                        Button {
                            if let data = store.exportBackupData() {
                                exportDocument = BackupFileDocument(data: data)
                                showExporter = true
                            }
                        } label: {
                            infoRow(icon: "icloud.and.arrow.up.fill", color: .indigo, title: "Экспорт копии (SHA-256)", value: "Сохранить", isAction: true)
                        }
                        Divider().padding(.leading, 60)
                        Button {
                            showImporter = true
                        } label: {
                            infoRow(icon: "arrow.counterclockwise.icloud.fill", color: .cyan, title: "Импорт из файла", value: "Выбрать", isAction: true)
                        }
                    }
                    .padding(.horizontal, 16)

                    if let msg = store.backupMessage {
                        Text(msg)
                            .font(.footnote)
                            .foregroundStyle(BrandColor.accent(for: colorScheme))
                            .padding(.horizontal, 24)
                    }

                    groupHeader("Поддержать автора")
                    AppleGroupedCard {
                        Button {
                            UIPasteboard.general.string = "+9969903300537"
                            supportCopied = true
                        } label: {
                            infoRow(
                                icon: "heart.fill",
                                color: BrandColor.gold,
                                title: "Банк Компаньон",
                                value: "+9969903300537",
                                isAction: true
                            )
                        }
                        Divider().padding(.leading, 60)
                        Button {
                            UIPasteboard.general.string = "+9969903300537"
                            supportCopied = true
                        } label: {
                            infoRow(
                                icon: "doc.on.doc.fill",
                                color: BrandColor.emerald,
                                title: "Реквизит перевода",
                                value: supportCopied ? "Скопировано ✓" : "Скопировать",
                                isAction: true
                            )
                        }
                    }
                    .padding(.horizontal, 16)

                    groupHeader("О приложении")
                    AppleGroupedCard {
                        infoRow(icon: "lock.fill", color: .green, title: "Приватность", value: "Без аккаунтов и облака")
                        Divider().padding(.leading, 60)
                        infoRow(icon: "iphone", color: .gray, title: "Платформа", value: "iOS 16+ · v1.0.1")
                    }
                    .padding(.horizontal, 16)

                    Text("Все ваши планы, привычки и отметки намазов хранятся исключительно в памяти iPhone. Все 43 суры Махди аш-Шишани встроены офлайн.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                        .padding(.horizontal, 24)
                }
                .padding(.bottom, player.current == nil ? 32 : 108)
            }
            .background(Color(uiColor: .systemGroupedBackground))
            .toolbar(.hidden, for: .navigationBar)
            .fileExporter(
                isPresented: $showExporter,
                document: exportDocument,
                contentType: .json,
                defaultFilename: "muslim-planner-ios-backup.json"
            ) { _ in }
            .fileImporter(
                isPresented: $showImporter,
                allowedContentTypes: [.json]
            ) { result in
                if case .success(let url) = result,
                   url.startAccessingSecurityScopedResource() {
                    defer { url.stopAccessingSecurityScopedResource() }
                    if let bytes = try? Data(contentsOf: url), bytes.count <= 5 * 1024 * 1024 {
                        store.importBackupData(bytes)
                    }
                }
            }
        }
    }

    private func groupHeader(_ text: String) -> some View {
        Text(text)
            .font(.title3.weight(.semibold))
            .foregroundStyle(.primary)
            .padding(.horizontal, 20)
    }

    private func iconBadge(_ systemName: String, color: Color) -> some View {
        ZStack {
            RoundedRectangle(cornerRadius: 8, style: .continuous)
                .fill(color)
                .frame(width: 30, height: 30)
            Image(systemName: systemName)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(.white)
        }
    }

    private func infoRow(icon: String, color: Color, title: String, value: String, isAction: Bool = false) -> some View {
        HStack(spacing: 14) {
            iconBadge(icon, color: color)
            Text(title)
                .font(.body)
                .foregroundStyle(.primary)
            Spacer()
            Text(value)
                .font(.subheadline)
                .foregroundStyle(isAction ? BrandColor.accent(for: colorScheme) : .secondary)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 13)
    }
}
