// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.viewmodel.shared

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import ee.ria.DigiDoc.common.R
import ee.ria.DigiDoc.common.testfiles.asset.AssetFile
import ee.ria.DigiDoc.common.testfiles.asset.AssetFile.Companion.getResourceFileAsFile
import ee.ria.DigiDoc.configuration.ConfigurationProperty
import ee.ria.DigiDoc.configuration.ConfigurationSignatureVerifierImpl
import ee.ria.DigiDoc.configuration.loader.ConfigurationLoader
import ee.ria.DigiDoc.configuration.loader.ConfigurationLoaderImpl
import ee.ria.DigiDoc.configuration.properties.ConfigurationPropertiesImpl
import ee.ria.DigiDoc.configuration.repository.CentralConfigurationRepositoryImpl
import ee.ria.DigiDoc.configuration.repository.ConfigurationRepository
import ee.ria.DigiDoc.configuration.repository.ConfigurationRepositoryImpl
import ee.ria.DigiDoc.configuration.service.CentralConfigurationServiceImpl
import ee.ria.DigiDoc.cryptolib.Addressee
import ee.ria.DigiDoc.cryptolib.CDOC2Settings
import ee.ria.DigiDoc.cryptolib.CertType
import ee.ria.DigiDoc.cryptolib.CryptoContainer
import ee.ria.DigiDoc.domain.model.ContainerFileOpeningResult
import ee.ria.DigiDoc.domain.repository.fileopening.FileOpeningRepository
import ee.ria.DigiDoc.libdigidoclib.SignedContainer
import ee.ria.DigiDoc.libdigidoclib.domain.model.DataFileInterface
import ee.ria.DigiDoc.libdigidoclib.exceptions.ContainerDataFilesEmptyException
import ee.ria.DigiDoc.libdigidoclib.init.Initialization
import ee.ria.DigiDoc.libdigidoclib.init.LibdigidocLibraryLoader
import ee.ria.DigiDoc.network.mid.dto.response.MobileCreateSignatureProcessStatus
import ee.ria.DigiDoc.network.sid.dto.response.SessionStatusResponseProcessStatus
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import org.mockito.junit.MockitoJUnitRunner
import java.io.File
import java.nio.charset.Charset
import java.nio.file.Files

@RunWith(MockitoJUnitRunner::class)
class SharedContainerViewModelTest {
    @get:Rule
    val instantExecutorRule = InstantTaskExecutorRule()

    private var context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Mock
    lateinit var contentResolver: ContentResolver

    @Mock
    lateinit var fileOpeningRepository: FileOpeningRepository

    private lateinit var viewModel: SharedContainerViewModel

