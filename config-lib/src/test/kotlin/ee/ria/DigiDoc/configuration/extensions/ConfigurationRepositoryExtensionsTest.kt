// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.configuration.extensions

import android.webkit.URLUtil
import com.google.gson.Gson
import ee.ria.DigiDoc.configuration.provider.ConfigurationProvider
import ee.ria.DigiDoc.configuration.repository.ConfigurationRepository
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`
import org.mockito.kotlin.mock

class ConfigurationRepositoryExtensionsTest {
    private val repository = mock<ConfigurationRepository>()
    private lateinit var urlUtil: MockedStatic<URLUtil>

    @Before
    fun setUp() {
        urlUtil = mockStatic(URLUtil::class.java)
    }

    @After
    fun tearDown() {
        urlUtil.close()
    }

    @Test
    fun isFileOpeningAllowed_returnsTrueWhenExtensionIsInConfiguration() {
        stubConfiguration("""{"ALLOWED-EXTENSIONS":["abc"]}""")

        listOf("file.abc", "FILE.ABC", "my file.v1.abc", "õäöü.abc", "file.abc ", "file.abc\u200E").forEach {
            assertTrue(it, repository.isFileOpeningAllowed(it))
        }
    }

    @Test
    fun isFileOpeningAllowed_ignoresCaseOfConfiguredExtension() {
        stubConfiguration("""{"ALLOWED-EXTENSIONS":["ABC"]}""")

        assertTrue(repository.isFileOpeningAllowed("file.abc"))
    }

    @Test
    fun isFileOpeningAllowed_returnsFalseWhenExtensionIsNotInConfiguration() {
        stubConfiguration("""{"ALLOWED-EXTENSIONS":["abc"]}""")

        listOf("file.pdf", "file.abc.exe", "file", "abc", "file.", "").forEach {
            assertFalse(it, repository.isFileOpeningAllowed(it))
        }
    }

    @Test
    fun isFileOpeningAllowed_returnsTrueForContainerNotInConfiguration() {
        stubConfiguration("""{"ALLOWED-EXTENSIONS":[]}""")

        listOf(
            "file.asice",
            "file.sce",
            "file.adoc",
            "file.bdoc",
            "file.ddoc",
            "file.edoc",
            "file.asics",
            "file.scs",
            "file.cdoc",
            "file.cdoc2",
            "FILE.SCE",
        ).forEach {
            assertTrue(it, repository.isFileOpeningAllowed(it))
        }
    }

    @Test
    fun isFileOpeningAllowed_returnsFalseWhenConfiguredListIsEmpty() {
        stubConfiguration("""{"ALLOWED-EXTENSIONS":[]}""")

        assertFalse(repository.isFileOpeningAllowed("file.pdf"))
    }

    @Test
    fun isFileOpeningAllowed_usesDefaultListWhenKeyIsMissing() {
        stubConfiguration("{}")

        assertTrue(repository.isFileOpeningAllowed("file.pdf"))
        assertFalse(repository.isFileOpeningAllowed("file.exe"))
    }

    @Test
    fun isFileOpeningAllowed_usesDefaultListWhenConfigurationIsNotLoaded() {
        `when`(repository.getConfiguration()).thenReturn(null)

        assertTrue(repository.isFileOpeningAllowed("file.pdf"))
        assertFalse(repository.isFileOpeningAllowed("file.exe"))
    }

    private fun stubConfiguration(json: String) {
        val configuration = Gson().fromJson(json, ConfigurationProvider::class.java)
        `when`(repository.getConfiguration()).thenReturn(configuration)
    }
}
