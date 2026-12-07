// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName", "FunctionName")

package ee.ria.DigiDoc

import android.content.Context
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.google.firebase.Firebase
import com.google.firebase.crashlytics.crashlytics
import dagger.hilt.android.AndroidEntryPoint
import ee.ria.DigiDoc.domain.model.theme.ThemeSetting
import ee.ria.DigiDoc.domain.preferences.DataStore
import ee.ria.DigiDoc.fragment.RootFragment
import ee.ria.DigiDoc.fragment.UnsupportedVersionFragment
import ee.ria.DigiDoc.init.LibrarySetup
import ee.ria.DigiDoc.manager.ActivityManager
import ee.ria.DigiDoc.root.RootChecker
import ee.ria.DigiDoc.ui.theme.RIADigiDocTheme
import ee.ria.DigiDoc.utils.WebEidUriUtil
import ee.ria.DigiDoc.utils.locale.LocaleUtil
import ee.ria.DigiDoc.utils.locale.LocaleUtilImpl
import ee.ria.DigiDoc.utils.secure.SecureUtil
import ee.ria.DigiDoc.utilsLib.R.string.main_diagnostics_logging_key
import ee.ria.DigiDoc.utilsLib.R.string.main_diagnostics_logging_running_key
import ee.ria.DigiDoc.utilsLib.file.FileUtil.getExternalFileUris
import ee.ria.DigiDoc.utilsLib.file.FileUtil.getLogsDirectory
import ee.ria.DigiDoc.utilsLib.locale.LocaleUtil.getLocale
import ee.ria.DigiDoc.utilsLib.logging.LoggingUtil
import ee.ria.DigiDoc.viewmodel.UnsupportedVersionViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.logging.Logger
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var librarySetup: LibrarySetup

    @Inject
    lateinit var dataStore: DataStore

    @Inject
    lateinit var fileTypeSetup: FileTypeSetup

    @Inject
    lateinit var activityManager: ActivityManager

    @Inject
    lateinit var rootChecker: RootChecker

    @Inject
    lateinit var localeUtil: LocaleUtil

    @Inject
    lateinit var loggingUtil: LoggingUtil

    @Inject
    lateinit var secureUtil: SecureUtil

    private val unsupportedVersionViewModel: UnsupportedVersionViewModel by viewModels()

    private val logTag = "MainActivity"

    private var isAppReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super<ComponentActivity>.onCreate(savedInstanceState)

        val isDebug = BuildConfig.BUILD_TYPE.contentEquals("debug")

        if (!isDebug) {
            secureUtil.markAsSecure(this)
        }

        installSplashScreen().setKeepOnScreenCondition {
            !isAppReady
        }

        enableEdgeToEdge()

        val useDarkMode =
            if (isSystemModeEnabled(dataStore) == true) {
                null
            } else {
                isDarkModeEnabled(dataStore)
            }

        if (rootChecker.isRooted()) {
            isAppReady = true
            setContent {
                RIADigiDocTheme(darkTheme = useDarkMode) {
                    BlockingScreenLocale {
                        RootFragment()
                    }
                }
            }
            return
        }

        val componentClassName = this.javaClass.name

        val externalFileUris = if (savedInstanceState == null) getExternalFileUris(intent) else emptyList()
        val locale = dataStore.getLocale() ?: getLocale("en")
        val webEidUri = intent.data?.takeIf { WebEidUriUtil.isWebEidUri(it) }

        localeUtil.updateLocale(applicationContext, locale)

        // Observe if activity needs to be recreated for changes to take effect (eg. Settings)
        activityManager.shouldRecreateActivity.observe(this) { shouldRecreate ->
            if (shouldRecreate) {
                activityManager.setShouldRecreateActivity(false)
                activityManager.recreateActivity(this)
            }
        }

        Firebase.crashlytics.isCrashlyticsCollectionEnabled = false

        activityManager.shouldResetLogging.observe(this) { shouldResetLogging ->
            if (shouldResetLogging && !isDebug) {
                activityManager.setShouldResetLogging(false)
                loggingUtil.handleOneTimeLogging(this)
                LoggingUtil.resetLogs(getLogsDirectory(this))
            }
        }

        val sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        val isDiagnosticsLoggingEnabled = sharedPreferences.getBoolean(getString(main_diagnostics_logging_key), false)
        val isDiagnosticsLoggingRunning =
            sharedPreferences.getBoolean(
                getString(main_diagnostics_logging_running_key),
                false,
            )
        val isLoggingEnabled = isDebug || (isDiagnosticsLoggingEnabled && isDiagnosticsLoggingRunning)
        lifecycleScope.launch {
            try {
                LoggingUtil.initialize(
                    applicationContext,
                    Logger.getLogger(MainActivity::class.java.name),
                    isLoggingEnabled,
                )
                fileTypeSetup.initializeApplicationFileTypesAssociation(componentClassName)
                librarySetup.setupLibraries(applicationContext, isLoggingEnabled)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                LoggingUtil.errorLog(logTag, "Unable to complete application setup", t)
            } finally {
                isAppReady = true
            }

            val isAppVersionUnsupported =
                unsupportedVersionViewModel.isAppVersionUnsupported(
                    "${BuildConfig.VERSION_NAME}.${BuildConfig.VERSION_CODE}",
                )
            setContent {
                RIADigiDocTheme(darkTheme = useDarkMode) {
                    if (isAppVersionUnsupported) {
                        BlockingScreenLocale {
                            UnsupportedVersionFragment()
                        }
                    } else {
                        RIADigiDocAppScreen(
                            externalFileUris = externalFileUris,
                            webEidUri = webEidUri,
                        )
                    }
                }
            }
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        // Instantiating here manually, as "attachBaseContext" runs before Hilt
        val localeUtilImpl = LocaleUtilImpl()
        val language = localeUtilImpl.getPreferredLanguage(newBase)
        val localizedContext = newBase?.let { localeUtilImpl.updateLocale(it, getLocale(language)) }
        super.attachBaseContext(localizedContext)
    }

    @Composable
    private fun BlockingScreenLocale(content: @Composable () -> Unit) {
        val localizedContext =
            remember {
                localeUtil.createLocalizedContext(
                    this,
                    dataStore.getLocale(),
                    Resources.getSystem().configuration.locales,
                )
            }
        CompositionLocalProvider(
            LocalContext provides localizedContext,
            LocalResources provides localizedContext.resources,
            content = content,
        )
    }

    private fun isSystemModeEnabled(dataStore: DataStore): Boolean = dataStore.getThemeSetting() == ThemeSetting.SYSTEM

    private fun isDarkModeEnabled(dataStore: DataStore): Boolean = dataStore.getThemeSetting() == ThemeSetting.DARK
}
