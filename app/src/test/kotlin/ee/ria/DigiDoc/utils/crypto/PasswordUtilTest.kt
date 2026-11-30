// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.utils.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordUtilTest {
    @Test
    fun passwordUtil_isPasswordValid_returnsTrueWithValidPassword() {
        assertTrue(PasswordUtil.isPasswordValid("Abcdefghij1234567890"))
    }

    @Test
    fun passwordUtil_isPasswordValid_returnsTrueWithMaximumLength() {
        assertTrue(PasswordUtil.isPasswordValid("Aa1" + "x".repeat(61)))
    }

    @Test
    fun passwordUtil_isPasswordValid_returnsFalseWhenTooShort() {
        assertFalse(PasswordUtil.isPasswordValid("Abcdefghij123456789"))
    }

    @Test
    fun passwordUtil_isPasswordValid_returnsFalseWhenTooLong() {
        assertFalse(PasswordUtil.isPasswordValid("Aa1" + "x".repeat(62)))
    }

    @Test
    fun passwordUtil_isPasswordValid_returnsFalseWhenMissingDigit() {
        assertFalse(PasswordUtil.isPasswordValid("Abcdefghijklmnopqrst"))
    }

    @Test
    fun passwordUtil_isPasswordValid_returnsFalseWhenMissingUppercase() {
        assertFalse(PasswordUtil.isPasswordValid("abcdefghij1234567890"))
    }

    @Test
    fun passwordUtil_isPasswordValid_returnsFalseWhenMissingLowercase() {
        assertFalse(PasswordUtil.isPasswordValid("ABCDEFGHIJ1234567890"))
    }

    @Test
    fun passwordUtil_isPasswordValid_returnsFalseWithEmptyPassword() {
        assertFalse(PasswordUtil.isPasswordValid(""))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsEmptyListWithValidPassword() {
        assertEquals(emptyList<PasswordRequirement>(), PasswordUtil.unmetRequirements("Abcdefghij1234567890"))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsAllRequirementsWithEmptyPassword() {
        assertEquals(PasswordRequirement.entries, PasswordUtil.unmetRequirements(""))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsOnlyLengthWhenTooShort() {
        assertEquals(listOf(PasswordRequirement.LENGTH), PasswordUtil.unmetRequirements("Abcdefghij123456789"))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsOnlyLengthWhenTooLong() {
        assertEquals(listOf(PasswordRequirement.LENGTH), PasswordUtil.unmetRequirements("Aa1" + "x".repeat(62)))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsOnlyNumberWhenMissingDigit() {
        assertEquals(listOf(PasswordRequirement.NUMBER), PasswordUtil.unmetRequirements("Abcdefghijklmnopqrst"))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsOnlyUppercaseWhenMissingUppercase() {
        assertEquals(listOf(PasswordRequirement.UPPERCASE), PasswordUtil.unmetRequirements("abcdefghij1234567890"))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsOnlyLowercaseWhenMissingLowercase() {
        assertEquals(listOf(PasswordRequirement.LOWERCASE), PasswordUtil.unmetRequirements("ABCDEFGHIJ1234567890"))
    }

    @Test
    fun passwordUtil_unmetRequirements_returnsEveryMissingRequirementInOrder() {
        assertEquals(
            listOf(PasswordRequirement.LENGTH, PasswordRequirement.NUMBER, PasswordRequirement.UPPERCASE),
            PasswordUtil.unmetRequirements("abc"),
        )
    }
}
