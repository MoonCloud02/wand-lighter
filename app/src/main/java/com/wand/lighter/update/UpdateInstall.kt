package com.wand.lighter.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/** Where the APK is downloaded; private to the app, served to the installer by the FileProvider. */
fun updateDir(context: Context): File = File(context.cacheDir, "updates").also { it.mkdirs() }

/** The archive is this app, at [expectedCode], signed with the same certificates as the installed one. */
@Suppress("DEPRECATION")
fun signedLikeMe(context: Context, apk: File, expectedCode: Int): Boolean = try {
    val pm = context.packageManager
    val modern = Build.VERSION.SDK_INT >= 28
    val flags = if (modern) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    // Android 9-10 only collect archive certificates when GET_SIGNATURES is set; 11+ accept either.
    val archiveFlags = if (modern) flags or PackageManager.GET_SIGNATURES else flags
    val archive = pm.getPackageArchiveInfo(apk.path, archiveFlags)
    if (archive == null || archive.packageName != context.packageName) {
        false
    } else {
        if (!modern) {
            archive.applicationInfo?.let { it.sourceDir = apk.path; it.publicSourceDir = apk.path }
        }
        val code = if (modern) archive.longVersionCode else archive.versionCode.toLong()
        val installed = pm.getPackageInfo(context.packageName, flags)
        val mine = certs(installed, modern)
        code == expectedCode.toLong() && mine.isNotEmpty() && mine == certs(archive, modern)
    }
} catch (_: Exception) {
    false
}

@Suppress("DEPRECATION")
private fun certs(info: android.content.pm.PackageInfo, modern: Boolean): Set<List<Byte>> {
    val sigs = if (modern) info.signingInfo?.apkContentsSigners else info.signatures
    return sigs?.map { it.toByteArray().toList() }?.toSet() ?: emptySet()
}

fun canInstall(context: Context): Boolean =
    Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()

/** Only call on API 26+. */
fun unknownSourcesIntent(context: Context): Intent =
    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

fun installIntent(context: Context, apk: File): Intent {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", apk)
    return Intent(Intent.ACTION_VIEW).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        .setDataAndType(uri, APK_MIME).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

private const val APK_MIME = "application/vnd.android.package-archive"
