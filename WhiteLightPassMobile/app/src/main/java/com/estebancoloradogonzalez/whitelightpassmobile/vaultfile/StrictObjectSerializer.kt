package com.estebancoloradogonzalez.whitelightpassmobile.vaultfile

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.encoding.decodeStructure
import kotlinx.serialization.encoding.encodeStructure

/**
 * An object that has every name once and no others, as FORMAT.md asks (row 7).
 *
 * The code that the library generates accepts a repeated name and keeps the last one.
 */
internal class StrictObjectSerializer<T>(
    name: String,
    private val members: List<Pair<String, KSerializer<*>>>,
    private val toMembers: (T) -> List<Any?>,
    private val fromMembers: (List<Any?>) -> T,
) : KSerializer<T> {
    override val descriptor =
        buildClassSerialDescriptor(name) {
            members.forEach { (memberName, serializer) -> element(memberName, serializer.descriptor) }
        }

    override fun serialize(
        encoder: Encoder,
        value: T,
    ) = encoder.encodeStructure(descriptor) {
        toMembers(value).forEachIndexed { index, member ->
            encodeSerializableElement(descriptor, index, serializerOf(index), member)
        }
    }

    override fun deserialize(decoder: Decoder): T =
        decoder.decodeStructure(descriptor) {
            val values = arrayOfNulls<Any?>(members.size)
            val isRead = BooleanArray(members.size)
            while (true) {
                val index = decodeElementIndex(descriptor)
                if (index == CompositeDecoder.DECODE_DONE) break
                if (isRead[index]) throw SerializationException("Repeated name")
                values[index] = decodeSerializableElement(descriptor, index, serializerOf(index))
                isRead[index] = true
            }
            if (!isRead.all { it }) throw SerializationException("Missing name")
            fromMembers(values.toList())
        }

    @Suppress("UNCHECKED_CAST")
    private fun serializerOf(index: Int) = members[index].second as KSerializer<Any?>
}
