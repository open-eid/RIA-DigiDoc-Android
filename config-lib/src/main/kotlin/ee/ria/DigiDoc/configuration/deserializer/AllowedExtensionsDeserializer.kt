// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName")

package ee.ria.DigiDoc.configuration.deserializer

import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import ee.ria.DigiDoc.utilsLib.logging.LoggingUtil.Companion.errorLog
import java.lang.reflect.Type

class AllowedExtensionsDeserializer : JsonDeserializer<List<String>?> {
    private val logTag = "AllowedExtensionsDeserializer"

    override fun deserialize(
        json: JsonElement,
        typeOfT: Type,
        context: JsonDeserializationContext,
    ): List<String>? {
        val isStringList =
            json.isJsonArray && json.asJsonArray.all { it.isJsonPrimitive && it.asJsonPrimitive.isString }
        if (!isStringList) {
            errorLog(logTag, "Unable to read allowed extensions: not a list of strings")
            return null
        }

        return json.asJsonArray.map { it.asString }
    }
}
