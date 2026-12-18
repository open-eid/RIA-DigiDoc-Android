// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.configuration.extensions

import ee.ria.DigiDoc.common.Constant.ALL_CONTAINER_EXTENSIONS
import ee.ria.DigiDoc.configuration.repository.ConfigurationRepository
import ee.ria.DigiDoc.configuration.utils.Constant.DEFAULT_ALLOWED_EXTENSIONS
import ee.ria.DigiDoc.utilsLib.file.FileUtil.sanitizeString
import java.io.File

fun ConfigurationRepository.isFileOpeningAllowed(fileName: String): Boolean {
    val allowedExtensions = getConfiguration()?.allowedExtensions ?: DEFAULT_ALLOWED_EXTENSIONS
    val fileExtension = File(sanitizeString(fileName, "")).extension

    return (ALL_CONTAINER_EXTENSIONS + allowedExtensions).any { it.equals(fileExtension, ignoreCase = true) }
}
