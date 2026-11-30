// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.ui.component.shared.keyboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager

@Composable
fun rememberOpenedWithKeyboard(): Boolean {
    val inputModeManager = LocalInputModeManager.current
    return remember { inputModeManager.inputMode == InputMode.Keyboard }
}
