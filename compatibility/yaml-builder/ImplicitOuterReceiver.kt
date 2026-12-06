import com.charleskorn.kaml.AnchorsAndAliases
import com.charleskorn.kaml.Yaml

// This client must fail to compile because maxNestingDepth belongs to the outer builder.
fun invalid(): Yaml = Yaml {
    anchorsAndAliases = AnchorsAndAliases.Permitted { maxNestingDepth = 1 }
}
