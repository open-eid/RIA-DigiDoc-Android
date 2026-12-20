// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.viewmodel.shared

import ee.ria.DigiDoc.domain.preferences.DataStore
import ee.ria.DigiDoc.domain.service.IdCardService
import ee.ria.DigiDoc.smartcardreader.nfc.NfcSmartCardReaderManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock

class SharedMyEidViewModelTest {
    private lateinit var viewModel: SharedMyEidViewModel

    @Before
    fun setUp() {
        viewModel = SharedMyEidViewModel(mock<IdCardService>(), mock<NfcSmartCardReaderManager>(), mock<DataStore>())
    }

    @Test
    fun sharedMyEidViewModel_isNewPinPartOfBirthDate_returnTrueForFullBirthDateInEveryFormat() {
        listOf("08011980", "19800108", "080180").forEach { pin ->
            assertTrue(pin, viewModel.isNewPinPartOfBirthDate(pin.encodeToByteArray(), TEST_PERSONAL_CODE))
        }
    }

    @Test
    fun sharedMyEidViewModel_isNewPinPartOfBirthDate_returnTrueForPartOfBirthDateInEveryFormat() {
        listOf("0119", "9800", "0180").forEach { pin ->
            assertTrue(pin, viewModel.isNewPinPartOfBirthDate(pin.encodeToByteArray(), TEST_PERSONAL_CODE))
        }
    }

    @Test
    fun sharedMyEidViewModel_isNewPinPartOfBirthDate_returnTrueForBirthDateInTwoThousands() {
        listOf("01012000", "20000101", "010100").forEach { pin ->
            assertTrue(pin, viewModel.isNewPinPartOfBirthDate(pin.encodeToByteArray(), "60001019906"))
        }
    }

    @Test
    fun sharedMyEidViewModel_isNewPinPartOfBirthDate_returnFalseForDateOtherThanBirthDate() {
        listOf("090180", "070180", "19800109", "09011980").forEach { pin ->
            assertFalse(pin, viewModel.isNewPinPartOfBirthDate(pin.encodeToByteArray(), TEST_PERSONAL_CODE))
        }
    }

    @Test
    fun sharedMyEidViewModel_isNewPinPartOfBirthDate_returnFalseWhenBirthDateCannotBeRead() {
        listOf("08702314793", "39002310000", "170290-12345", "-").forEach { personalCode ->
            assertFalse(personalCode, viewModel.isNewPinPartOfBirthDate("1990".encodeToByteArray(), personalCode))
        }
    }

    @Test
    fun sharedMyEidViewModel_getDateOfBirth_returnNullWhenBirthDateCannotBeRead() {
        listOf("08702314793", "39002310000", "170290-12345", "-", "").forEach { personalCode ->
            assertTrue(personalCode, viewModel.getDateOfBirth(personalCode) == null)
        }
    }

    private companion object {
        const val TEST_PERSONAL_CODE = "38001085718"
    }
}
