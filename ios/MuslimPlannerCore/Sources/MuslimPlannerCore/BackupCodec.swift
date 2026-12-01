import Foundation

public struct PortableTaskBackup: Codable, Equatable, Sendable {
    public let id: String
    public let title: String
    public let description: String?
    public let plannedDateIso: String
    public let completed: Bool

    public init(id: String, title: String, description: String? = nil, plannedDateIso: String, completed: Bool) {
        self.id = id
        self.title = title
        self.description = description
        self.plannedDateIso = plannedDateIso
        self.completed = completed
    }
}

public struct PortableSnapshot: Codable, Equatable, Sendable {
    public let tasks: [PortableTaskBackup]
    public init(tasks: [PortableTaskBackup]) {
        self.tasks = tasks
    }
}

public enum BackupCodecError: Error, Equatable, Sendable {
    case emptyDocument
    case invalidStructure
    case unsupportedFormat
    case checksumMismatch

    public var userMessage: String {
        switch self {
        case .emptyDocument: return "Файл резервной копии пуст."
        case .invalidStructure: return "Файл резервной копии имеет неверную структуру."
        case .unsupportedFormat: return "Этот файл не является резервной копией Muslim Daily Planner."
        case .checksumMismatch: return "Проверка целостности SHA-256 не пройдена."
        }
    }
}

/// Portable SHA-256 verified backup envelope compatible between iOS and Android.
public enum PortableBackupCodec {
    public static let formatId = "muslim-daily-planner-backup"
    public static let checksumAlgorithm = "SHA-256"

    private struct Envelope: Codable {
        let format: String
        let envelopeVersion: Int
        let createdAtUtc: String
        let checksumAlgorithm: String
        let snapshot: PortableSnapshot
        let checksum: String
    }

    private struct Material: Codable {
        let format: String
        let envelopeVersion: Int
        let createdAtUtc: String
        let checksumAlgorithm: String
        let snapshot: PortableSnapshot
    }

    public static func export(snapshot: PortableSnapshot, now: Date = Date()) throws -> Data {
        let iso = ISO8601DateFormatter()
        iso.formatOptions = [.withInternetDateTime]
        let created = iso.string(from: now)
        let material = Material(
            format: formatId,
            envelopeVersion: 1,
            createdAtUtc: created,
            checksumAlgorithm: checksumAlgorithm,
            snapshot: snapshot
        )
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.sortedKeys]
        let materialBytes = try encoder.encode(material)
        let digest = PureSHA256.hexDigest(Array(materialBytes))
        let envelope = Envelope(
            format: formatId,
            envelopeVersion: 1,
            createdAtUtc: created,
            checksumAlgorithm: checksumAlgorithm,
            snapshot: snapshot,
            checksum: digest
        )
        return try encoder.encode(envelope)
    }

    public static func decode(_ data: Data) throws -> PortableSnapshot {
        guard !data.isEmpty else { throw BackupCodecError.emptyDocument }
        guard data.count <= 5 * 1024 * 1024 else { throw BackupCodecError.invalidStructure }
        let decoder = JSONDecoder()
        guard let env = try? decoder.decode(Envelope.self, from: data) else {
            throw BackupCodecError.invalidStructure
        }
        guard env.format == formatId, env.envelopeVersion == 1, env.checksumAlgorithm == checksumAlgorithm else {
            throw BackupCodecError.unsupportedFormat
        }
        let material = Material(
            format: env.format,
            envelopeVersion: env.envelopeVersion,
            createdAtUtc: env.createdAtUtc,
            checksumAlgorithm: env.checksumAlgorithm,
            snapshot: env.snapshot
        )
        let encoder = JSONEncoder()
        encoder.outputFormatting = [.sortedKeys]
        let materialBytes = try encoder.encode(material)
        let expected = PureSHA256.hexDigest(Array(materialBytes))
        guard expected.lowercased() == env.checksum.lowercased() else {
            throw BackupCodecError.checksumMismatch
        }
        return env.snapshot
    }
}

/// Dependency-free FIPS 180-4 SHA-256 so tests run identically on Windows, Linux, macOS, and iOS.
enum PureSHA256 {
    private static let k: [UInt32] = [
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
        0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
        0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2,
    ]

    static func hexDigest(_ message: [UInt8]) -> String {
        var h: [UInt32] = [
            0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
            0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19,
        ]
        let bitLen = UInt64(message.count) * 8
        var padded = message + [0x80]
        while (padded.count % 64) != 56 { padded.append(0) }
        for shift in stride(from: 56, through: 0, by: -8) {
            padded.append(UInt8((bitLen >> UInt64(shift)) & 0xff))
        }

        for chunkStart in stride(from: 0, to: padded.count, by: 64) {
            var w = [UInt32](repeating: 0, count: 64)
            for i in 0..<16 {
                let j = chunkStart + i * 4
                w[i] = (UInt32(padded[j]) << 24) | (UInt32(padded[j + 1]) << 16) | (UInt32(padded[j + 2]) << 8) | UInt32(padded[j + 3])
            }
            for i in 16..<64 {
                let s0 = rotr(w[i - 15], 7) ^ rotr(w[i - 15], 18) ^ (w[i - 15] >> 3)
                let s1 = rotr(w[i - 2], 17) ^ rotr(w[i - 2], 19) ^ (w[i - 2] >> 10)
                w[i] = w[i - 16] &+ s0 &+ w[i - 7] &+ s1
            }
            var a = h[0], b = h[1], c = h[2], d = h[3], e = h[4], f = h[5], g = h[6], hh = h[7]
            for i in 0..<64 {
                let s1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25)
                let ch = (e & f) ^ ((~e) & g)
                let temp1 = hh &+ s1 &+ ch &+ k[i] &+ w[i]
                let s0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22)
                let maj = (a & b) ^ (a & c) ^ (b & c)
                let temp2 = s0 &+ maj
                hh = g; g = f; f = e; e = d &+ temp1
                d = c; c = b; b = a; a = temp1 &+ temp2
            }
            h[0] = h[0] &+ a; h[1] = h[1] &+ b; h[2] = h[2] &+ c; h[3] = h[3] &+ d
            h[4] = h[4] &+ e; h[5] = h[5] &+ f; h[6] = h[6] &+ g; h[7] = h[7] &+ hh
        }
        return h.map { String(format: "%08x", $0) }.joined()
    }

    private static func rotr(_ x: UInt32, _ n: UInt32) -> UInt32 {
        (x >> n) | (x << (32 - n))
    }
}
