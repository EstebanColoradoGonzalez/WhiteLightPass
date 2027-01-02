package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import com.estebancoloradogonzalez.whitelightpassmobile.history.Change
import com.estebancoloradogonzalez.whitelightpassmobile.history.ChangeType
import com.estebancoloradogonzalez.whitelightpassmobile.history.ErasedValue
import com.estebancoloradogonzalez.whitelightpassmobile.history.Field
import com.estebancoloradogonzalez.whitelightpassmobile.history.FieldValue
import com.estebancoloradogonzalez.whitelightpassmobile.history.History
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.nullable
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import java.nio.charset.CharacterCodingException
import java.util.UUID

/** The history as the JSON of FORMAT.md. Names and values are those of EST-41. */
internal object ContentFormat {
    private const val PADDING_CHARACTER = '0'

    // What follows the padding: its closing quote and the end of the object.
    private const val ENDING = "\"}"

    private val typeNames =
        mapOf(
            ChangeType.CREATE to "CREATE",
            ChangeType.UPDATE to "UPDATE",
            ChangeType.DELETE to "DELETE",
            ChangeType.ERASE_CREDENTIAL to "ERASE_CREDENTIAL",
            ChangeType.ERASE_VALUES to "ERASE_VALUES",
        )

    private val fieldNames =
        mapOf(
            Field.TITLE to "TITLE",
            Field.USERNAME to "USERNAME",
            Field.PASSWORD to "PASSWORD",
            Field.URL to "URL",
            Field.NOTES to "NOTES",
            Field.GROUP to "GROUP",
            Field.NAME to "NAME",
        )

    private val uuid = TextSerializer("Uuid", UUID::toString, ::parseUuid)
    private val type = TextSerializer("ChangeType", typeNames::getValue, typeNames::keyOf)
    private val field = TextSerializer("Field", fieldNames::getValue, fieldNames::keyOf)

    private val fieldValue =
        StrictObjectSerializer(
            "FieldValue",
            listOf("field" to field, "content" to String.serializer()),
            toMembers = { listOf(it.field, it.content) },
            fromMembers = { FieldValue(it[0] as Field, it[1] as String) },
        )

    private val erasedValue =
        StrictObjectSerializer(
            "ErasedValue",
            listOf("changeId" to uuid, "field" to field),
            toMembers = { listOf(it.changeId, it.field) },
            fromMembers = { ErasedValue(it[0] as UUID, it[1] as Field) },
        )

    @Suppress("UNCHECKED_CAST")
    private val change =
        StrictObjectSerializer(
            "Change",
            listOf(
                "id" to uuid,
                "type" to type,
                "credentialId" to uuid.nullable,
                "groupId" to uuid.nullable,
                "timestamp" to WholeNumberSerializer,
                "previousChangeIds" to ListSerializer(uuid),
                "values" to ListSerializer(fieldValue),
                "erasedValues" to ListSerializer(erasedValue),
            ),
            toMembers = {
                listOf(
                    it.id,
                    it.type,
                    it.credentialId,
                    it.groupId,
                    it.timestamp,
                    it.previousChangeIds,
                    it.values,
                    it.erasedValues,
                )
            },
            fromMembers = {
                Change(
                    id = it[0] as UUID,
                    type = it[1] as ChangeType,
                    credentialId = it[2] as UUID?,
                    groupId = it[3] as UUID?,
                    timestamp = it[4] as Long,
                    previousChangeIds = it[5] as List<UUID>,
                    values = it[6] as List<FieldValue>,
                    erasedValues = it[7] as List<ErasedValue>,
                )
            },
        )

    @Suppress("UNCHECKED_CAST")
    private val content =
        StrictObjectSerializer(
            "Content",
            listOf("changes" to ListSerializer(change), "padding" to String.serializer()),
            toMembers = { listOf(it.changes, it.padding) },
            fromMembers = { Content(it[0] as List<Change>, it[1] as String) },
        )

    /** The JSON with an empty padding. */
    fun write(history: History): ByteArray =
        Json.encodeToString(content, Content(history.changes, padding = "")).toByteArray(Charsets.UTF_8)

    /** The same JSON, with the padding that makes it take [size] bytes. */
    fun pad(
        json: ByteArray,
        size: Int,
    ): ByteArray {
        val beginning = json.size - ENDING.length
        val padded = json.copyOf(size)
        padded.fill(PADDING_CHARACTER.code.toByte(), fromIndex = beginning, toIndex = size - ENDING.length)
        json.copyInto(padded, destinationOffset = size - ENDING.length, startIndex = beginning)
        return padded
    }

    /** Reads the JSON, or answers null if it does not have exactly the names and values of EST-41. */
    fun read(bytes: ByteArray): History? =
        try {
            val read = Json.decodeFromString(content, bytes.decodeToString(throwOnInvalidSequence = true))
            if (read.padding.all { it == PADDING_CHARACTER }) History(read.changes) else null
        } catch (_: SerializationException) {
            null
        } catch (_: CharacterCodingException) {
            null
        }

    private fun parseUuid(text: String): UUID? =
        try {
            // fromString also accepts short and uppercase forms, which are not the one of the format.
            UUID.fromString(text).takeIf { it.toString() == text }
        } catch (_: IllegalArgumentException) {
            null
        }

    private class Content(
        val changes: List<Change>,
        val padding: String,
    )
}

private fun <T> Map<T, String>.keyOf(name: String): T? = entries.firstOrNull { it.value == name }?.key

/** A value that is written as a text. Any other text is rejected. */
private class TextSerializer<T : Any>(
    name: String,
    private val toText: (T) -> String,
    private val fromText: (String) -> T?,
) : KSerializer<T> {
    override val descriptor = PrimitiveSerialDescriptor(name, PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: T,
    ) = encoder.encodeString(toText(value))

    override fun deserialize(decoder: Decoder): T =
        fromText(decoder.decodeString()) ?: throw SerializationException("Unknown ${descriptor.serialName}")
}

/** The library would also read "1" between quotes as a number. */
private object WholeNumberSerializer : KSerializer<Long> {
    private val digits = Regex("-?\\d+")

    override val descriptor = PrimitiveSerialDescriptor("WholeNumber", PrimitiveKind.LONG)

    override fun serialize(
        encoder: Encoder,
        value: Long,
    ) = encoder.encodeLong(value)

    override fun deserialize(decoder: Decoder): Long {
        val number = decoder.decodeSerializableValue(JsonPrimitive.serializer())
        val value = if (!number.isString && digits.matches(number.content)) number.content.toLongOrNull() else null
        return value ?: throw SerializationException("It is not a whole number")
    }
}
