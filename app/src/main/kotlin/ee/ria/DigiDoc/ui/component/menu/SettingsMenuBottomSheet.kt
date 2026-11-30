// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName", "FunctionName")

package ee.ria.DigiDoc.ui.component.menu

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.navigation.NavHostController
import ee.ria.DigiDoc.R
import ee.ria.DigiDoc.ui.component.shared.BottomSheetCloseButton
import ee.ria.DigiDoc.ui.component.shared.keyboard.closeOnEscape
import ee.ria.DigiDoc.ui.component.shared.keyboard.focusFirstItemOnOpen
import ee.ria.DigiDoc.ui.component.shared.keyboard.rememberOpenedWithKeyboard
import ee.ria.DigiDoc.ui.theme.Dimensions.SPadding
import ee.ria.DigiDoc.utils.Route
import kotlinx.coroutines.launch

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsMenuBottomSheet(
    modifier: Modifier = Modifier,
    navController: NavHostController,
    isBottomSheetVisible: MutableState<Boolean> = mutableStateOf(false),
    @StringRes firstButtonStringRes: Int = R.string.main_settings_menu_language,
    @StringRes secondButtonStringRes: Int = R.string.main_settings_menu_appearance,
    @StringRes thirdButtonStringRes: Int = R.string.main_settings_menu_advanced,
    @StringRes firstButtonStringResContentDescription: Int = R.string.main_settings_menu_language,
    @StringRes secondButtonStringResContentDescription: Int = R.string.main_settings_menu_appearance,
    @StringRes thirdButtonStringResContentDescription: Int = R.string.main_settings_menu_advanced,
    @DrawableRes firstButtonIcon: Int = R.drawable.ic_m3_chat_bubble_48dp_wght400,
    @DrawableRes secondButtonIcon: Int = R.drawable.ic_m3_invert_colors_48dp_wght400,
    @DrawableRes thirdButtonIcon: Int = R.drawable.ic_m3_tune_48dp_wght400,
    firstButtonClick: (() -> Unit)? = null,
    secondButtonClick: (() -> Unit)? = null,
    thirdButtonClick: (() -> Unit)? = null,
    isFirstButtonVisible: Boolean = true,
    isSecondButtonVisible: Boolean = true,
    isThirdButtonVisible: Boolean = true,
    testTag: String = "menuSettingsBottomSheet",
    firstButtonTestTag: String = "menuSettingsLanguageButton",
    secondButtonTestTag: String = "menuSettingsAppearanceButton",
    thirdButtonTestTag: String = "menuSettingsAdvancedButton",
) {
    if (isBottomSheetVisible.value) {
        val firstButtonClick =
            firstButtonClick ?: {
                isBottomSheetVisible.value = false
                navController.navigate(
                    Route.SettingsLanguageChooser.route,
                )
            }
        val secondButtonClick =
            secondButtonClick ?: {
                isBottomSheetVisible.value = false
                navController.navigate(
                    Route.SettingsThemeChooser.route,
                )
            }
        val thirdButtonClick =
            thirdButtonClick ?: {
                isBottomSheetVisible.value = false
                navController.navigate(
                    Route.Settings.route,
                )
            }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val isOpenedWithKeyboard = rememberOpenedWithKeyboard()
        val scope = rememberCoroutineScope()
        val closeSheet: () -> Unit = {
            scope.launch { sheetState.hide() }.invokeOnCompletion {
                if (!sheetState.isVisible) {
                    isBottomSheetVisible.value =
                        false
                }
            }
        }
        ModalBottomSheet(
            modifier = modifier.closeOnEscape(closeSheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = { isBottomSheetVisible.value = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .semantics {
                            testTagsAsResourceId = true
                        }.testTag(testTag)
                        .focusFirstItemOnOpen(enabled = isOpenedWithKeyboard)
                        .padding(SPadding),
            ) {
                if (isOpenedWithKeyboard) {
                    BottomSheetCloseButton(onClose = closeSheet)
                }
                ThreeButtonMenu(
                    modifier = modifier,
                    firstButtonStringRes = firstButtonStringRes,
                    secondButtonStringRes = secondButtonStringRes,
                    thirdButtonStringRes = thirdButtonStringRes,
                    firstButtonStringResContentDescription = firstButtonStringResContentDescription,
                    secondButtonStringResContentDescription = secondButtonStringResContentDescription,
                    thirdButtonStringResContentDescription = thirdButtonStringResContentDescription,
                    firstButtonIcon = firstButtonIcon,
                    secondButtonIcon = secondButtonIcon,
                    thirdButtonIcon = thirdButtonIcon,
                    firstButtonClick = firstButtonClick,
                    secondButtonClick = secondButtonClick,
                    thirdButtonClick = thirdButtonClick,
                    isFirstButtonVisible = isFirstButtonVisible,
                    isSecondButtonVisible = isSecondButtonVisible,
                    isThirdButtonVisible = isThirdButtonVisible,
                    firstButtonTestTag = firstButtonTestTag,
                    secondButtonTestTag = secondButtonTestTag,
                    thirdButtonTestTag = thirdButtonTestTag,
                )
            }
        }
    }
}
