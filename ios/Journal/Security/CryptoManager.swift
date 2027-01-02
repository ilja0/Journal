import CryptoKit
import Foundation
import Security

/// Hardware-protected AES-256-GCM encryption backed by the iOS Keychain.
enum CryptoManager {
  private static let service = "com.iljas.journal.keystore"
  private static let account = "journal_master_aes256_gcm_key"

  private static func getOrCreateKey() throws -> SymmetricKey {
    let query: [String: Any] = [
      kSecClass as String: kSecClassGenericPassword,
      kSecAttrService as String: service,
      kSecAttrAccount as String: account,
      kSecReturnData as String: true,
      kSecMatchLimit as String: kSecMatchLimitOne,
    ]

    var item: CFTypeRef?
    let status = SecItemCopyMatching(query as CFDictionary, &item)
    if status == errSecSuccess, let keyData = item as? Data, keyData.count == 32 {
      return SymmetricKey(data: keyData)
    }

    let newKey = SymmetricKey(size: .bits256)
    let keyData = newKey.withUnsafeBytes { Data($0) }

    let addQuery: [String: Any] = [
      kSecClass as String: kSecClassGenericPassword,
      kSecAttrService as String: service,
      kSecAttrAccount as String: account,
      kSecValueData as String: keyData,
      kSecAttrAccessible as String: kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly,
    ]
    SecItemDelete(addQuery as CFDictionary)
    let addStatus = SecItemAdd(addQuery as CFDictionary, nil)
    guard addStatus == errSecSuccess else {
      throw NSError(domain: "CryptoManager", code: Int(addStatus))
    }
    return newKey
  }

  static func encrypt(_ plaintext: Data) throws -> Data {
    let key = try getOrCreateKey()
    let sealedBox = try AES.GCM.seal(plaintext, using: key)
    guard let combined = sealedBox.combined else {
      throw NSError(domain: "CryptoManager", code: -1)
    }
    return combined
  }

  static func decrypt(_ payload: Data) throws -> Data {
    let key = try getOrCreateKey()
    let sealedBox = try AES.GCM.SealedBox(combined: payload)
    return try AES.GCM.open(sealedBox, using: key)
  }
}
