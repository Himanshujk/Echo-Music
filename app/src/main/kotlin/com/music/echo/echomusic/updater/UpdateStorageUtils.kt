package echo.music.iad1tya.echomusic.updater

import android.content.Context
import android.os.Environment
import java.io.File

fun getDownloadedApksDir(context: Context): File {
  return File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "echo_updates")
}

fun getDownloadedApkCount(context: Context): Int {
  val dir = getDownloadedApksDir(context)
  if (!dir.exists() || !dir.isDirectory) return 0
  return dir
    .listFiles { file -> file.isFile && file.name.endsWith(".apk", ignoreCase = true) }
    ?.size ?: 0
}

fun clearDownloadedApks(context: Context): Boolean {
  val dir = getDownloadedApksDir(context)
  if (!dir.exists() || !dir.isDirectory) return true
  var allDeleted = true
  dir
    .listFiles { file -> file.isFile && file.name.endsWith(".apk", ignoreCase = true) }
    ?.forEach { file ->
      if (!file.delete()) {
        allDeleted = false
      }
    }
  return allDeleted
}

fun autoClearOldApks(context: Context) {
  val dir = getDownloadedApksDir(context)
  if (!dir.exists() || !dir.isDirectory) return
  val oneDayAgo = System.currentTimeMillis() - (24 * 60 * 60 * 1000)
  dir
    .listFiles { file ->
      file.isFile &&
        file.name.endsWith(".apk", ignoreCase = true) &&
        file.lastModified() < oneDayAgo
    }
    ?.forEach { it.delete() }
}

/** The versionName inside a downloaded APK, or null when it cannot be read (partial or corrupt). */
fun apkVersionName(context: Context, apk: File): String? =
  context.packageManager.getPackageArchiveInfo(apk.path, 0)?.versionName

private fun apkVersionCode(context: Context, apk: File): Long? =
  context.packageManager.getPackageArchiveInfo(apk.path, 0)?.let {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) it.longVersionCode
    else @Suppress("DEPRECATION") it.versionCode.toLong()
  }

/**
 * Downloaded updates are all saved as `echomusic.apk`, so after an update the file that is left is
 * the version just installed. Delete any APK that is not newer than the running app, so it can never
 * be offered for installation again.
 */
fun clearInstalledApks(context: Context) {
  val dir = getDownloadedApksDir(context)
  if (!dir.exists() || !dir.isDirectory) return
  dir
    .listFiles { file -> file.isFile && file.name.endsWith(".apk", ignoreCase = true) }
    ?.forEach { file ->
      val code = apkVersionCode(context, file)
      if (code == null || code <= echo.music.iad1tya.BuildConfig.VERSION_CODE) file.delete()
    }
}
