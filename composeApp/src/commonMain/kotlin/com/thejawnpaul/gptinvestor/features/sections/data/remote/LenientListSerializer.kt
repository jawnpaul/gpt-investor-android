package com.thejawnpaul.gptinvestor.features.sections.data.remote

import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder

class LenientListSerializer<T>(private val element: KSerializer<T>) : KSerializer<List<T>> {

    private val list = ListSerializer(element)

    override val descriptor: SerialDescriptor = list.descriptor

    override fun serialize(encoder: Encoder, value: List<T>) = list.serialize(encoder, value)

    override fun deserialize(decoder: Decoder): List<T> {
        val input = decoder as? JsonDecoder ?: return list.deserialize(decoder)
        val items = input.decodeJsonElement() as? JsonArray ?: return emptyList()
        return items.mapNotNull { item ->
            try {
                input.json.decodeFromJsonElement(element, item)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
}
