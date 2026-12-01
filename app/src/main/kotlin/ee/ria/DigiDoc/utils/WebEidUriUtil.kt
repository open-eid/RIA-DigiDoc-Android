// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.utils

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import ee.ria.DigiDoc.BuildConfig

enum class WebEidOperation(
    val operation: String,
) {
    AUTH("auth"),
    CERT("cert"),
    SIGN("sign"),
    ;

    companion object {
        fun fromOperation(operation: String): WebEidOperation? = entries.find { it.operation == operation }
    }
}

object WebEidUriUtil {
    private const val CUSTOM_SCHEME = "web-eid-mobile"
    private const val BROWSER_PROBE_URI = "https://example.com"

    fun isWebEidUri(uri: Uri): Boolean = getOperation(uri) != null

    fun defaultBrowserPackage(packageManager: PackageManager): String? {
        val browseIntent =
            Intent(Intent.ACTION_VIEW, Uri.parse(BROWSER_PROBE_URI)).addCategory(Intent.CATEGORY_BROWSABLE)
        val flags = PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
        val packageName = packageManager.resolveActivity(browseIntent, flags)?.activityInfo?.packageName ?: return null
        val handlesWebLinks =
            packageManager.resolveActivity(Intent(browseIntent).setPackage(packageName), flags) != null
        return packageName.takeIf { handlesWebLinks }
    }

    fun getOperation(uri: Uri): WebEidOperation? {
        val operation =
            when {
                uri.scheme == CUSTOM_SCHEME -> uri.host
                uri.scheme == "https" && uri.host == BuildConfig.APP_LINKS_HOST -> uri.pathSegments.firstOrNull()
                else -> null
            }
        return operation?.let { WebEidOperation.fromOperation(it) }
    }
}
