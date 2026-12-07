// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.domain.preferences

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Resources
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import ee.ria.DigiDoc.R
import ee.ria.DigiDoc.common.Constant.Defaults.DEFAULT_UUID_VALUE
import ee.ria.DigiDoc.common.Constant.IS_CRASH_SENDING_ALWAYS_ENABLED
import ee.ria.DigiDoc.common.Constant.KEY_LOCALE
import ee.ria.DigiDoc.common.Constant.NFCConstants.DO_NOT_SHOW_WRONG_CAN_DIALOG
import ee.ria.DigiDoc.common.Constant.Theme.THEME_SETTING
import ee.ria.DigiDoc.common.preferences.EncryptedPreferences
import ee.ria.DigiDoc.domain.model.methods.SigningMethod
import ee.ria.DigiDoc.domain.model.settings.CDOCSetting
import ee.ria.DigiDoc.domain.model.settings.TSASetting
import ee.ria.DigiDoc.domain.model.settings.UUIDSetting
import ee.ria.DigiDoc.domain.model.theme.ThemeSetting
import ee.ria.DigiDoc.network.proxy.ManualProxy
import ee.ria.DigiDoc.network.proxy.ProxySetting
import ee.ria.DigiDoc.network.siva.SivaSetting
import ee.ria.DigiDoc.utils.snackbar.SnackBarManager.showMessage
import ee.ria.DigiDoc.utilsLib.locale.LocaleUtil.getLocale
import ee.ria.DigiDoc.utilsLib.logging.LoggingUtil.Companion.debugLog
import ee.ria.DigiDoc.utilsLib.logging.LoggingUtil.Companion.errorLog
import ee.ria.libdigidocpp.digidoc
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.Locale
import javax.inject.Inject

private const val WEB_EID_SIGNING_CAN_KEY = "web_eid_signing_can"
private const val WEB_EID_SIGNING_CAN_CERT_KEY = "web_eid_signing_can_cert"

