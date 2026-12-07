// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.utils

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import ee.ria.DigiDoc.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

class WebEidUriUtilTest {
    private val appLinkHostUri = "https://${BuildConfig.APP_LINKS_HOST}"

    @Test
    fun isWebEidUri_customScheme_auth() {
        assertTrue(WebEidUriUtil.isWebEidUri(Uri.parse("web-eid-mobile://auth")))
    }

    @Test
    fun isWebEidUri_customScheme_cert() {
        assertTrue(WebEidUriUtil.isWebEidUri(Uri.parse("web-eid-mobile://cert")))
    }

    @Test
    fun isWebEidUri_customScheme_sign() {
        assertTrue(WebEidUriUtil.isWebEidUri(Uri.parse("web-eid-mobile://sign")))
    }

    @Test
    fun isWebEidUri_appLinks_auth() {
        assertTrue(WebEidUriUtil.isWebEidUri(Uri.parse("$appLinkHostUri/auth")))
    }

    @Test
    fun isWebEidUri_appLinks_cert() {
        assertTrue(WebEidUriUtil.isWebEidUri(Uri.parse("$appLinkHostUri/cert")))
    }

    @Test
    fun isWebEidUri_appLinks_sign() {
        assertTrue(WebEidUriUtil.isWebEidUri(Uri.parse("$appLinkHostUri/sign")))
    }

    @Test
    fun isWebEidUri_appLinks_unknownOperation() {
        assertFalse(WebEidUriUtil.isWebEidUri(Uri.parse("$appLinkHostUri/unknown")))
    }

    @Test
    fun isWebEidUri_wrongHost() {
        assertFalse(WebEidUriUtil.isWebEidUri(Uri.parse("https://example.org/auth")))
    }

    @Test
    fun isWebEidUri_contentScheme() {
        assertFalse(WebEidUriUtil.isWebEidUri(Uri.parse("content://some/path")))
    }

    @Test
    fun isWebEidUri_fileScheme() {
        assertFalse(WebEidUriUtil.isWebEidUri(Uri.parse("file:///some/path")))
    }

    @Test
    fun isWebEidUri_customScheme_unknownOperation() {
        assertFalse(WebEidUriUtil.isWebEidUri(Uri.parse("web-eid-mobile://unknown")))
    }

    @Test
    fun getOperation_customScheme_auth() {
        assertEquals(WebEidOperation.AUTH, WebEidUriUtil.getOperation(Uri.parse("web-eid-mobile://auth#dGVzdA")))
    }

    @Test
    fun getOperation_customScheme_cert() {
        assertEquals(WebEidOperation.CERT, WebEidUriUtil.getOperation(Uri.parse("web-eid-mobile://cert#dGVzdA")))
    }

    @Test
    fun getOperation_customScheme_sign() {
        assertEquals(WebEidOperation.SIGN, WebEidUriUtil.getOperation(Uri.parse("web-eid-mobile://sign#dGVzdA")))
    }

    @Test
    fun getOperation_appLinks_auth() {
        assertEquals(
            WebEidOperation.AUTH,
            WebEidUriUtil.getOperation(Uri.parse("$appLinkHostUri/auth#dGVzdA")),
        )
    }

    @Test
    fun getOperation_appLinks_cert() {
        assertEquals(
            WebEidOperation.CERT,
            WebEidUriUtil.getOperation(Uri.parse("$appLinkHostUri/cert#dGVzdA")),
        )
    }

    @Test
    fun getOperation_appLinks_sign() {
        assertEquals(
            WebEidOperation.SIGN,
            WebEidUriUtil.getOperation(Uri.parse("$appLinkHostUri/sign#dGVzdA")),
        )
    }

    @Test
    fun getOperation_unknownOperation_returnsNull() {
        assertNull(WebEidUriUtil.getOperation(Uri.parse("web-eid-mobile://unknown")))
    }

    @Test
    fun getOperation_appLinks_unknownOperation_returnsNull() {
        assertNull(WebEidUriUtil.getOperation(Uri.parse("$appLinkHostUri/unknown")))
    }

    @Test
    fun getOperation_unrelatedUri_returnsNull() {
        assertNull(WebEidUriUtil.getOperation(Uri.parse("https://example.com/auth")))
    }

    @Test
    fun defaultBrowserPackage_returnsDefaultBrowserThatHandlesWebLinks() {
        val packageManager = packageManagerResolving(defaultPackage = "com.example.browser", handlesWebLinks = true)

        assertEquals("com.example.browser", WebEidUriUtil.defaultBrowserPackage(packageManager))
    }

    @Test
    fun defaultBrowserPackage_returnsNullWhenSystemChooserWouldOpen() {
        val packageManager = packageManagerResolving(defaultPackage = "android", handlesWebLinks = false)

        assertNull(WebEidUriUtil.defaultBrowserPackage(packageManager))
    }

    @Test
    fun defaultBrowserPackage_returnsNullWhenNothingHandlesWebLinks() {
        val packageManager = packageManagerResolving(defaultPackage = null, handlesWebLinks = false)

        assertNull(WebEidUriUtil.defaultBrowserPackage(packageManager))
    }

    private fun packageManagerResolving(
        defaultPackage: String?,
        handlesWebLinks: Boolean,
    ): PackageManager {
        val packageManager = mock<PackageManager>()
        val defaultActivity =
            defaultPackage?.let { packageName ->
                ResolveInfo().apply { activityInfo = ActivityInfo().apply { this.packageName = packageName } }
            }
        whenever(
            packageManager.resolveActivity(
                argThat<Intent> { `package` == null },
                any<PackageManager.ResolveInfoFlags>(),
            ),
        ).thenReturn(defaultActivity)
        whenever(
            packageManager.resolveActivity(
                argThat<Intent> { `package` != null },
                any<PackageManager.ResolveInfoFlags>(),
            ),
        ).thenReturn(defaultActivity?.takeIf { handlesWebLinks })
        return packageManager
    }
}
