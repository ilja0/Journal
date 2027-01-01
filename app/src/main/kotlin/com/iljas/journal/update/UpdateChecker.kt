package com.iljas.journal.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
  val latestVersion: String,
  val downloadUrl: String,
  val releasePageUrl: String,
  val releaseNotes: String,
)

@Serializable
private data class GitHubReleaseResponse(
  @SerialName("tag_name") val tagName: String = "",
  @SerialName("html_url") val htmlUrl: String = "",
  @SerialName("body") val body: String = "",
  @SerialName("assets") val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
private data class GitHubAsset(
  @SerialName("name") val name: String = "",
  @SerialName("browser_download_url") val browserDownloadUrl: String = "",
)

object UpdateChecker {

  private const val LATEST_RELEASE_API = "https://api.github.com/repos/ilja0/Journal/releases/latest"

  private val json = Json { ignoreUnknownKeys = true }

  suspend fun checkForUpdate(currentVersion: String): AppUpdateInfo? = withContext(Dispatchers.IO) {
    runCatching {
      val connection = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 6_000
        readTimeout = 6_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Journal-Android")
      }
      try {
        if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val release = json.decodeFromString<GitHubReleaseResponse>(body)
        if (release.tagName.isBlank()) return@withContext null
        if (!isNewerVersion(release.tagName, currentVersion)) return@withContext null

        val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
        AppUpdateInfo(
          latestVersion = release.tagName,
          downloadUrl = apkAsset?.browserDownloadUrl?.takeIf { it.isNotBlank() } ?: release.htmlUrl,
          releasePageUrl = release.htmlUrl,
          releaseNotes = release.body.trim(),
        )
      } finally {
        connection.disconnect()
      }
    }.getOrNull()
  }

  /**
   * Compares semantic versions like "v1.2.0" vs "1.1.0".
   * Returns true strictly when [latest] is higher than [current].
   */
  fun isNewerVersion(latest: String, current: String): Boolean {
    val latestParts = parseVersionParts(latest)
    val currentParts = parseVersionParts(current)
    val maxLen = maxOf(latestParts.size, currentParts.size)
    for (i in 0 until maxLen) {
      val l = latestParts.getOrElse(i) { 0 }
      val c = currentParts.getOrElse(i) { 0 }
      if (l != c) return l > c
    }
    return false
  }

  private fun parseVersionParts(version: String): List<Int> =
    version.trim()
      .removePrefix("v")
      .removePrefix("V")
      .substringBefore("-")
      .split(".")
      .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
}
