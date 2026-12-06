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

/** Immutable settings of a [Yaml] instance. See [YamlBuilder] for the available options. */
public class YamlConfiguration internal constructor(
    public val encodeDefaults: Boolean = true,
    public val strictMode: Boolean = true,
    public val extensionDefinitionPrefix: String? = null,
    public val polymorphismStyle: PolymorphismStyle = PolymorphismStyle.Tag,
    public val polymorphismPropertyName: String = "type",
    public val encodingIndentationSize: Int = 2,
    public val breakScalarsAt: Int = 80,
    public val sequenceStyle: SequenceStyle = SequenceStyle.Block,
    public val singleLineStringStyle: SingleLineStringStyle = SingleLineStringStyle.DoubleQuoted,
    internal val explicitMultiLineStringStyle: MultiLineStringStyle? = null,
    public val ambiguousQuoteStyle: AmbiguousQuoteStyle = AmbiguousQuoteStyle.DoubleQuoted,
    public val sequenceBlockIndent: Int = 0,
    public val anchorsAndAliases: AnchorsAndAliases = AnchorsAndAliases.Forbidden,
    public val yamlNamingStrategy: YamlNamingStrategy? = null,
    public val codePointLimit: Int? = null,
    @ExperimentalSerializationApi
    public val decodeEnumCaseInsensitive: Boolean = false,
    public val maxNestingDepth: Int = 50,
) {
    public val multiLineStringStyle: MultiLineStringStyle = explicitMultiLineStringStyle ?: singleLineStringStyle.multiLineStringStyle

    init {
        require(maxNestingDepth >= 0) { "maxNestingDepth must not be negative." }
    }
}

/**
 * Controls how ordinary polymorphic serializers represent a subtype discriminator in YAML.
 *
 * [Tag] attaches a YAML type tag; [Property] uses the configured discriminator property in a mapping.
 * [None] omits the discriminator when writing polymorphic mappings, so reading them back requires a
 * concrete serializer or content-based selection with [YamlContentPolymorphicSerializer].
 */
public enum class PolymorphismStyle {
    Tag,
    Property,
    None,
}

/** Chooses block or flow layout for encoded sequences; either layout is accepted when reading. */
public enum class SequenceStyle {
    /**
     * The block form, eg
     * ```yaml
     * - 1
     * - 2
     * - 3
     * ```
     */
    Block,

    /**
     * The flow form, eg
     * ```yaml
     * [1, 2, 3]
     * ```
     */
    Flow,
}

/**
 * Selects the output style for strings containing line breaks.
 *
 * [Literal] and [Folded] request block scalars (`|` and `>`). [YamlMultiLineStringStyle] overrides
 * this default per property. The emitter may adjust the style to represent the content safely.
 */
public enum class MultiLineStringStyle {
    Literal,
    Folded,
    DoubleQuoted,
    SingleQuoted,
    Plain,
}

/**
 * Selects output quoting for single-line strings, characters, and enum names.
 *
 * [YamlSingleLineStringStyle] overrides this default per property. Plain styles may still require
 * quotes to preserve the value; see [Plain] and [PlainExceptAmbiguous].
 */
public enum class SingleLineStringStyle {
    DoubleQuoted,
    SingleQuoted,

    /** Uses plain style where possible, quoting null-like text and `<<` so values and map keys retain their meaning. */
    Plain,

    /**
     * Quotes strings that could resolve to another type, using [AmbiguousQuoteStyle].
     * For example, `True`, `0xAB`, and `1.2` are quoted; `1.2.3` and `abc` remain plain.
     */
    PlainExceptAmbiguous,
    ;

    public val multiLineStringStyle: MultiLineStringStyle
        get() =
            when (this) {
                DoubleQuoted -> MultiLineStringStyle.DoubleQuoted
                SingleQuoted -> MultiLineStringStyle.SingleQuoted
                Plain -> MultiLineStringStyle.Plain
                PlainExceptAmbiguous -> MultiLineStringStyle.Plain
            }
}

/**
 * Chooses quotes for strings that cannot safely use a requested plain style.
 *
 * This applies to null-like text and `<<` under either plain single-line style, and to other ambiguous
 * values under [SingleLineStringStyle.PlainExceptAmbiguous].
 */
public enum class AmbiguousQuoteStyle {
    DoubleQuoted,
    SingleQuoted,
}

/**
 * Controls anchor acceptance and alias expansion while reading YAML.
 *
 * Aliases are expanded into node content; this policy does not enable writing anchors or aliases.
 */
public sealed class AnchorsAndAliases {
    internal abstract val maxAliasCount: UInt?

    /** Rejects both anchor definitions and alias references while reading. */
    public data object Forbidden : AnchorsAndAliases() {
        override val maxAliasCount: UInt = 0u
    }

    /** Allows anchors and aliases within a per-document expansion budget. */
    public class Permitted private constructor(
        builder: Builder,
    ) : AnchorsAndAliases() {
        override val maxAliasCount: UInt? = builder.maxAliasCount

        /** Configures a policy, for example `Permitted { maxAliasCount = 20u }`. */
        public constructor(configure: Builder.() -> Unit) : this(Builder().apply(configure))

        public constructor(maxAliasCount: UInt? = DEFAULT_MAX_ALIAS_COUNT) : this({ this.maxAliasCount = maxAliasCount })

        // Preserve the JVM no-arg constructor generated for the original data class.
        public constructor() : this(Builder())

        internal operator fun component1(): UInt? = maxAliasCount

        /** Returns a copy with the given alias expansion budget. */
        public fun copy(maxAliasCount: UInt? = this.maxAliasCount): Permitted = Permitted(maxAliasCount)

        override fun equals(other: Any?): Boolean = other is Permitted && maxAliasCount == other.maxAliasCount

        override fun hashCode(): Int = maxAliasCount.hashCode()

        override fun toString(): String = "Permitted(maxAliasCount=$maxAliasCount)"

        @YamlDsl
        public class Builder internal constructor() {
            /**
             * Maximum accumulated alias weight per document. Each alias contributes one plus the
             * weight of nested aliases in its target. Zero rejects anchors and aliases entirely.
             * The default is 100. Use `null` to remove the limit.
             */
            public var maxAliasCount: UInt? = DEFAULT_MAX_ALIAS_COUNT
        }
    }
}

private const val DEFAULT_MAX_ALIAS_COUNT: UInt = 100u
