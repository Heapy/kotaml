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

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.modules.SerializersModule

/** Limits implicit access to the innermost YAML configuration builder. */
@DslMarker
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
internal annotation class YamlDsl

/** Configures a new YAML format, inheriting settings and serializers from [from]. */
public fun Yaml(
    from: Yaml = Yaml,
    configure: YamlBuilder.() -> Unit,
): Yaml = YamlBuilder(from).apply(configure).build()

/**
 * Mutable settings used by the `Yaml { ... }` factory.
 *
 * @property serializersModule contextual and polymorphic serializers for the new format.
 *
 * @property encodeDefaults whether to write properties equal to their declared defaults.
 * @property strictMode whether unknown object properties cause an error or are ignored.
 * @property extensionDefinitionPrefix root mapping keys with this prefix define extensions: their values
 * must have anchors and are omitted from the decoded mapping. `null` disables extensions.
 * @property polymorphismStyle how subtype discriminators are represented; see [PolymorphismStyle].
 * @property polymorphismPropertyName discriminator key used by [PolymorphismStyle.Property].
 * @property encodingIndentationSize indentation width in spaces.
 * @property breakScalarsAt preferred line width for encoded scalars.
 * @property sequenceStyle sequence layout; see [SequenceStyle] for examples.
 * @property singleLineStringStyle default style for strings, characters, and enum names; overridable
 * with [YamlSingleLineStringStyle].
 * @property multiLineStringStyle default style for strings containing line breaks; overridable
 * with [YamlMultiLineStringStyle].
 * @property ambiguousQuoteStyle quotes used by [SingleLineStringStyle.PlainExceptAmbiguous] and for null-like or merge-key strings.
 * @property sequenceBlockIndent indentation of sequence indicators in block layout, in spaces.
 * @property anchorsAndAliases whether anchors and aliases are accepted, and the alias expansion limit.
 * @property yamlNamingStrategy transforms object property names for both reading and writing; `null` leaves them unchanged.
 * @property codePointLimit maximum input size in Unicode code points; `null` uses the parser's default limit.
 * @property decodeEnumCaseInsensitive whether to try case-insensitive enum matching after an exact match fails.
 * @property maxNestingDepth maximum nested mappings/sequences while reading, including alias expansion and merge syntax.
 * Defaults to 50; zero permits only scalar/null documents. Raising it requires more runtime stack.
 */
@YamlDsl
public class YamlBuilder internal constructor(
    from: Yaml,
) {
    public var serializersModule: SerializersModule = from.serializersModule
    public var encodeDefaults: Boolean = from.configuration.encodeDefaults
    public var strictMode: Boolean = from.configuration.strictMode
    public var extensionDefinitionPrefix: String? = from.configuration.extensionDefinitionPrefix
    public var polymorphismStyle: PolymorphismStyle = from.configuration.polymorphismStyle
    public var polymorphismPropertyName: String = from.configuration.polymorphismPropertyName
    public var encodingIndentationSize: Int = from.configuration.encodingIndentationSize
    public var breakScalarsAt: Int = from.configuration.breakScalarsAt
    public var sequenceStyle: SequenceStyle = from.configuration.sequenceStyle
    public var singleLineStringStyle: SingleLineStringStyle = from.configuration.singleLineStringStyle

    private var explicitMultiLineStringStyle: MultiLineStringStyle? = from.configuration.explicitMultiLineStringStyle

    /** Follows [singleLineStringStyle] until explicitly set, including when copying a format. */
    public var multiLineStringStyle: MultiLineStringStyle
        get() = explicitMultiLineStringStyle ?: singleLineStringStyle.multiLineStringStyle
        set(value) {
            explicitMultiLineStringStyle = value
        }

    public var ambiguousQuoteStyle: AmbiguousQuoteStyle = from.configuration.ambiguousQuoteStyle
    public var sequenceBlockIndent: Int = from.configuration.sequenceBlockIndent
    public var anchorsAndAliases: AnchorsAndAliases = from.configuration.anchorsAndAliases
    public var yamlNamingStrategy: YamlNamingStrategy? = from.configuration.yamlNamingStrategy
    public var codePointLimit: Int? = from.configuration.codePointLimit

    @ExperimentalSerializationApi
    public var decodeEnumCaseInsensitive: Boolean = from.configuration.decodeEnumCaseInsensitive
    public var maxNestingDepth: Int = from.configuration.maxNestingDepth

    @OptIn(ExperimentalSerializationApi::class)
    internal fun build(): Yaml =
        ConfiguredYaml(
            serializersModule = serializersModule,
            configuration =
                YamlConfiguration(
                    encodeDefaults = encodeDefaults,
                    strictMode = strictMode,
                    extensionDefinitionPrefix = extensionDefinitionPrefix,
                    polymorphismStyle = polymorphismStyle,
                    polymorphismPropertyName = polymorphismPropertyName,
                    encodingIndentationSize = encodingIndentationSize,
                    breakScalarsAt = breakScalarsAt,
                    sequenceStyle = sequenceStyle,
                    singleLineStringStyle = singleLineStringStyle,
                    explicitMultiLineStringStyle = explicitMultiLineStringStyle,
                    ambiguousQuoteStyle = ambiguousQuoteStyle,
                    sequenceBlockIndent = sequenceBlockIndent,
                    anchorsAndAliases = anchorsAndAliases,
                    yamlNamingStrategy = yamlNamingStrategy,
                    codePointLimit = codePointLimit,
                    decodeEnumCaseInsensitive = decodeEnumCaseInsensitive,
                    maxNestingDepth = maxNestingDepth,
                ),
        )
}

private class ConfiguredYaml(
    serializersModule: SerializersModule,
    configuration: YamlConfiguration,
) : Yaml(serializersModule, configuration)
