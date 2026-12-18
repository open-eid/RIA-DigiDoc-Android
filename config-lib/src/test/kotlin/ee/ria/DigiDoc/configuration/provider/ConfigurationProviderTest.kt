// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.configuration.provider

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConfigurationProviderTest {
    @Test
    fun configurationProvider_deserialize_readsRiaddUnsupported() {
        val configuration =
            Gson().fromJson(
                """{"RIADD-UNSUPPORTED":"3.2.0.100","QDIGIDOC4-UNSUPPORTED":"4.8.0.0"}""",
                ConfigurationProvider::class.java,
            )

        assertEquals("3.2.0.100", configuration.riaddUnsupported)
    }

    @Test
    fun configurationProvider_deserialize_riaddUnsupportedIsNullWhenMissing() {
        val configuration =
            Gson().fromJson(
                """{"QDIGIDOC4-UNSUPPORTED":"4.8.0.0"}""",
                ConfigurationProvider::class.java,
            )

        assertNull(configuration.riaddUnsupported)
    }

    @Test
    fun configurationProvider_deserialize_readsAllowedExtensions() {
        val configuration =
            Gson().fromJson(
                """{"ALLOWED-EXTENSIONS":["pdf","txt"]}""",
                ConfigurationProvider::class.java,
            )

        assertEquals(listOf("pdf", "txt"), configuration.allowedExtensions)
    }

    @Test
    fun configurationProvider_deserialize_allowedExtensionsIsNullWhenMissing() {
        val configuration = Gson().fromJson("{}", ConfigurationProvider::class.java)

        assertNull(configuration.allowedExtensions)
    }

    @Test
    fun configurationProvider_deserialize_ignoresMalformedAllowedExtensions() {
        listOf("\"pdf\"", "{}", "1", "[\"pdf\",1]", "[null]", "null").forEach {
            val configuration =
                Gson().fromJson(
                    """{"ALLOWED-EXTENSIONS":$it,"SIVA-URL":"https://siva.example.com"}""",
                    ConfigurationProvider::class.java,
                )

            assertNull(it, configuration.allowedExtensions)
            assertEquals("https://siva.example.com", configuration.sivaUrl)
        }
    }
}
