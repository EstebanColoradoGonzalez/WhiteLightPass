package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.SourceTree
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

/** A folder of shared-test-cases/vault-file. FORMAT.md explains its files. */
class SharedVaultCase private constructor(
    folder: File,
) {
    private val content = Json.parseToJsonElement(File(folder, "case.json").readText()).jsonObject

    val name: String = folder.name
    val copy: ByteArray = File(folder, "vault.wlp").readBytes()
    val opensWith = texts("opensWith")
    val doesNotOpenWith = texts("doesNotOpenWith")
    val header: JsonObject = content.getValue("header").jsonObject
    val changes: JsonArray = content.getValue("changes").jsonArray
    val alterations = content.getValue("alterations").jsonArray.map { Alteration(it.jsonObject) }

    private fun texts(name: String) = content.getValue(name).jsonArray.map { it.jsonPrimitive.content }

    class Alteration(
        content: JsonObject,
    ) {
        val name = content.getValue("name").jsonPrimitive.content
        val position = content.getValue("position").jsonPrimitive.int
        val value =
            content
                .getValue("value")
                .jsonPrimitive.content
                .hexToByteArray()
        val recalculateChecksum = content.getValue("recalculateChecksum").jsonPrimitive.boolean
        val expected = content.getValue("expected").jsonPrimitive.content
    }

    companion object {
        fun all(): List<SharedVaultCase> =
            SourceTree.sharedVaultCases
                .listFiles { file -> file.isDirectory }
                .orEmpty()
                .map(::SharedVaultCase)
    }
}
