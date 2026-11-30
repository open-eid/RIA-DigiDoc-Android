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
import ee.ria.DigiDoc.R
import ee.ria.DigiDoc.ui.component.shared.BottomSheetCloseButton
import ee.ria.DigiDoc.ui.component.shared.keyboard.closeOnEscape
import ee.ria.DigiDoc.ui.component.shared.keyboard.focusFirstItemOnOpen
import ee.ria.DigiDoc.ui.component.shared.keyboard.rememberOpenedWithKeyboard
import ee.ria.DigiDoc.ui.theme.Dimensions.SPadding
import kotlinx.coroutines.launch

// Menu component for the bottom sheet (Open document, add more files, sign document and encrypt document)
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OpenMenuBottomSheet(
    modifier: Modifier = Modifier,
    isBottomSheetVisible: MutableState<Boolean> = mutableStateOf(false),
    @StringRes firstButtonStringRes: Int = R.string.main_menu_add_file,
    @StringRes secondButtonStringRes: Int = R.string.main_menu_recent_documents,
    @StringRes firstButtonStringResContentDescription: Int = R.string.main_menu_add_file_accessibility,
    @StringRes secondButtonStringResContentDescription: Int = R.string.main_menu_recent_documents_accessibility,
    @DrawableRes firstButtonIcon: Int = R.drawable.ic_m3_attach_file_48dp_wght400,
    @DrawableRes secondButtonIcon: Int = R.drawable.ic_m3_folder_48dp_wght400,
    firstButtonClick: () -> Unit = {},
    secondButtonClick: () -> Unit = {},
    testTag: String = "menuOpenBottomSheet",
    firstButtonTestTag: String = "menuOpenAddFileButton",
    secondButtonTestTag: String = "menuOpenRecentDocumentsButton",
) {
    if (isBottomSheetVisible.value) {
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
                TwoButtonMenu(
                    modifier = modifier,
                    firstButtonStringRes = firstButtonStringRes,
                    secondButtonStringRes = secondButtonStringRes,
                    firstButtonStringResContentDescription = firstButtonStringResContentDescription,
                    secondButtonStringResContentDescription = secondButtonStringResContentDescription,
                    firstButtonIcon = firstButtonIcon,
                    secondButtonIcon = secondButtonIcon,
                    firstButtonClick = firstButtonClick,
                    secondButtonClick = secondButtonClick,
                    firstButtonTestTag = firstButtonTestTag,
                    secondButtonTestTag = secondButtonTestTag,
                )
            }
        }
    }
}
