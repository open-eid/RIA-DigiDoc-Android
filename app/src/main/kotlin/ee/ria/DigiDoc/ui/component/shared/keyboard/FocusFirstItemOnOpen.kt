// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.ui.component.shared.keyboard

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

fun Modifier.focusFirstItemOnOpen(enabled: Boolean): Modifier =
    composed {
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(Unit) {
            if (enabled) focusRequester.requestFocus()
        }

        focusRequester(focusRequester)
    }
