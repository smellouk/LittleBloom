import CryptoKit
import Foundation
import Security

/// Today's summary as the app hands it to the widget process. The file in the App Group container is
/// AES-GCM encrypted. Its random key lives only in the Keychain, shared through the same App Group.
struct DaySnapshot: Codable, Equatable {
    let baby: String
    let babyName: String?
    let day: String
    let feeds: Int
    let diapers: Int
    let minutes: Int
    let lastFeed: Date?
    let lastFeedSide: String?
    let timer: Timer?
    let light: Cover
    let dark: Cover
    /// Missing in files from before the setting existed.
    let animations: Bool?

    /// The running or paused feed or sleep. `start` excludes pauses.
    struct Timer: Codable, Equatable {
        let session: String
        let sleeping: Bool
        let side: String?
        let paused: Bool
        let start: Date
        let accumulatedSeconds: Int
    }

    /// The picture behind the widget (WidgetCover.kt) and the colour it fades into.
    struct Cover: Codable, Hashable, Sendable {
        let art: String
        let rgb: Int
    }

    var isToday: Bool {
        let today = Calendar(identifier: .gregorian).dateComponents([.year, .month, .day], from: Date())
        return day == String(format: "%04d-%02d-%02d", today.year ?? 0, today.month ?? 0, today.day ?? 0)
    }

    static func read() -> DaySnapshot? {
        guard let group = AppGroup.current, let key = SnapshotKey.read(group: group.id),
              let data = try? Data(contentsOf: group.file),
              let box = try? AES.GCM.SealedBox(combined: data),
              let plain = try? AES.GCM.open(box, using: key) else { return nil }
        return try? JSONDecoder().decode(Self.self, from: plain)
    }

#if LITTLEBLOOM_APP
    /// Replaces the stored snapshot, or removes it when there is nothing to show.
    static func write(_ snapshot: DaySnapshot?) throws {
        guard let group = AppGroup.current else { return }
        guard let snapshot else {
            if FileManager.default.fileExists(atPath: group.file.path) {
                try FileManager.default.removeItem(at: group.file)
            }
            return
        }
        guard let key = SnapshotKey.readOrCreate(group: group.id),
              let sealed = try AES.GCM.seal(JSONEncoder().encode(snapshot), using: key).combined else { return }
        // The database uses the same protection class, so a timer started from a locked phone updates both.
        try sealed.write(to: group.file, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
        var file = group.file
        var metadata = URLResourceValues()
        metadata.isExcludedFromBackup = true
        try file.setResourceValues(metadata)
    }
#endif
}

private struct AppGroup {
    let id: String
    let container: URL
    var file: URL { container.appendingPathComponent("day-summary.bin") }

    /// AltStore renames App Groups while re-signing and lists the new names in the Info.plist.
    static var current: AppGroup? {
        let id = "group.io.github.smellouk.littlebloom"
        let renamed = Bundle.main.object(forInfoDictionaryKey: "ALTAppGroups") as? [String] ?? []
        for group in renamed.filter({ $0.hasPrefix(id) }) + [id] {
            if let container = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group) {
                return AppGroup(id: group, container: container)
            }
        }
        return nil
    }
}

/// An App Group also works as a Keychain access group, so no further entitlement is needed.
private enum SnapshotKey {
    private static func query(_ group: String) -> [CFString: Any] {
        [
            kSecClass: kSecClassGenericPassword,
            kSecAttrService: "io.github.smellouk.littlebloom.widget",
            kSecAttrAccount: "day-summary",
            kSecAttrAccessGroup: group,
        ]
    }

    static func read(group: String) -> SymmetricKey? {
        var search = query(group)
        search[kSecReturnData] = true
        search[kSecMatchLimit] = kSecMatchLimitOne
        var result: CFTypeRef?
        guard SecItemCopyMatching(search as CFDictionary, &result) == errSecSuccess,
              let data = result as? Data else { return nil }
        return SymmetricKey(data: data)
    }

#if LITTLEBLOOM_APP
    static func readOrCreate(group: String) -> SymmetricKey? {
        if let key = read(group: group) { return key }
        let key = SymmetricKey(size: .bits256)
        var item = query(group)
        item[kSecValueData] = key.withUnsafeBytes { Data($0) }
        item[kSecAttrAccessible] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        return SecItemAdd(item as CFDictionary, nil) == errSecSuccess ? key : nil
    }
#endif
}
