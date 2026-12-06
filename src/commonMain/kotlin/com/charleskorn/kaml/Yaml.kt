/*

   Copyright 2018-2023 Charles Korn.
   Copyright 2026 Ruslan Ibrahimau.

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       https://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.

*/

package com.charleskorn.kaml

import com.charleskorn.kaml.internal.bufferedSource
import it.krzeminski.snakeyaml.engine.kmp.api.StreamDataWriter
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.StringFormat
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer
import okio.Buffer
import okio.BufferedSink
import okio.Sink
import okio.Source
import okio.buffer

/**
 * Reads and writes YAML documents using kotlinx.serialization serializers.
 *
 * Use `Yaml` for the default settings or `Yaml { ... }` to configure a format with [YamlBuilder].
 * Reading expects a single document. Use [parseToYamlNode] to inspect it without
 * a Kotlin model, or [decodeFromYamlNode] to decode a tree you already have.
 *
 * Sources and sinks supplied by the caller remain open. Encoding to a sink flushes it when the
 * operation finishes. Node serialization preserves scalar content but does not preserve original
 * document formatting or comments.
 *
 * Instances can be reused. Concurrent use requires the supplied serializers and configuration
 * callbacks to support it as well.
 *
 * ```kotlin
 * val document = Yaml.parseToYamlNode("port: 8080")
 * val port = document.yamlMap.getScalar("port")!!.toInt()
 * ```
 *
 * @param serializersModule contextual and polymorphic serializers available during encoding and decoding.
 */
public sealed class Yaml protected constructor(
    final override val serializersModule: SerializersModule,
    public val configuration: YamlConfiguration,
) : StringFormat {
    public companion object : Yaml(EmptySerializersModule(), YamlConfiguration()) {
        /** Alias for the default format, also available as `Yaml`. */
        @Deprecated("Use Yaml for the default format.", ReplaceWith("Yaml", "com.charleskorn.kaml.Yaml"))
        public val default: Yaml get() = this
    }

    public inline fun <reified T> decodeFromYamlNode(node: YamlNode): T = decodeFromYamlNode(serializersModule.serializer<T>(), node)

    public fun <T> decodeFromYamlNode(
        deserializer: DeserializationStrategy<T>,
        node: YamlNode,
    ): T {
        val input = YamlInput.createFor(node, this, serializersModule, configuration, deserializer.descriptor)
        return input.decodeSerializableValue(deserializer)
    }

    final override fun <T> decodeFromString(
        deserializer: DeserializationStrategy<T>,
        string: String,
    ): T = decodeFromSource(deserializer, string.bufferedSource())

    public inline fun <reified T> decodeFromSource(source: Source): T = decodeFromSource(serializersModule.serializer<T>(), source)

    public fun <T> decodeFromSource(
        deserializer: DeserializationStrategy<T>,
        source: Source,
    ): T {
        val rootNode = parseToYamlNode(source)

        val input = YamlInput.createFor(rootNode, this, serializersModule, configuration, deserializer.descriptor)
        return input.decodeSerializableValue(deserializer)
    }

    public fun parseToYamlNode(string: String): YamlNode = parseToYamlNode(string.bufferedSource())

    internal fun parseToYamlNode(source: Source): YamlNode {
        val parser = YamlParser(source, configuration.codePointLimit)
        val reader =
            YamlNodeReader(
                parser,
                configuration.extensionDefinitionPrefix,
                configuration.anchorsAndAliases.maxAliasCount,
                configuration.maxNestingDepth,
            )
        val node = reader.read()
        parser.ensureEndOfStreamReached()
        return node
    }

    public inline fun <reified T> encodeToSink(
        value: T,
        sink: Sink,
    ): Unit = encodeToSink(serializersModule.serializer<T>(), value, sink)

    public fun <T> encodeToSink(
        serializer: SerializationStrategy<T>,
        value: T,
        sink: Sink,
    ) {
        encodeToBufferedSink(serializer, value, sink.buffer())
    }

    /** Encodes [value] as YAML. The result ends with a line break. */
    final override fun <T> encodeToString(
        serializer: SerializationStrategy<T>,
        value: T,
    ): String {
        val buffer = Buffer()
        encodeToBufferedSink(serializer, value, buffer)
        return buffer.readUtf8()
    }

    public inline fun <reified T> encodeToBufferedSink(
        value: T,
        sink: BufferedSink,
    ): Unit = encodeToBufferedSink(serializersModule.serializer<T>(), value, sink)

    @PublishedApi
    internal fun <T> encodeToBufferedSink(
        serializer: SerializationStrategy<T>,
        value: T,
        sink: BufferedSink,
    ) {
        BufferedSinkDataWriter(sink).use { writer ->
            YamlOutput(writer, serializersModule, configuration).use { output ->
                output.encodeSerializableValue(serializer, value)
            }
        }
    }
}

/** Adapts the emitter's text output to UTF-8, flushing on close without closing the caller's sink. */
private class BufferedSinkDataWriter(
    val sink: BufferedSink,
) : StreamDataWriter,
    AutoCloseable {
    override fun flush(): Unit = sink.flush()

    override fun write(str: String) {
        sink.writeUtf8(str)
    }

    override fun write(
        str: String,
        off: Int,
        len: Int,
    ) {
        sink.writeUtf8(string = str, beginIndex = off, endIndex = off + len)
    }

    override fun close() {
        flush()
    }
}
