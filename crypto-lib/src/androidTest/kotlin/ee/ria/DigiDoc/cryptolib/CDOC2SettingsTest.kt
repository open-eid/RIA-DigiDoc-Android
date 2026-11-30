// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.cryptolib

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import androidx.test.platform.app.InstrumentationRegistry
import ee.ria.DigiDoc.configuration.provider.ConfigurationProvider
import ee.ria.DigiDoc.configuration.repository.ConfigurationRepository
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.util.UUID

class CDOC2SettingsTest {
    companion object {
        private const val SERVER_ID = "00000000-0000-0000-0000-000000000000"
        private const val CONFIG_POST_URL = "https://cdoc2.example.com:8443"
        private const val CONFIG_FETCH_URL = "https://cdoc2.example.com:8444"
        private const val MANUAL_POST_URL = "https://manual.example.com:8443"
        private const val MANUAL_FETCH_URL = "https://manual.example.com:8444"
        private const val MANUAL_SERVER_ID = "00000000-0000-0000-0000-000000000002"
        private const val UNKNOWN_SERVER_ID = "00000000-0000-0000-0000-000000000003"
    }

    private lateinit var context: Context
    private lateinit var preferences: SharedPreferences
    private lateinit var cdoc2Settings: CDOC2Settings

    @Before
    fun setup() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        preferences = PreferenceManager.getDefaultSharedPreferences(context)
        preferences.edit(commit = true) { clear() }

        val configurationProvider =
            ConfigurationProvider(
                metaInf =
                    ConfigurationProvider.MetaInf(
                        url = "https://www.example.com",
                        date = "2021-09-01",
                        serial = 1,
                        version = 1,
                    ),
                sivaUrl = "https://www.example.com",
                cdoc2Conf =
                    mapOf(
                        SERVER_ID to
                            ConfigurationProvider.CDOC2Conf(
                                uuid = UUID.fromString(SERVER_ID),
                                name = "RIA",
                                post = CONFIG_POST_URL,
                                fetch = CONFIG_FETCH_URL,
                            ),
                    ),
                cdoc2Default = false,
                cdoc2UseKeyServer = false,
                cdoc2DefaultKeyServer = SERVER_ID,
                tslUrl = "https://www.example.com",
                tslCerts = listOf(),
                tsaUrl = "https://www.example.com",
                ldapPersonUrl = "https://www.example.com",
                ldapPersonUrls = listOf(),
                ldapCorpUrl = "https://www.example.com",
                midRestUrl = "https://www.example.com",
                midSkRestUrl = "https://www.example.com",
                sidV2RestUrl = "https://www.example.com",
                sidV2SkRestUrl = "https://www.example.com",
                certBundle = listOf(),
                configurationLastUpdateCheckDate = null,
                configurationUpdateDate = null,
            )
        val configurationRepository = mock(ConfigurationRepository::class.java)
        `when`(configurationRepository.getConfiguration()).thenReturn(configurationProvider)

        cdoc2Settings = CDOC2Settings(context, configurationRepository)
    }

    @After
    fun tearDown() {
        preferences.edit(commit = true) { clear() }
    }

    @Test
    fun cdoc2Settings_getCDOC2FetchURL_returnsConfigurationUrlForKnownServerIdWithoutSavedUrl() {
        assertEquals(CONFIG_FETCH_URL, cdoc2Settings.getCDOC2FetchURL(SERVER_ID))
    }

    @Test
    fun cdoc2Settings_getCDOC2PostURL_returnsConfigurationUrlForKnownServerIdWithoutSavedUrl() {
        assertEquals(CONFIG_POST_URL, cdoc2Settings.getCDOC2PostURL(SERVER_ID))
    }

    @Test
    fun cdoc2Settings_getCDOC2FetchURL_prefersConfigurationUrlOverSavedUrlForKnownServerId() {
        saveManualUrls()

        assertEquals(CONFIG_FETCH_URL, cdoc2Settings.getCDOC2FetchURL(SERVER_ID))
    }

    @Test
    fun cdoc2Settings_getCDOC2FetchURL_returnsSavedUrlForManualServerId() {
        saveManualUrls()

        assertEquals(MANUAL_FETCH_URL, cdoc2Settings.getCDOC2FetchURL(MANUAL_SERVER_ID))
    }

    @Test
    fun cdoc2Settings_getCDOC2PostURL_returnsSavedUrlForManualServerId() {
        saveManualUrls()

        assertEquals(MANUAL_POST_URL, cdoc2Settings.getCDOC2PostURL(MANUAL_SERVER_ID))
    }

    @Test
    fun cdoc2Settings_getCDOC2FetchURL_returnsEmptyForUnknownServerIdOtherThanManual() {
        saveManualUrls()

        assertEquals("", cdoc2Settings.getCDOC2FetchURL(UNKNOWN_SERVER_ID))
    }

    @Test
    fun cdoc2Settings_getCDOC2PostURL_returnsEmptyForUnknownServerIdOtherThanManual() {
        saveManualUrls()

        assertEquals("", cdoc2Settings.getCDOC2PostURL(UNKNOWN_SERVER_ID))
    }

    private fun saveManualUrls() {
        preferences.edit(commit = true) {
            putString(context.getString(R.string.crypto_settings_use_cdoc2_fetch_url), MANUAL_FETCH_URL)
            putString(context.getString(R.string.crypto_settings_use_cdoc2_post_url), MANUAL_POST_URL)
            putString(context.getString(R.string.crypto_settings_use_cdoc2_uuid), MANUAL_SERVER_ID)
        }
    }
}
