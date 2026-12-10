package com.example.data.parser

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.data.local.WatchEntryEntity
import com.example.data.model.OttPlatform

data class DetectedOttApp(
    val platform: OttPlatform,
    val isInstalled: Boolean
)

object InstalledOttDetector {

    fun detectInstalledPlatforms(context: Context): List<DetectedOttApp> {
        val pm = context.packageManager
        return OttPlatform.entries
            .filter { it.packageName != null }
            .map { platform ->
                val installed = isPackageInstalled(pm, platform.packageName!!)
                DetectedOttApp(platform = platform, isInstalled = installed)
            }
            .sortedByDescending { it.isInstalled }
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun launchOttApp(context: Context, platform: OttPlatform): Boolean {
        val pkg = platform.packageName ?: return false
        return launchPackage(context, pkg)
    }

    fun launchPackage(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openWatchedVideo(context: Context, entry: WatchEntryEntity): Boolean {
        if (entry.sourceUrl.isNotBlank()) {
            if (openExternalUrl(context, entry.sourceUrl)) return true
        }

        val platform = entry.ottPlatform()
        if (platform == OttPlatform.YOUTUBE) {
            val encoded = Uri.encode(entry.title)
            if (openExternalUrl(context, "https://m.youtube.com/results?search_query=$encoded")) {
                return true
            }
        }

        if (entry.sourcePackage.isNotBlank() && launchPackage(context, entry.sourcePackage)) {
            return true
        }

        if (platform.packageName != null && launchOttApp(context, platform)) {
            return true
        }

        val fallbackDomain = entry.siteDomain.ifBlank { platform.domains.firstOrNull().orEmpty() }
        if (fallbackDomain.isNotBlank()) {
            return openExternalUrl(context, "https://$fallbackDomain")
        }
        return false
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        if (url.isBlank()) return false
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(viewIntent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
