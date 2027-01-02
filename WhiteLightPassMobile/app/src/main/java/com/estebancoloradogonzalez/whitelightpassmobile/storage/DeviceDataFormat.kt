package com.estebancoloradogonzalez.whitelightpassmobile.storage

import com.estebancoloradogonzalez.whitelightpassmobile.AccessState
import com.estebancoloradogonzalez.whitelightpassmobile.ConnectionState
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import java.util.UUID

/** The device data as JSON. Names and values are those of EST-42. */
internal object DeviceDataFormat {
    private const val ACCESS_STATE = "accessState"
    private const val CONNECTION_STATE = "connectionState"
    private const val LOCK_MINUTES = "lockMinutes"
    private const val CLEAR_SECONDS = "clearSeconds"
    private const val HAS_CLIPBOARD_TO_CLEAR = "hasClipboardToClear"
    private const val CONFIRMED_PROTECTION_ID = "confirmedProtectionId"
    private const val CONFIRMED_PROTECTION_NUMBER = "confirmedProtectionNumber"
    private const val UNADOPTED_PROTECTION_NUMBER = "unadoptedProtectionNumber"
    private const val PENDING_CHANGE_IDS = "pendingChangeIds"

    private val lockMinutesRange = 1..30
    private val clearSecondsRange = 10..60

    private val accessStates =
        mapOf(
            "NO_VAULT" to AccessState.NO_VAULT,
            "LOCKED" to AccessState.LOCKED,
            "OPEN" to AccessState.OPEN,
            "TAMPERED_COPY" to AccessState.TAMPERED_COPY,
            "REMOVING" to AccessState.REMOVING,
        )

    private val connectionStates =
        mapOf(
            "DISCONNECTED" to ConnectionState.DISCONNECTED,
            "CONNECTED" to ConnectionState.CONNECTED,
            "AWAITING_PROTECTION" to ConnectionState.AWAITING_PROTECTION,
            "CLOUD_TAMPERED" to ConnectionState.CLOUD_TAMPERED,
            "CLOUD_COPY_MISSING" to ConnectionState.CLOUD_COPY_MISSING,
        )

    private val json = Json { prettyPrint = true }

    fun write(data: DeviceData): ByteArray {
        // An open vault is saved as locked: after a sudden end, it is (domain model, 2.5).
        val saved = if (data.accessState == AccessState.OPEN) AccessState.LOCKED else data.accessState
        val content =
            buildJsonObject {
                put(ACCESS_STATE, JsonPrimitive(nameOf(saved, accessStates)))
                put(CONNECTION_STATE, JsonPrimitive(nameOf(data.connectionState, connectionStates)))
                put(LOCK_MINUTES, JsonPrimitive(data.lockMinutes))
                put(CLEAR_SECONDS, JsonPrimitive(data.clearSeconds))
                put(HAS_CLIPBOARD_TO_CLEAR, JsonPrimitive(data.hasClipboardToClear))
                put(CONFIRMED_PROTECTION_ID, JsonPrimitive(data.confirmedProtectionId?.toString()))
                put(CONFIRMED_PROTECTION_NUMBER, JsonPrimitive(data.confirmedProtectionNumber?.toLong()))
                put(UNADOPTED_PROTECTION_NUMBER, JsonPrimitive(data.unadoptedProtectionNumber?.toLong()))
                put(PENDING_CHANGE_IDS, JsonArray(data.pendingChangeIds.map { JsonPrimitive(it.toString()) }))
            }
        return json.encodeToString(JsonObject.serializer(), content).toByteArray(Charsets.UTF_8)
    }

    /** Reads the data, or answers null if they are not understood. */
    fun read(bytes: ByteArray): DeviceData? =
        try {
            val content = json.parseToJsonElement(bytes.decodeToString()) as? JsonObject
            content?.let(::readMembers)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: NoSuchElementException) {
            null
        }

    private fun readMembers(content: JsonObject) =
        DeviceData(
            accessState = accessStates.getValue(textOf(content.getValue(ACCESS_STATE))),
            connectionState = connectionStates.getValue(textOf(content.getValue(CONNECTION_STATE))),
            lockMinutes = readWithin(content.getValue(LOCK_MINUTES), lockMinutesRange),
            clearSeconds = readWithin(content.getValue(CLEAR_SECONDS), clearSecondsRange),
            hasClipboardToClear =
                requireNotNull(
                    numberOrBoolean(content.getValue(HAS_CLIPBOARD_TO_CLEAR)).booleanOrNull,
                ),
            confirmedProtectionId = readOptional(content.getValue(CONFIRMED_PROTECTION_ID), ::readUuid),
            confirmedProtectionNumber = readOptional(content.getValue(CONFIRMED_PROTECTION_NUMBER), ::readUnsigned),
            unadoptedProtectionNumber = readOptional(content.getValue(UNADOPTED_PROTECTION_NUMBER), ::readUnsigned),
            pendingChangeIds = requireNotNull(content.getValue(PENDING_CHANGE_IDS) as? JsonArray).map(::readUuid),
        )

    private fun <T> nameOf(
        state: T,
        names: Map<String, T>,
    ) = names.entries.first { it.value == state }.key

    private fun textOf(element: JsonElement): String {
        require(element is JsonPrimitive && element.isString) { "It is not a text" }
        return element.content
    }

    private fun numberOrBoolean(element: JsonElement): JsonPrimitive {
        require(element is JsonPrimitive && !element.isString) { "It is a text" }
        return element
    }

    private fun <T> readOptional(
        element: JsonElement,
        read: (JsonElement) -> T,
    ): T? = if (element == JsonNull) null else read(element)

    private fun readUuid(element: JsonElement): UUID = UUID.fromString(textOf(element))

    private fun readUnsigned(element: JsonElement) = numberOrBoolean(element).content.toUInt()

    private fun readWithin(
        element: JsonElement,
        range: IntRange,
    ) = numberOrBoolean(element).content.toInt().also { require(it in range) { "Out of range" } }
}
