// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.viewmodel.shared

import android.content.Context
import android.webkit.URLUtil
import ee.ria.DigiDoc.configuration.provider.ConfigurationProvider
import ee.ria.DigiDoc.configuration.repository.ConfigurationRepository
import ee.ria.DigiDoc.domain.model.ContainerFileOpeningResult
import ee.ria.DigiDoc.libdigidoclib.SignedContainer
import ee.ria.DigiDoc.libdigidoclib.domain.model.DataFileInterface
import ee.ria.DigiDoc.libdigidoclib.domain.model.SignatureInterface
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.MockedStatic
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.mockito.junit.MockitoJUnitRunner
import org.mockito.kotlin.mock
import java.io.File

@RunWith(MockitoJUnitRunner::class)
class SharedContainerViewModelTest {
    @Mock
    private lateinit var context: Context

    @Mock
    private lateinit var configurationRepository: ConfigurationRepository

    @Mock
    private lateinit var signedContainer: SignedContainer

    @Mock
    private lateinit var signature: SignatureInterface

    @Mock
    private lateinit var dataFile: DataFileInterface

    private lateinit var viewModel: SharedContainerViewModel

    private lateinit var urlUtil: MockedStatic<URLUtil>

    @Before
    fun setUp() {
        urlUtil = mockStatic(URLUtil::class.java)
        viewModel = SharedContainerViewModel(context, configurationRepository)
    }

    @After
    fun tearDown() {
        urlUtil.close()
    }

    @Test
    fun removeSignature_bumpsContentVersionAndKeepsSameContainer() =
        runTest {
            viewModel.setSignedContainer(signedContainer)

            viewModel.removeSignature(signedContainer, signature)

            verify(signedContainer).removeSignature(signature)
            assertSame(signedContainer, viewModel.signedContainer.value)
            assertEquals(1, viewModel.signedContainerContentVersion.value)
        }

    @Test
    fun removeSignature_bumpsContentVersionOnEveryRemoval() =
        runTest {
            viewModel.setSignedContainer(signedContainer)

            viewModel.removeSignature(signedContainer, signature)
            viewModel.removeSignature(signedContainer, signature)

            assertEquals(2, viewModel.signedContainerContentVersion.value)
        }

    @Test
    fun removeContainerDataFile_bumpsContentVersionAndKeepsSameContainer() =
        runTest {
            viewModel.setSignedContainer(signedContainer)

            viewModel.removeContainerDataFile(signedContainer, dataFile)

            verify(signedContainer).removeDataFile(dataFile)
            assertSame(signedContainer, viewModel.signedContainer.value)
            assertEquals(1, viewModel.signedContainerContentVersion.value)
        }

    @Test
    fun openContainerDataFile_returnsExtensionNotAllowedWithoutExtractingTheFile() {
        allowExtensions("pdf")
        `when`(dataFile.fileName).thenReturn("file.exe")

        val result = viewModel.openContainerDataFile(signedContainer, dataFile, context)

        assertEquals(ContainerFileOpeningResult.ExtensionNotAllowed, result)
        verifyNoInteractions(signedContainer)
    }

    @Test
    fun openContainerDataFile_continuesWhenExtensionIsAllowed() {
        allowExtensions("pdf")
        `when`(dataFile.fileName).thenReturn("file.pdf")

        val result = viewModel.openContainerDataFile(null, dataFile, context)

        assertTrue(result is ContainerFileOpeningResult.Error)
    }

    @Test
    fun openCryptoContainerDataFile_returnsExtensionNotAllowedBeforeReadingTheContainer() {
        allowExtensions("pdf")

        val result = viewModel.openCryptoContainerDataFile(null, File("file.exe"))

        assertEquals(ContainerFileOpeningResult.ExtensionNotAllowed, result)
    }

    @Test
    fun openCryptoContainerDataFile_continuesWhenExtensionIsAllowed() {
        allowExtensions("pdf")

        val result = viewModel.openCryptoContainerDataFile(null, File("file.pdf"))

        assertTrue(result is ContainerFileOpeningResult.Error)
    }

    private fun allowExtensions(vararg extensions: String) {
        val configuration = mock<ConfigurationProvider>()
        `when`(configuration.allowedExtensions).thenReturn(extensions.toList())
        `when`(configurationRepository.getConfiguration()).thenReturn(configuration)
    }
}
