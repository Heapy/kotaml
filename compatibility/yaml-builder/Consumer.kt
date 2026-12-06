import com.charleskorn.kaml.AnchorsAndAliases
import com.charleskorn.kaml.SequenceStyle
import com.charleskorn.kaml.Yaml
import com.charleskorn.kaml.yamlList

fun main() {
    val original = Yaml {
        maxNestingDepth = 2
        anchorsAndAliases = AnchorsAndAliases.Permitted { maxAliasCount = 1u }
    }
    val copy = Yaml(original) { sequenceStyle = SequenceStyle.Flow }
    check(original.configuration.sequenceStyle == SequenceStyle.Block)
    check(copy.configuration.sequenceStyle == SequenceStyle.Flow)
    check(copy.configuration.maxNestingDepth == 2)
    check(copy.parseToYamlNode("[&a value, *a]").yamlList.items.size == 2)
    check(copy.parseToYamlNode("[[value]]").contentToString().contains("value"))
}
