package echo.music.iad1tya.echomusic.updater

import echo.music.iad1tya.BuildConfig

/**
 * Where in-app updates come from: the GitHub repo whose releases carry APKs signed with the same
 * key as this build. Android refuses to update an app with an APK signed by anyone else, so
 * pointing this at a repo that publishes differently signed APKs makes every update fail.
 *
 * Set with `-PupdateRepo=owner/name` (default in `app/build.gradle.kts`).
 */
internal object UpdateSource {
  fun latestReleaseApi(repo: String = BuildConfig.UPDATE_REPO) =
    "https://api.github.com/repos/$repo/releases/latest"

  fun releasesApi(repo: String = BuildConfig.UPDATE_REPO) =
    "https://api.github.com/repos/$repo/releases"

  fun changelogUrl(tag: String, repo: String = BuildConfig.UPDATE_REPO) =
    "https://github.com/$repo/releases/download/$tag/changelog.json"

  /** The release page; GitHub redirects it to `.../releases/tag/<latest tag>`, with no API limit. */
  fun latestReleasePage(repo: String = BuildConfig.UPDATE_REPO) =
    "https://github.com/$repo/releases/latest"

  /** The asset `scripts/release-local.sh` builds and `scripts/publish-release.sh` uploads. */
  const val APK_ASSET = "app-universal-foss-release.apk"

  fun apkUrl(tag: String, repo: String = BuildConfig.UPDATE_REPO) =
    "https://github.com/$repo/releases/download/$tag/$APK_ASSET"
}