    companion object {
        private lateinit var configurationLoader: ConfigurationLoader
        private lateinit var configurationRepository: ConfigurationRepository

        @JvmStatic
        @BeforeClass
        fun setupOnce() {
            runBlocking {
                try {
                    val context = InstrumentationRegistry.getInstrumentation().targetContext
                    configurationLoader =
                        ConfigurationLoaderImpl(
                            Gson(),
                            CentralConfigurationRepositoryImpl(
                                CentralConfigurationServiceImpl(context, ConfigurationProperty()),
                            ),
                            ConfigurationProperty(),
                            ConfigurationPropertiesImpl(),
                            ConfigurationSignatureVerifierImpl(),
                        )
                    configurationRepository = ConfigurationRepositoryImpl(configurationLoader)
                    LibdigidocLibraryLoader().init(context)
                    Initialization(configurationRepository).init(context)
                } catch (_: Exception) {
                }
            }
        }
    }

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        viewModel = SharedContainerViewModel(context, configurationRepository)
    }

    @Test
    fun sharedContainerViewModel_getContainerDataFile_success() =
        runTest {
            val file = createTempFileWithStringContent("test", "Test content")
            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, file, listOf(file), true)
                }

            val dataFile = signedContainer.getDataFiles().first()

            val result = viewModel.getContainerDataFile(signedContainer, dataFile)

            if (result != null) {
                assertEquals(file.name, result.name)
            }
        }

    @Test
    fun sharedContainerViewModel_getContainerDataFile_returnNull() {
        val file = createTempFileWithStringContent("test", "Test content")
        val signedContainer =
            runBlocking {
                SignedContainer.openOrCreate(context, file, listOf(file), true)
            }

        val dataFile =
            runBlocking {
                signedContainer.getDataFiles().first()
            }

        val result = viewModel.getContainerDataFile(null, dataFile)

        assertNull(result)
    }

    @Test
    fun sharedContainerViewModel_removeSignature_success() =
        runTest {
            val container =
                AssetFile.getResourceFileAsFile(
                    context,
                    "example.asice",
                    ee.ria.DigiDoc.common.R.raw.example,
                )

            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, container, listOf(container), true)
                }

            val signature = signedContainer.getSignatures().first()

            viewModel.removeSignature(signedContainer, signature)

            assertEquals(
                1,
                viewModel.signedContainer.value
                    ?.getSignatures()
                    ?.size,
            )
            assertEquals(1, viewModel.signedContainerContentVersion.value)
        }

    @Test
    fun sharedContainerViewModel_removeSignature_returnSameSignaturesIfRemovingNullSignature() =
        runTest {
            val container =
                AssetFile.getResourceFileAsFile(
                    context,
                    "example.asice",
                    ee.ria.DigiDoc.common.R.raw.example,
                )

            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, container, listOf(container), true)
                }

            viewModel.removeSignature(signedContainer, null)

            assertEquals(
                signedContainer.getSignatures().size,
                viewModel.signedContainer.value
                    ?.getSignatures()
                    ?.size,
            )
        }

    @Test
    fun sharedContainerViewModel_removeSignature_returnNullIfContainerNull() =
        runTest {
            val container =
                AssetFile.getResourceFileAsFile(
                    context,
                    "example.asice",
                    ee.ria.DigiDoc.common.R.raw.example,
                )

            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, container, listOf(container), true)
                }

            val signature = signedContainer.getSignatures().first()

            viewModel.removeSignature(null, signature)

            assertNull(viewModel.signedContainer.value)
        }

    @Test
    fun sharedContainerViewModel_removeContainerDataFile_success() =
        runBlocking {
            val file = createTempFileWithStringContent("test", "Test content")
            val anotherFile = createTempFileWithStringContent("test2", "Another file")
            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, file, listOf(file), true)
                }

            runBlocking {
                SignedContainer.addDataFiles(context, signedContainer, listOf(anotherFile))
            }

            val dataFile = signedContainer.getDataFiles().first()

            viewModel.removeContainerDataFile(signedContainer, dataFile)

            assertEquals(
                1,
                viewModel.signedContainer.value
                    ?.getDataFiles()
                    ?.size,
            )
            assertEquals(1, viewModel.signedContainerContentVersion.value)
        }

    @Test
    fun sharedContainerViewModel_removeCryptoContainerDataFile_success() =
        runTest {
            val file = createTempFileWithStringContent("test", "Test content")
            val anotherFile = createTempFileWithStringContent("test2", "Another file")
            val cryptoContainer =
                CryptoContainer.openOrCreate(
                    context,
                    file,
                    listOf(file, anotherFile),
                    CDOC2Settings(context, configurationRepository),
                )

            viewModel.removeCryptoContainerDataFile(cryptoContainer, anotherFile)

            assertEquals(
                1,
                viewModel.cryptoContainer.value
                    ?.getDataFiles()
                    ?.size,
            )
            assertEquals(1, viewModel.cryptoContainerContentVersion.value)
        }

    @Test
    fun sharedContainerViewModel_removeRecipient_success() =
        runTest {
            val file = createTempFileWithStringContent("test", "Test content")
            val cryptoContainer =
                CryptoContainer.openOrCreate(
                    context,
                    file,
                    listOf(file),
                    CDOC2Settings(context, configurationRepository),
                )
            val recipient = recipient(byteArrayOf(1))
            cryptoContainer.addRecipients(listOf(recipient, recipient(byteArrayOf(2))))

            viewModel.removeRecipient(cryptoContainer, recipient)

            assertEquals(
                1,
                viewModel.cryptoContainer.value
                    ?.getRecipients()
                    ?.size,
            )
            assertEquals(1, viewModel.cryptoContainerContentVersion.value)
        }

    @Test(expected = ContainerDataFilesEmptyException::class)
    fun sharedContainerViewModel_removeContainerDataFile_throwsException() =
        runBlocking {
            val file = createTempFileWithStringContent("test", "Test content")
            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, file, listOf(file), true)
                }

            val dataFile = signedContainer.getDataFiles().first()

            viewModel.removeContainerDataFile(signedContainer, dataFile)
        }

    @Test
    fun sharedContainerViewModel_removeContainerDataFile_returnSameDataFilesIfRemovingNullDataFile() =
        runBlocking {
            val file = createTempFileWithStringContent("test", "Test content")
            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, file, listOf(file), true)
                }

            viewModel.removeContainerDataFile(signedContainer, null)

            assertEquals(
                signedContainer.getDataFiles().size,
                viewModel.signedContainer.value
                    ?.getDataFiles()
                    ?.size,
            )
        }

    @Test
    fun sharedContainerViewModel_removeContainerDataFile_returnNullIfContainerNull() =
        runBlocking {
            val file = createTempFileWithStringContent("test", "Test content")
            val signedContainer =
                runBlocking {
                    SignedContainer.openOrCreate(context, file, listOf(file), true)
                }

            val dataFile = signedContainer.getDataFiles().first()

            viewModel.removeContainerDataFile(null, dataFile)

            assertNull(viewModel.signedContainer.value)
        }

    @Test
    fun sharedContainerViewModel_setSignedSidStatus_success() {
        viewModel.setSignedSidStatus(SessionStatusResponseProcessStatus.OK)

        assertEquals(SessionStatusResponseProcessStatus.OK, viewModel.signedSidStatus.value)
    }

    @Test
    fun sharedContainerViewModel_setSignedMidStatus_success() {
        viewModel.setSignedMidStatus(MobileCreateSignatureProcessStatus.OK)

        assertEquals(MobileCreateSignatureProcessStatus.OK, viewModel.signedMidStatus.value)
    }

    @Test
    fun sharedContainerViewModel_setSignedContainer_success() {
        val uri: Uri = mock()
        val uris = listOf(uri)
        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        viewModel.setSignedContainer(signedContainer)

        assertEquals(signedContainer, viewModel.signedContainer.value)
    }

    @Test
    fun sharedContainerViewModel_setSignedIDCardStatus_successWithTrue() {
        viewModel.setSignedIDCardStatus(true)

        val signedIdCardStatus = viewModel.signedIDCardStatus.value

        if (signedIdCardStatus != null) {
            assertTrue(signedIdCardStatus)
        } else {
            fail("signedIDCardStatus is null")
        }
    }

    @Test
    fun sharedContainerViewModel_setSignedIDCardStatus_successWithFalse() {
        viewModel.setSignedIDCardStatus(false)

        val signedIdCardStatus = viewModel.signedIDCardStatus.value

        if (signedIdCardStatus != null) {
            assertFalse(signedIdCardStatus)
        } else {
            fail("signedIDCardStatus is null")
        }
    }

    @Test
    fun sharedContainerViewModel_removeLastContainer_success() {
        val uris = listOf(mock(Uri::class.java))

        runBlocking {
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)).thenReturn(
                SignedContainer(context),
            )
        }

        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        viewModel.setSignedContainer(signedContainer)

        viewModel.removeLastContainer()

        assertTrue(viewModel.nestedContainers.isEmpty())
    }

    @Test
    fun sharedContainerViewModel_removeLastContainer_noExceptionWithEmptyContainerList() {
        viewModel.removeLastContainer()

        assertTrue(viewModel.nestedContainers.isEmpty())
    }

    @Test
    fun sharedContainerViewModel_clearContainers_success() {
        val uris = listOf(mock(Uri::class.java))

        runBlocking {
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)).thenReturn(
                SignedContainer(context),
            )
        }

        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        viewModel.setSignedContainer(signedContainer)

        viewModel.clearContainers()

        assertTrue(viewModel.nestedContainers.isEmpty())
    }

    @Test
    fun sharedContainerViewModel_resetSignedContainer_success() {
        val uri: Uri = mock()
        val uris = listOf(uri)
        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        viewModel.setSignedContainer(signedContainer)

        viewModel.resetSignedContainer()

        assertNull(viewModel.signedContainer.value)
    }

    @Test
    fun sharedContainerViewModel_currentContainer_success() {
        val uris = listOf(mock(Uri::class.java))
        val nestedUris = listOf(mock(Uri::class.java))

        runBlocking {
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)).thenReturn(
                SignedContainer(context),
            )
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, nestedUris, true)).thenReturn(
                SignedContainer(context),
            )
        }

        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        val nestedSignedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, nestedUris, true)
            }

        viewModel.setSignedContainer(signedContainer)
        viewModel.setSignedContainer(nestedSignedContainer)

        assertEquals(nestedSignedContainer, viewModel.currentContainer())
    }

    @Test
    fun sharedContainerViewModel_currentContainer_returnNullWhenContainerListEmpty() {
        val uris = listOf<Uri>()
        val nestedUris = listOf<Uri>()

        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        val nestedSignedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, nestedUris, true)
            }

        viewModel.setSignedContainer(signedContainer)

        assertNull(viewModel.currentContainer())
    }

    @Test
    fun sharedContainerViewModel_isNestedContainer_returnTrue() {
        val uris = listOf(mock(Uri::class.java))
        val nestedUris = listOf(mock(Uri::class.java))

        runBlocking {
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)).thenReturn(
                SignedContainer(context),
            )
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, nestedUris, true)).thenReturn(
                SignedContainer(context),
            )
        }

        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        val nestedSignedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, nestedUris, true)
            }

        viewModel.setSignedContainer(signedContainer)
        viewModel.setSignedContainer(nestedSignedContainer)

        assertTrue(viewModel.isNestedContainer(nestedSignedContainer))
    }

    @Test
    fun sharedContainerViewModel_isNestedContainer_returnFalse() {
        val uris = listOf(mock(Uri::class.java))
        val nestedUris = listOf(mock(Uri::class.java))

        runBlocking {
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)).thenReturn(
                SignedContainer(context),
            )
            `when`(fileOpeningRepository.openOrCreateContainer(context, contentResolver, nestedUris, true)).thenReturn(
                SignedContainer(context),
            )
        }

        val signedContainer =
            runBlocking {
                fileOpeningRepository.openOrCreateContainer(context, contentResolver, uris, true)
            }

        runBlocking {
            fileOpeningRepository.openOrCreateContainer(context, contentResolver, nestedUris, true)
        }

        viewModel.setSignedContainer(signedContainer)

        assertFalse(viewModel.isNestedContainer(signedContainer))
    }

    @Test
    fun sharedContainerViewModel_isNestedContainer_returnFalseForFreshContainerWhenStackClearedFirst() {
        val staleContainer = SignedContainer(context)
        val freshContainer = SignedContainer(context)

        viewModel.setSignedContainer(staleContainer)

        viewModel.clearContainers()
        viewModel.setSignedContainer(freshContainer)

        assertEquals(1, viewModel.nestedContainers.size)
        assertFalse(viewModel.isNestedContainer(freshContainer))
    }

    @Test
    fun sharedContainerViewModel_isNestedContainer_returnTrueForFreshContainerWhenStaleContainerLeftInStack() {
        val staleContainer = SignedContainer(context)
        val freshContainer = SignedContainer(context)

        viewModel.setSignedContainer(staleContainer)
        viewModel.setSignedContainer(freshContainer)

        assertEquals(2, viewModel.nestedContainers.size)
        assertTrue(viewModel.isNestedContainer(freshContainer))
    }

    @Test
    fun sharedContainerViewModel_setSignedContainer_doesNotGrowStackWhenSameContainerIsSetAgain() {
        val signedContainer = SignedContainer(context)

        viewModel.setSignedContainer(signedContainer)
        viewModel.setSignedContainer(signedContainer)

        assertEquals(1, viewModel.nestedContainers.size)
        assertTrue(viewModel.nestedContainers.contains(signedContainer))
        assertFalse(viewModel.isNestedContainer(signedContainer))
    }

    @Test
    fun sharedContainerViewModel_resetSignedContainer_leavesNestedContainerStackPopulated() {
        val signedContainer = SignedContainer(context)

        viewModel.setSignedContainer(signedContainer)
        viewModel.resetSignedContainer()

        assertNull(viewModel.signedContainer.value)
        assertEquals(1, viewModel.nestedContainers.size)
    }

    @Test
    fun sharedContainerViewModel_clearContainers_makesFreshCryptoContainerNonNested() {
        val staleContainer = SignedContainer(context)
        val freshCryptoContainer =
            CryptoContainer(
                context = context,
                file = File.createTempFile("crypto", ".cdoc"),
                dataFiles = arrayListOf(),
                recipients = arrayListOf(),
                decrypted = false,
                encrypted = false,
            )

        viewModel.setSignedContainer(staleContainer)

        viewModel.clearContainers()
        viewModel.setCryptoContainer(freshCryptoContainer)

        assertEquals(1, viewModel.nestedContainers.size)
        assertFalse(viewModel.isNestedContainer(freshCryptoContainer))
    }

    @Test
    fun sharedContainerViewModel_isNestedContainer_returnTrueForFreshCryptoContainerWhenStaleContainerLeftInStack() {
        val staleContainer = SignedContainer(context)
        val freshCryptoContainer =
            CryptoContainer(
                context = context,
                file = File.createTempFile("crypto", ".cdoc"),
                dataFiles = arrayListOf(),
                recipients = arrayListOf(),
                decrypted = false,
                encrypted = false,
            )

        viewModel.setSignedContainer(staleContainer)
        viewModel.setCryptoContainer(freshCryptoContainer)

        assertEquals(2, viewModel.nestedContainers.size)
        assertTrue(viewModel.isNestedContainer(freshCryptoContainer))
    }

    @Test
    fun sharedContainerViewModel_setExternalFileUri_success() =
        runTest {
            val uris = listOf(Uri.parse("content://example/uri"))

            viewModel.setExternalFileUris(uris)

            viewModel.externalFileUris.take(1).collect { collectedUri ->
                assertEquals(collectedUri, uris)
            }
        }

    @Test
    fun sharedContainerViewModel_resetExternalFileUri_success() =
        runTest {
            val uris = listOf(Uri.parse("content://example/uri"))
            viewModel.setExternalFileUris(uris)

            viewModel.resetExternalFileUris()

            viewModel.externalFileUris.take(1).collect { collectedUri ->
                assertEquals(listOf<Uri>(), collectedUri)
            }
        }

    @Test
    fun sharedContainerViewModel_setIsSivaConfirmed_success() {
        viewModel.setIsSivaConfirmed(false)

        assertTrue(viewModel.isSivaConfirmed.value == false)
    }

    @Test
    fun sharedContainerViewModel_resetIsSivaConfirmed_success() {
        viewModel.resetIsSivaConfirmed()

        assertTrue(viewModel.isSivaConfirmed.value == true)
    }

    @Test
    fun sharedContainerViewModel_setAddedFilesCount_success() {
        viewModel.setAddedFilesCount(1)

        assertTrue(viewModel.addedFilesCount.value == 1)
    }

    @Test
    fun sharedContainerViewModel_resetAddedFilesCount_success() {
        viewModel.resetAddedFilesCount()

        assertTrue(viewModel.addedFilesCount.value == 0)
    }

    @Test
    fun sharedContainerViewModel_openContainerDataFile_returnOpenNestedFileResultWhenFileIsContainer() {
        runTest {
            val file =
                getResourceFileAsFile(
                    context,
                    "example_nested_container.asice",
                    R.raw.example_nested_container,
                )

            val signedContainer = SignedContainer.openOrCreate(context, file, listOf(file), true)

            val dataFile = signedContainer.getDataFiles().first()

            val result = viewModel.openContainerDataFile(signedContainer, dataFile, context)
            assertTrue(result is ContainerFileOpeningResult.OpenNestedFile)
        }
    }

    @Test
    fun sharedContainerViewModel_openContainerDataFile_returnOpenWithFileResultWhenFileIsNotAContainer() {
        runTest {
            val file =
                getResourceFileAsFile(
                    context,
                    "example_no_signatures.asice",
                    R.raw.example_no_signatures,
                )

            val signedContainer = SignedContainer.openOrCreate(context, file, listOf(file), true)

            val dataFile = signedContainer.getDataFiles().first()

            val result = viewModel.openContainerDataFile(signedContainer, dataFile, context)
            assertTrue(result is ContainerFileOpeningResult.OpenWithFile)
        }
    }

    @Test
    fun sharedContainerViewModel_openContainerDataFile_returnErrorResultWhenParametersAreNull() {
        val result = viewModel.openContainerDataFile(null, null, context)
        assertTrue(result is ContainerFileOpeningResult.Error)
    }

    @Test
    fun sharedContainerViewModel_openContainerDataFile_returnErrorResultWhenFileDoesntExistInContainer() {
        runTest {
            val mockDataFile = mock(DataFileInterface::class.java)
            `when`(mockDataFile.fileName).thenReturn("missing.txt")

            val file =
                getResourceFileAsFile(
                    context,
                    "example_nested_container.asice",
                    R.raw.example_nested_container,
                )

            val signedContainer = SignedContainer.openOrCreate(context, file, listOf(file), true)

            val result = viewModel.openContainerDataFile(signedContainer, mockDataFile, context)
            assertTrue(result is ContainerFileOpeningResult.Error)
        }
    }

    private fun createTempFileWithStringContent(
        filename: String,
        content: String,
    ): File {
        val tempFile = File.createTempFile(filename, ".txt", context.cacheDir)
        Files.write(tempFile.toPath(), content.toByteArray(Charset.defaultCharset()))
        return tempFile
    }

    private fun recipient(data: ByteArray): Addressee =
        Addressee(
            data = data,
            identifier = "11111111111",
            serialNumber = "11111111111",
            givenName = "Test",
            surname = "Recipient",
            certType = CertType.IDCardType,
            validTo = null,
            concatKDFAlgorithmURI = null,
        )
}