class DataStore
    @Inject
    constructor(
        private var context: Context,
    ) {
        private val logTag = javaClass.simpleName

        private var preferences: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(context)
        private var resources: Resources = context.resources

        fun getSignatureAddMethod(): String {
            val signatureAddMethod =
                preferences.getString(
                    resources.getString(R.string.main_settings_signature_add_method_key),
                    SigningMethod.NFC.methodName,
                ) ?: SigningMethod.NFC.methodName
            val signatureAddMethods =
                arrayOf(
                    SigningMethod.MOBILE_ID.methodName,
                    SigningMethod.SMART_ID.methodName,
                    SigningMethod.NFC.methodName,
                )
            if (!listOf(*signatureAddMethods).contains(signatureAddMethod)) {
                return SigningMethod.NFC.methodName
            }
            return signatureAddMethod
        }

        fun setSignatureAddMethod(method: String) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_signature_add_method_key),
                    method,
                )
            }
        }

        fun getCanNumber(): String =
            runEncrypted(context, "Unable to read CAN") {
                EncryptedPreferences.getString(context, resources.getString(R.string.main_settings_can_key))
            }

        fun setCanNumber(can: String) {
            runEncryptedWrite(context, "Unable to save CAN") {
                EncryptedPreferences.putString(context, resources.getString(R.string.main_settings_can_key), can)
            }
        }

        fun getSigningCertificate(): String =
            runEncrypted(context, "Unable to read signing certificate") {
                val currentCan = getCanNumber()
                val key = "${resources.getString(R.string.main_settings_signing_cert_key)}_$currentCan"
                EncryptedPreferences.getString(context, key)
            }

        fun setSigningCertificate(cert: String) {
            runEncryptedWrite(context, "Unable to save signing certificate") {
                val currentCanNumber = getCanNumber()
                val key = "${resources.getString(R.string.main_settings_signing_cert_key)}_$currentCanNumber"
                EncryptedPreferences.putString(context, key, cert)
            }
        }

        fun getTemporaryCanNumber(): String =
            runEncrypted(context, "Unable to read temporary CAN") {
                EncryptedPreferences.getString(context, resources.getString(R.string.main_settings_temporary_can_key))
            }

        fun setTemporaryCanNumber(can: String) {
            runEncryptedWrite(context, "Unable to save temporary CAN") {
                EncryptedPreferences.putString(
                    context,
                    resources.getString(R.string.main_settings_temporary_can_key),
                    can,
                )
            }
        }

        fun clearTemporaryCanNumber() {
            debugLog(logTag, "Clearing temporary CAN")
            runEncryptedWrite(context, "Unable to clear temporary CAN") {
                EncryptedPreferences.putString(
                    context,
                    resources.getString(R.string.main_settings_temporary_can_key),
                    "",
                )
            }
        }

        fun getWebEidSigningCan(): String =
            runEncrypted(context, "Unable to read Web eID signing CAN") {
                EncryptedPreferences.getString(context, WEB_EID_SIGNING_CAN_KEY)
            }

        fun getWebEidSigningCanCertificate(): String =
            runEncrypted(context, "Unable to read Web eID signing CAN certificate") {
                EncryptedPreferences.getString(context, WEB_EID_SIGNING_CAN_CERT_KEY)
            }

        fun setWebEidSigningCan(
            can: String,
            signingCert: String,
        ) {
            runEncryptedWrite(context, "Unable to save Web eID signing CAN") {
                EncryptedPreferences.putString(context, WEB_EID_SIGNING_CAN_KEY, can)
                EncryptedPreferences.putString(context, WEB_EID_SIGNING_CAN_CERT_KEY, signingCert)
            }
        }

        fun clearWebEidSigningCan() {
            debugLog(logTag, "Clearing Web eID signing CAN")
            setWebEidSigningCan("", "")
        }

        fun setWebEidRememberMe(value: Boolean) {
            preferences.edit {
                putBoolean("web_eid_remember_me", value)
            }
        }

        fun getWebEidRememberMe(): Boolean = preferences.getBoolean("web_eid_remember_me", true)

        fun isWebEidSessionActive(): Boolean =
            runEncrypted(context, "Unable to read Web eID session state") {
                EncryptedPreferences.getString(context, "web_eid_session_active", false.toString())
            }.toBoolean()

        fun setWebEidSessionActive(active: Boolean) {
            debugLog(logTag, "Setting Web eID session active: $active")
            runEncryptedWrite(context, "Unable to save Web eID session state") {
                EncryptedPreferences.putString(context, "web_eid_session_active", active.toString())
            }
        }

        fun getPhoneNo(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_phone_no_key),
                "372",
            ) ?: "372"

        fun setPhoneNo(phoneNo: String) {
            preferences.edit {
                putString(resources.getString(R.string.main_settings_phone_no_key), phoneNo)
            }
        }

        fun getPersonalCode(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_personal_code_key),
                "",
            ) ?: ""

        fun setPersonalCode(personalCode: String) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_personal_code_key),
                    personalCode,
                )
            }
        }

        fun getSidPersonalCode(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_sid_personal_code_key),
                "",
            ) ?: ""

        fun setSidPersonalCode(personalCode: String) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_sid_personal_code_key),
                    personalCode,
                )
            }
        }

        fun getCountry(): Int =
            preferences.getInt(
                resources.getString(R.string.main_settings_smartid_country_key),
                0,
            )

        fun setCountry(country: Int) {
            preferences.edit {
                putInt(
                    resources.getString(R.string.main_settings_smartid_country_key),
                    country,
                )
            }
        }

        fun getSettingsUUID(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_uuid_key),
                DEFAULT_UUID_VALUE,
            ) ?: DEFAULT_UUID_VALUE

        fun setSettingsUUID(uuid: String) {
            preferences.edit {
                putString(resources.getString(R.string.main_settings_uuid_key), uuid)
            }
        }

        fun getSettingsTSAUrl(): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_tsa_url_key),
                "",
            )
                ?: ""

        fun setSettingsTSAUrl(tsaUrl: String) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_tsa_url_key),
                    tsaUrl,
                )
            }
        }

        fun getIsLogFileGenerationEnabled(): Boolean =
            preferences.getBoolean(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_diagnostics_logging_key),
                false,
            )

        fun setIsLogFileGenerationEnabled(isEnabled: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_diagnostics_logging_key),
                    isEnabled,
                )
            }
        }

        fun getIsLogFileGenerationRunning(): Boolean =
            preferences.getBoolean(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_diagnostics_logging_running_key),
                false,
            )

        fun setIsLogFileGenerationRunning(isRunning: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_diagnostics_logging_running_key),
                    isRunning,
                )
            }
        }

        fun getSettingsSivaUrl(): String =
            preferences.getString(
                resources.getString(
                    ee.ria.DigiDoc.network.R.string.main_settings_siva_url_key,
                ),
                "",
            )
                ?: ""

        fun setSettingsSivaUrl(sivaUrl: String) {
            preferences.edit {
                putString(
                    resources.getString(
                        ee.ria.DigiDoc.network.R.string.main_settings_siva_url_key,
                    ),
                    sivaUrl,
                )
            }
        }

        fun getSettingsSivaCertName(): String =
            preferences.getString(
                resources.getString(
                    ee.ria.DigiDoc.network.R.string.main_settings_siva_cert_key,
                ),
                "",
            )
                ?: ""

        fun setSettingsSivaCertName(cert: String?) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_siva_cert_key),
                    cert,
                )
            }
        }

        fun setSivaSetting(sivaSetting: SivaSetting) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_siva_setting_key),
                    sivaSetting.name,
                )
            }
        }

        fun getSivaSetting(): SivaSetting {
            val sivaSetting =
                preferences.getString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_siva_setting_key),
                    SivaSetting.DEFAULT.name,
                )
            try {
                return sivaSetting?.let { SivaSetting.valueOf(it) } ?: SivaSetting.DEFAULT
            } catch (iae: java.lang.IllegalArgumentException) {
                debugLog(logTag, "Unable to get SiVa setting value", iae)
                return SivaSetting.DEFAULT
            }
        }

        fun setTsaSetting(tsaSetting: TSASetting) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_tsa_setting_key),
                    tsaSetting.name,
                )
            }
        }

        fun getTsaSetting(): TSASetting {
            val tsaSetting =
                preferences.getString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_tsa_setting_key),
                    TSASetting.DEFAULT.name,
                )
            try {
                return tsaSetting?.let { TSASetting.valueOf(it) } ?: TSASetting.DEFAULT
            } catch (iae: IllegalArgumentException) {
                debugLog(logTag, "Unable to get TSA setting value", iae)
                return TSASetting.DEFAULT
            }
        }

        fun setUuidSetting(uuidSetting: UUIDSetting) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_uuid_setting_key),
                    uuidSetting.name,
                )
            }
        }

        fun getUuidSetting(): UUIDSetting {
            val uuidSetting =
                preferences.getString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_uuid_setting_key),
                    UUIDSetting.DEFAULT.name,
                )
            try {
                return uuidSetting?.let { UUIDSetting.valueOf(it) } ?: UUIDSetting.DEFAULT
            } catch (iae: IllegalArgumentException) {
                debugLog(logTag, "Unable to get UUID setting value", iae)
                return UUIDSetting.DEFAULT
            }
        }

        fun getUseEncryption(defaultValue: Boolean): Boolean =
            preferences.getBoolean(
                resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_encryption),
                defaultValue,
            )

        fun setUseEncryption(useEncryption: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_encryption),
                    useEncryption,
                )
            }
        }

        fun getUseOnlineEncryption(defaultValue: Boolean): Boolean =
            preferences.getBoolean(
                resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_online_encryption),
                defaultValue,
            )

        fun setUseOnlineEncryption(useOnlineEncryption: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_online_encryption),
                    useOnlineEncryption,
                )
            }
        }

        fun getCDOC2SelectedService(defaultValue: String): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_selected_service),
                defaultValue,
            ) ?: defaultValue

        fun setCDOC2SelectedService(selectedService: String) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_selected_service),
                    selectedService,
                )
            }
        }

        fun getCDOC2UUID(defaultValue: String): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_uuid),
                defaultValue,
            ) ?: defaultValue

        fun setCDOC2UUID(uuid: String) {
            preferences.edit {
                putString(resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_uuid), uuid)
            }
        }

        fun getCDOC2PostURL(defaultValue: String): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_post_url),
                defaultValue,
            ) ?: defaultValue

        fun setCDOC2PostURL(postUrl: String) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_post_url),
                    postUrl,
                )
            }
        }

        fun getCDOC2FetchURL(defaultValue: String): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_fetch_url),
                defaultValue,
            ) ?: defaultValue

        fun setCDOC2FetchURL(fetchUrl: String) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.cryptolib.R.string.crypto_settings_use_cdoc2_fetch_url),
                    fetchUrl,
                )
            }
        }

        fun setCdocSetting(cdocSetting: CDOCSetting) {
            if (cdocSetting == CDOCSetting.CDOC2) {
                setUseEncryption(true)
            } else {
                setUseEncryption(false)
            }
        }

        fun getCdocSetting(defaultValue: Boolean): CDOCSetting {
            if (getUseEncryption(defaultValue)) {
                return CDOCSetting.CDOC2
            }
            return CDOCSetting.CDOC1
        }

        fun getSettingsAskRoleAndAddress(): Boolean =
            preferences.getBoolean(
                resources.getString(R.string.main_settings_ask_role_and_address_key),
                false,
            )

        fun setSettingsAskRoleAndAddress(isRoleAskingEnabled: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(R.string.main_settings_ask_role_and_address_key),
                    isRoleAskingEnabled,
                )
            }
        }

        fun getSettingsDefaultLTA(): Boolean =
            preferences.getBoolean(
                resources.getString(R.string.main_settings_default_lta_key),
                false,
            )

        fun setSettingsDefaultLTA(isEnabled: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(R.string.main_settings_default_lta_key),
                    isEnabled,
                )
            }
        }

        fun getRoles(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_role_key),
                "",
            ) ?: ""

        fun setRoles(roles: String?) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_role_key),
                    roles,
                )
            }
        }

        fun getRoleCity(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_city_key),
                "",
            ) ?: ""

        fun setRoleCity(city: String?) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_city_key),
                    city,
                )
            }
        }

        fun getRoleState(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_county_key),
                "",
            ) ?: ""

        fun setRoleState(state: String?) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_county_key),
                    state,
                )
            }
        }

        fun getRoleCountry(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_country_key),
                "",
            ) ?: ""

        fun setRoleCountry(country: String?) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_country_key),
                    country,
                )
            }
        }

        fun getRoleZip(): String =
            preferences.getString(
                resources.getString(R.string.main_settings_postal_code_key),
                "",
            ) ?: ""

        fun setRoleZip(zip: String?) {
            preferences.edit {
                putString(
                    resources.getString(R.string.main_settings_postal_code_key),
                    zip,
                )
            }
        }

        fun setTSACertName(cert: String?) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_tsa_cert_key),
                    cert,
                )
            }
        }

        fun getTSACertName(): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_tsa_cert_key),
                "",
            )
                ?: ""

        fun setCryptoCertName(cert: String?) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_crypto_cert_key),
                    cert,
                )
            }
        }

        fun getCryptoCertName(): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_crypto_cert_key),
                "",
            )
                ?: ""

        fun setIsTsaCertificateViewVisible(isVisible: Boolean) {
            preferences.edit {
                putBoolean(resources.getString(R.string.main_settings_tsa_cert_view), isVisible)
            }
        }

        fun getIsTsaCertificateViewVisible(): Boolean =
            preferences.getBoolean(
                resources.getString(R.string.main_settings_tsa_cert_view),
                false,
            )

        fun getSettingsOpenAllFileTypes(): Boolean =
            preferences.getBoolean(
                resources.getString(R.string.main_settings_open_all_filetypes_key),
                true,
            )

        fun setSettingsOpenAllFileTypes(isEnabled: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(R.string.main_settings_open_all_filetypes_key),
                    isEnabled,
                )
            }
        }

        fun getSettingsAllowScreenshots(): Boolean =
            preferences.getBoolean(
                resources.getString(R.string.main_settings_allow_screenshots_key),
                false,
            )

        fun setSettingsAllowScreenshots(isEnabled: Boolean) {
            preferences.edit {
                putBoolean(
                    resources.getString(R.string.main_settings_allow_screenshots_key),
                    isEnabled,
                )
            }
        }

        fun setProxySetting(proxySetting: ProxySetting) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_setting_key),
                    proxySetting.name,
                )
            }
        }

        fun getProxySetting(): ProxySetting {
            val settingKey =
                preferences.getString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_setting_key),
                    ProxySetting.NO_PROXY.name,
                )
            return try {
                if (settingKey != null) {
                    ProxySetting.valueOf(settingKey)
                } else {
                    ProxySetting.NO_PROXY
                }
            } catch (iae: IllegalArgumentException) {
                errorLog(logTag, "Unable to get proxy setting", iae)
                ProxySetting.NO_PROXY
            }
        }

        fun setProxyHost(host: String) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_host_key),
                    host,
                )
            }
        }

        fun getProxyHost(): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_host_key),
                "",
            )
                ?: ""

        fun setProxyPort(port: Int) {
            preferences.edit {
                putInt(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_port_key),
                    port,
                )
            }
        }

        fun getProxyPort(): Int =
            preferences.getInt(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_port_key),
                80,
            )

        fun isValidPortNumber(portNumber: String): Boolean {
            try {
                val number = portNumber.toInt()
                return number in 1..65535
            } catch (e: NumberFormatException) {
                errorLog(logTag, "Invalid number: $portNumber", e)
                return false
            }
        }

        fun setProxyUsername(username: String) {
            preferences.edit {
                putString(
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_username_key),
                    username,
                )
            }
        }

        fun getProxyUsername(): String =
            preferences.getString(
                resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_username_key),
                "",
            ) ?: ""

        fun setProxyPassword(password: String) {
            runEncryptedWrite(context, "Unable to set proxy password") {
                EncryptedPreferences.putString(
                    context,
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_password_key),
                    password,
                )
            }
        }

        fun getProxyPassword(): String =
            runEncrypted(context, "Unable to get proxy password") {
                EncryptedPreferences.getString(
                    context,
                    resources.getString(ee.ria.DigiDoc.network.R.string.main_settings_proxy_password_key),
                )
            }

        fun getLocale(): Locale? {
            val locale = preferences.getString(KEY_LOCALE, null)
            if (locale != null) {
                return getLocale(locale)
            }
            return null
        }

        fun setLocale(locale: Locale?) {
            if (locale == null) {
                preferences.edit { remove(KEY_LOCALE) }
            } else {
                preferences.edit { putString(KEY_LOCALE, locale.language) }
            }
        }

        fun getLibdigidocppVersion(): String = digidoc.version()

        fun getManualProxySettings(): ManualProxy =
            ManualProxy(
                getProxyHost(),
                getProxyPort(),
                getProxyUsername(),
                getProxyPassword(),
            )

        fun getIsCrashSendingAlwaysEnabled(): Boolean = preferences.getBoolean(IS_CRASH_SENDING_ALWAYS_ENABLED, false)

        fun setIsCrashSendingAlwaysEnabled(isEnabled: Boolean) {
            preferences.edit { putBoolean(IS_CRASH_SENDING_ALWAYS_ENABLED, isEnabled) }
        }

        fun getThemeSetting(): ThemeSetting =
            ThemeSetting.fromMode(
                preferences.getString(THEME_SETTING, ThemeSetting.SYSTEM.mode) ?: ThemeSetting.SYSTEM.mode,
            )

        fun setThemeSetting(themeSetting: ThemeSetting) {
            preferences.edit { putString(THEME_SETTING, themeSetting.mode) }
        }

        fun getDoNotShowWrongCanDialog(): Boolean = preferences.getBoolean(DO_NOT_SHOW_WRONG_CAN_DIALOG, false)

        fun setDoNotShowWrongCanDialog(doNotShowAgain: Boolean) {
            preferences.edit { putBoolean(DO_NOT_SHOW_WRONG_CAN_DIALOG, doNotShowAgain) }
        }

        private fun runEncrypted(
            context: Context,
            errorMessage: String,
            operation: () -> String,
        ): String =
            try {
                operation()
            } catch (e: GeneralSecurityException) {
                errorLog(logTag, errorMessage, e)
                showMessage(context, R.string.error_general_client)
                ""
            } catch (e: IOException) {
                errorLog(logTag, errorMessage, e)
                showMessage(context, R.string.error_general_client)
                ""
            }

        private fun runEncryptedWrite(
            context: Context,
            errorMessage: String,
            operation: () -> Unit,
        ) {
            runEncrypted(context, errorMessage) {
                operation()
                ""
            }
        }
    }
