import Foundation

struct AppUpdateInfo: Equatable {
  let latestVersion: String
  let downloadUrl: String
  let releasePageUrl: String
  let releaseNotes: String
}

enum UpdateCheckStatus: Equatable {
  case idle
  case checking
  case available(AppUpdateInfo)
  case upToDate
}

private struct GitHubReleaseResponse: Decodable {
  let tag_name: String?
  let html_url: String?
  let body: String?
  let assets: [GitHubAsset]?
}

private struct GitHubAsset: Decodable {
  let name: String?
  let browser_download_url: String?
}

enum UpdateChecker {
  private static let latestReleaseUrl = URL(string: "https://api.github.com/repos/ilja0/Journal/releases/latest")!

  static func checkForUpdate(currentVersion: String) async -> AppUpdateInfo? {
    var request = URLRequest(url: latestReleaseUrl)
    request.timeoutInterval = 6
    request.setValue("application/vnd.github+json", forHTTPHeaderField: "Accept")
    request.setValue("Journal-iOS", forHTTPHeaderField: "User-Agent")

    do {
      let (data, response) = try await URLSession.shared.data(for: request)
      guard let http = response as? HTTPURLResponse, http.statusCode == 200 else { return nil }
      let release = try JSONDecoder().decode(GitHubReleaseResponse.self, from: data)
      guard let tag = release.tag_name, !tag.isEmpty else { return nil }
      guard isNewerVersion(latest: tag, current: currentVersion) else { return nil }

      let ipaAsset = release.assets?.first { ($0.name ?? "").lowercased().hasSuffix(".ipa") }
      let htmlUrl = release.html_url ?? "https://github.com/ilja0/Journal/releases/latest"
      return AppUpdateInfo(
        latestVersion: tag,
        downloadUrl: ipaAsset?.browser_download_url ?? htmlUrl,
        releasePageUrl: htmlUrl,
        releaseNotes: (release.body ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
      )
    } catch {
      return nil
    }
  }

  static func isNewerVersion(latest: String, current: String) -> Bool {
    let latestParts = parseParts(latest)
    let currentParts = parseParts(current)
    let maxLen = max(latestParts.count, currentParts.count)
    for i in 0..<maxLen {
      let l = i < latestParts.count ? latestParts[i] : 0
      let c = i < currentParts.count ? currentParts[i] : 0
      if l != c { return l > c }
    }
    return false
  }

  private static func parseParts(_ version: String) -> [Int] {
    var clean = version.trimmingCharacters(in: .whitespacesAndNewlines)
    if clean.hasPrefix("v") || clean.hasPrefix("V") {
      clean.removeFirst()
    }
    if let dash = clean.firstIndex(of: "-") {
      clean = String(clean[..<dash])
    }
    return clean.split(separator: ".").map { part in
      Int(part.filter(\.isNumber)) ?? 0
    }
  }
}
