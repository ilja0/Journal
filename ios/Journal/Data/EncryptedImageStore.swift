import Foundation
import UIKit

/// Stores user photos normalized for orientation, compressed, and encrypted with AES-256-GCM.
final class EncryptedImageStore {
  static let shared = EncryptedImageStore()

  private let imagesDir: URL
  private let cache = NSCache<NSString, UIImage>()

  private init() {
    let appSupport = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask).first!
    let dir = appSupport.appendingPathComponent("enc_images", isDirectory: true)
    try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
    var mutableDir = dir
    var values = URLResourceValues()
    values.isExcludedFromBackup = true
    try? mutableDir.setResourceValues(values)
    self.imagesDir = dir
  }

  func saveEncryptedImage(data rawData: Data) async -> String? {
    await Task.detached(priority: .userInitiated) { [imagesDir, cache] () -> String? in
      guard let image = UIImage(data: rawData) else { return nil }
      let normalized = Self.resizeAndNormalize(image, maxDimension: 1600)
      guard let jpeg = normalized.jpegData(compressionQuality: 0.86) else { return nil }
      guard let encrypted = try? CryptoManager.encrypt(jpeg) else { return nil }

      let id = UUID().uuidString
      let url = imagesDir.appendingPathComponent("\(id).enc")
      do {
        try encrypted.write(to: url, options: [.atomic, .completeFileProtection])
        cache.setObject(normalized, forKey: id as NSString)
        return id
      } catch {
        return nil
      }
    }.value
  }

  func loadDecryptedImage(id: String) async -> UIImage? {
    if let cached = cache.object(forKey: id as NSString) {
      return cached
    }
    return await Task.detached(priority: .userInitiated) { [imagesDir, cache] () -> UIImage? in
      let url = imagesDir.appendingPathComponent("\(id).enc")
      guard let payload = try? Data(contentsOf: url),
            let decrypted = try? CryptoManager.decrypt(payload),
            let image = UIImage(data: decrypted) else {
        return nil
      }
      cache.setObject(image, forKey: id as NSString)
      return image
    }.value
  }

  func deleteImage(id: String) {
    cache.removeObject(forKey: id as NSString)
    let url = imagesDir.appendingPathComponent("\(id).enc")
    try? FileManager.default.removeItem(at: url)
  }

  /// Renders UIImage upright (resolving EXIF orientation) and scales down if larger than maxDimension.
  private static func resizeAndNormalize(_ image: UIImage, maxDimension: CGFloat) -> UIImage {
    let longest = max(image.size.width, image.size.height)
    let scale = longest > maxDimension ? (maxDimension / longest) : 1.0
    let targetSize = CGSize(
      width: max(1, (image.size.width * scale).rounded()),
      height: max(1, (image.size.height * scale).rounded())
    )
    let format = UIGraphicsImageRendererFormat()
    format.scale = 1.0
    let renderer = UIGraphicsImageRenderer(size: targetSize, format: format)
    return renderer.image { _ in
      image.draw(in: CGRect(origin: .zero, size: targetSize))
    }
  }
}
