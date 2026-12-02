package echo.music.iad1tya.echomusic.updater

import echo.music.iad1tya.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateSourceTest {
  private val repo = "someone/Echo-Music"

  @Test
  fun everyUrlIsBuiltFromTheRepo() {
    assertEquals(
      "https://api.github.com/repos/someone/Echo-Music/releases/latest",
      UpdateSource.latestReleaseApi(repo),
    )
    assertEquals(
      "https://api.github.com/repos/someone/Echo-Music/releases",
      UpdateSource.releasesApi(repo),
    )
    assertEquals(
      "https://github.com/someone/Echo-Music/releases/download/v1.2.3/changelog.json",
      UpdateSource.changelogUrl("v1.2.3", repo),
    )
    assertEquals(
      "https://github.com/someone/Echo-Music/releases/download/v1.2.3/app-universal-foss-release.apk",
      UpdateSource.apkUrl("v1.2.3", repo),
    )
    assertEquals(
      "https://github.com/someone/Echo-Music/releases/latest",
      UpdateSource.latestReleasePage(repo),
    )
  }

  @Test
  fun theBuiltInRepoIsOwnerSlashName() {
    assertTrue(BuildConfig.UPDATE_REPO, Regex("[\\w.-]+/[\\w.-]+").matches(BuildConfig.UPDATE_REPO))
    assertTrue(UpdateSource.latestReleaseApi().contains("/repos/${BuildConfig.UPDATE_REPO}/"))
  }
}
