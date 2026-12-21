package com.wand.lighter.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/** Where the APK is downloaded; the FileProvider serves cacheDir/updates (API 24+). */
fun updateDir(context: Context): File {
    val base = if (Build.VERSION.SDK_INT >= 24) context.cacheDir
    else context.externalCacheDir ?: context.cacheDir
    return File(base, "updates").also { it.mkdirs() }
}

/** The archive is this app, at [expectedCode], signed with the same certificates as the installed one. */
@Suppress("DEPRECATION")
fun signedLikeMe(context: Context, apk: File, expectedCode: Int): Boolean = try {
    val pm = context.packageManager
    val modern = Build.VERSION.SDK_INT >= 28
    val flags = if (modern) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
    val archive = pm.getPackageArchiveInfo(apk.path, flags)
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
    val intent = Intent(Intent.ACTION_VIEW).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return if (Build.VERSION.SDK_INT >= 24) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".updates", apk)
        intent.setDataAndType(uri, APK_MIME).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } else {
        intent.setDataAndType(Uri.fromFile(apk), APK_MIME)
    }
}

private const val APK_MIME = "application/vnd.android.package-archive"
