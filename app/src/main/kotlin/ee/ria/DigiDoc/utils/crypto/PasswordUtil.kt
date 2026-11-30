// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.utils.crypto

object PasswordUtil {
    fun unmetRequirements(password: String): List<PasswordRequirement> =
        PasswordRequirement.entries.filterNot { it.isMet(password) }

    fun isPasswordValid(password: String): Boolean = unmetRequirements(password).isEmpty()
}
