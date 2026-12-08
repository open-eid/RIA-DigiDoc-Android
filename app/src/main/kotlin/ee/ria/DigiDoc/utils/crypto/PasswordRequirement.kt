// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.utils.crypto

import ee.ria.DigiDoc.common.Constant.Crypto.PASSWORD_MAXIMUM_LENGTH
import ee.ria.DigiDoc.common.Constant.Crypto.PASSWORD_MINIMUM_LENGTH

enum class PasswordRequirement(
    val isMet: (String) -> Boolean,
) {
    LENGTH({ password -> password.length in PASSWORD_MINIMUM_LENGTH..PASSWORD_MAXIMUM_LENGTH }),
    NUMBER({ password -> password.any { it.isDigit() } }),
    UPPERCASE({ password -> password.any { it.isUpperCase() } }),
    LOWERCASE({ password -> password.any { it.isLowerCase() } }),
}
