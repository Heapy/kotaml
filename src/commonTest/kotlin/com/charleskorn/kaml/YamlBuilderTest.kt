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

import com.charleskorn.kaml.testobjects.polymorphicModule
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

@OptIn(ExperimentalSerializationApi::class)
class YamlBuilderTest :
    FlatFunSpec({
        test("the Yaml companion is the shared default format") {
            val format: Yaml = Yaml
            @Suppress("DEPRECATION")
            (format === Yaml.default) shouldBe true
            Yaml.decodeFromString<Int>(Yaml.encodeToString(42)) shouldBe 42
            Yaml.parseToYamlNode("42").yamlScalar.toInt() shouldBe 42
            val copy = Yaml(Yaml) { maxNestingDepth = 1 }
            copy.configuration.maxNestingDepth shouldBe 1
            Yaml.configuration.maxNestingDepth shouldBe 50
        }

        test("alias policies snapshot their budget and enforce it on a derived format") {
            lateinit var captured: AnchorsAndAliases.Permitted.Builder
            val base =
                Yaml {
                    anchorsAndAliases =
                        AnchorsAndAliases.Permitted {
                            captured = this
                            maxAliasCount = 1u
                        }
                }
            captured.maxAliasCount = null
            val document = "[&a value, *a, *a]"
            shouldThrow<ForbiddenAnchorOrAliasException> { Yaml(base) {}.parseToYamlNode(document) }
            Yaml(base) { anchorsAndAliases = AnchorsAndAliases.Permitted { maxAliasCount = null } }
                .parseToYamlNode(document)
                .yamlList.items.size shouldBe 3
        }

        test("alias policy defaults and value semantics match the original constructor") {
            AnchorsAndAliases.Permitted {} shouldBe AnchorsAndAliases.Permitted(100u)
            val policy = AnchorsAndAliases.Permitted { maxAliasCount = 0u }
            policy.copy() shouldBe policy
            policy.copy(maxAliasCount = null) shouldBe AnchorsAndAliases.Permitted(null)
            policy.hashCode() shouldBe AnchorsAndAliases.Permitted(0u).hashCode()
        }

        test("an empty builder uses the default format settings") {
            val yaml = Yaml {}
            yaml.configuration.strictMode shouldBe true
            yaml.configuration.maxNestingDepth shouldBe 50
            yaml.configuration.multiLineStringStyle shouldBe MultiLineStringStyle.DoubleQuoted
            yaml.serializersModule shouldBe Yaml.serializersModule
        }

        test("a derived format inherits every configured option and its serializers module") {
            val original =
                Yaml {
                    serializersModule = polymorphicModule
                    encodeDefaults = false
                    strictMode = false
                    extensionDefinitionPrefix = "x-"
                    polymorphismStyle = PolymorphismStyle.Property
                    polymorphismPropertyName = "kind"
                    encodingIndentationSize = 4
                    breakScalarsAt = 120
                    sequenceStyle = SequenceStyle.Flow
                    singleLineStringStyle = SingleLineStringStyle.Plain
                    multiLineStringStyle = MultiLineStringStyle.Literal
                    ambiguousQuoteStyle = AmbiguousQuoteStyle.SingleQuoted
                    sequenceBlockIndent = 2
                    anchorsAndAliases = AnchorsAndAliases.Permitted(5u)
                    yamlNamingStrategy = YamlNamingStrategy.SnakeCase
                    codePointLimit = 1024
                    decodeEnumCaseInsensitive = true
                    maxNestingDepth = 8
                }
            val copy = Yaml(original) {}
            copy.serializersModule shouldBe polymorphicModule
            with(copy.configuration) {
                encodeDefaults shouldBe false
                strictMode shouldBe false
                extensionDefinitionPrefix shouldBe "x-"
                polymorphismStyle shouldBe PolymorphismStyle.Property
                polymorphismPropertyName shouldBe "kind"
                encodingIndentationSize shouldBe 4
                breakScalarsAt shouldBe 120
                sequenceStyle shouldBe SequenceStyle.Flow
                singleLineStringStyle shouldBe SingleLineStringStyle.Plain
                multiLineStringStyle shouldBe MultiLineStringStyle.Literal
                ambiguousQuoteStyle shouldBe AmbiguousQuoteStyle.SingleQuoted
                sequenceBlockIndent shouldBe 2
                anchorsAndAliases shouldBe AnchorsAndAliases.Permitted(5u)
                yamlNamingStrategy shouldBe YamlNamingStrategy.SnakeCase
                codePointLimit shouldBe 1024
                decodeEnumCaseInsensitive shouldBe true
                maxNestingDepth shouldBe 8
            }
        }

        test("a captured builder cannot change the original or the derived format") {
            lateinit var captured: YamlBuilder
            val original = Yaml { maxNestingDepth = 3 }
            val copy =
                Yaml(original) {
                    captured = this
                    maxNestingDepth = 5
                    serializersModule = polymorphicModule
                }
            captured.maxNestingDepth = -1
            captured.serializersModule = original.serializersModule
            copy.configuration.maxNestingDepth shouldBe 5
            copy.serializersModule shouldBe polymorphicModule
            original.configuration.maxNestingDepth shouldBe 3
        }

        test("a derived multiline style follows changes to the single-line style across copies") {
            val plain = Yaml { singleLineStringStyle = SingleLineStringStyle.Plain }
            plain.configuration.multiLineStringStyle shouldBe MultiLineStringStyle.Plain
            Yaml(plain) { singleLineStringStyle = SingleLineStringStyle.SingleQuoted }
                .configuration.multiLineStringStyle shouldBe MultiLineStringStyle.SingleQuoted
        }

        test("explicit multiline style wins in either order and is inherited even when equal to the old default") {
            val before =
                Yaml {
                    multiLineStringStyle = MultiLineStringStyle.DoubleQuoted
                    singleLineStringStyle = SingleLineStringStyle.Plain
                }
            val after =
                Yaml {
                    singleLineStringStyle = SingleLineStringStyle.Plain
                    multiLineStringStyle = MultiLineStringStyle.Plain
                }
            before.configuration.multiLineStringStyle shouldBe MultiLineStringStyle.DoubleQuoted
            Yaml(after) { singleLineStringStyle = SingleLineStringStyle.SingleQuoted }
                .configuration.multiLineStringStyle shouldBe MultiLineStringStyle.Plain
        }
    })
