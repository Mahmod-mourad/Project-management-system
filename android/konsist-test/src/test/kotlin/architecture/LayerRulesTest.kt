package architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

/**
 * The five layers from ~/.claude/standards/architecture.md, as the app has them,
 * checked on every import. This plays the role .dependency-cruiser.cjs plays in
 * backend-node: a layer violation fails the Stop hook and CI, not a review.
 *
 *   ui  ->  presentation  ->  usecase  ->  domain
 *                               |
 *                             data  ->  (Retrofit, Room, DataStore)
 *
 * Layout this assumes, inside every feature module:
 *   <base>.feature.<name>.ui            Composables
 *   <base>.feature.<name>.presentation  ViewModels, UiState, UiEvent
 *   <base>.feature.<name>.usecase       one class per use-case
 *   <base>.feature.<name>.domain        pure Kotlin: models, rules, repository interfaces
 *   <base>.feature.<name>.data          repository impls, DTOs, mappers, Retrofit services, DAOs
 *
 * If a rule is wrong for a real case, fix it here and in claude-stacks, not
 * with a suppression.
 */
class LayerRulesTest {
    private val production = Konsist.scopeFromProduction()

    @Test
    fun `layers only call down`() {
        // Konsist can't check layers that have no files. Until the first
        // layer file exists this reports as skipped, never as passed. Once one
        // exists anywhere, the rule runs, and a misplaced package fails it.
        assumeTrue(production.files.any { f -> LAYERS.any { f.inLayer(it) } }, "no layer files yet")
        production.assertArchitecture {
            val ui = Layer("UI", "..feature..ui..")
            val presentation = Layer("Presentation", "..feature..presentation..")
            val useCase = Layer("UseCase", "..feature..usecase..")
            val domain = Layer("Domain", "..feature..domain..")
            val data = Layer("Data", "..feature..data..")

            ui.dependsOn(presentation, domain)
            presentation.dependsOn(useCase, domain)
            useCase.dependsOn(domain)
            data.dependsOn(domain)
            domain.dependsOnNothing()
        }
    }

    @Test
    fun `domain is plain Kotlin`() {
        production.files
            .filter { it.inLayer("domain") }
            .assertFalse(additionalMessage = "domain/ must not import Android, HTTP, JSON, or a database") { file ->
                file.imports.any { import ->
                    FRAMEWORK_PREFIXES.any { import.name.startsWith(it) }
                }
            }
    }

    @Test
    fun `only the data layer touches Retrofit, Room, OkHttp, or serialization`() {
        production.files
            .filterNot { it.inLayer("data") || it.inLayer("core") }
            .assertFalse(additionalMessage = "move this call into a repository in data/") { file ->
                file.imports.any { import -> DATA_ONLY_PREFIXES.any { import.name.startsWith(it) } }
            }
    }

    // The architecture rule above lets ui and presentation use domain models,
    // and domain also holds the repository interfaces. This closes that gap:
    // a ViewModel goes through a use case, and a screen through its ViewModel.
    @Test
    fun `ui and presentation never reach a repository`() {
        production.files
            .filter { it.inLayer("ui") || it.inLayer("presentation") }
            .assertFalse(additionalMessage = "call a use case; the repository belongs to it") { file ->
                file.imports.any { it.name.substringAfterLast('.').endsWith("Repository") }
            }
    }

    // core.common.Result shadows kotlin.Result. An explicit import of the
    // standard one still compiles, and then any exception passes as expected.
    @Test
    fun `nothing imports kotlin Result`() {
        production.files.assertFalse(additionalMessage = "use core.common.Result, not kotlin.Result") { file ->
            file.imports.any { it.name == "kotlin.Result" }
        }
    }

    @Test
    fun `view models expose state, not mutable state`() {
        production
            .classes()
            .filter { it.name.endsWith("ViewModel") }
            .flatMap { it.properties() }
            .filter { it.hasPublicOrDefaultModifier }
            .assertFalse(additionalMessage = "expose StateFlow, keep MutableStateFlow private") {
                // An inferred type (`val state = MutableStateFlow(..)`) has no
                // declared type, so read the initializer instead.
                it.type?.name?.startsWith("Mutable") ?: INFERRED_MUTABLE.containsMatchIn(it.text)
            }
    }

    @Test
    fun `use cases have one public entry point`() {
        production
            .classes()
            .filter { it.resideInPackage("..usecase..") && it.name.endsWith("UseCase") }
            .assertTrue(additionalMessage = "a use case is one operator fun invoke") { useCase ->
                val public = useCase.functions().filter { it.hasPublicOrDefaultModifier }
                public.size == 1 && public.single().name == "invoke"
            }
    }

    // Top level only: a nested declaration can't be more visible than its
    // parent, so `data class Ready` inside an internal sealed interface is
    // internal. The XNavigation.kt file is the one place allowed to be public.
    @Test
    fun `nothing in a feature is public except its navigation entry`() {
        val message = "make it internal; other features use this one through its Navigation file"
        val featureFiles =
            production.files.filter { file ->
                file.inLayer("feature") &&
                    !file.path.endsWith("Navigation.kt")
            }
        featureFiles
            .flatMap { it.classes(includeNested = false) }
            .assertFalse(additionalMessage = message) { it.hasPublicOrDefaultModifier }
        featureFiles
            .flatMap { it.objects(includeNested = false) }
            .assertFalse(additionalMessage = message) { it.hasPublicOrDefaultModifier }
        featureFiles
            .flatMap { it.interfaces(includeNested = false) }
            .assertFalse(additionalMessage = message) { it.hasPublicOrDefaultModifier }
        featureFiles
            .flatMap { it.functions() }
            .filter { it.isTopLevel }
            .assertFalse(additionalMessage = message) { it.hasPublicOrDefaultModifier }
        featureFiles
            .flatMap { it.properties() }
            .filter { it.isTopLevel }
            .assertFalse(additionalMessage = message) { it.hasPublicOrDefaultModifier }
    }

    // compose-screen: tokens only. Detekt's MagicNumber skips property
    // declarations, so `private val Gap = 16.dp` would get past it. Comments
    // and strings are cut first, so a KDoc that mentions 16.dp is fine.
    // 0.dp, Color.Unspecified, and Color.Transparent mean "none", not a
    // design value, so they pass.
    @Test
    fun `features draw with design tokens, not raw dp or colors`() {
        production.files
            .filter { it.inLayer("feature") }
            .assertFalse(additionalMessage = "use the tokens and MaterialTheme from core/designsystem") {
                RAW_DESIGN_VALUE.containsMatchIn(it.text.withoutCommentsOrStrings())
            }
    }

    private fun String.withoutCommentsOrStrings(): String =
        NOT_CODE.fold(this) { text, pattern -> pattern.replace(text, " ") }

    private companion object {
        val RAW_DESIGN_VALUE =
            Regex(
                """\b(?!0(\.0+)?f?\.dp\b)\d[\d_]*(\.\d+)?f?\.(dp|sp)\b""" +
                    """|\bDp\(|\bColor\(|\bColor\.(?!Unspecified\b|Transparent\b)\w""",
            )
        val RAW_STRING = Regex("\"\"\"[\\s\\S]*?\"\"\"")
        val STRING = Regex(""""(\\.|[^"\\\n])*"""")
        val BLOCK_COMMENT = Regex("""/\*[\s\S]*?\*/""")
        val LINE_COMMENT = Regex("""//[^\n]*""")
        val NOT_CODE = listOf(RAW_STRING, STRING, BLOCK_COMMENT, LINE_COMMENT)
        val LAYERS = listOf("ui", "presentation", "usecase", "domain", "data")
        val INFERRED_MUTABLE = Regex("""=\s*[Mm]utable\w*\(""")

        val FRAMEWORK_PREFIXES =
            listOf(
                "android.",
                "androidx.",
                "retrofit2.",
                "okhttp3.",
                "kotlinx.serialization.",
                "com.google.gson.",
                "dagger.",
                "javax.inject.",
                "kotlinx.coroutines.Dispatchers",
            )
        val DATA_ONLY_PREFIXES =
            listOf(
                "retrofit2.",
                "okhttp3.",
                "androidx.room.",
                "androidx.datastore.",
                "kotlinx.serialization.json.",
            )

        /** True when one segment of the package is [layer]: `data` matches `.data.`, not `.database`. */
        fun KoFileDeclaration.inLayer(layer: String) = packagee?.name?.split('.')?.contains(layer) == true
    }
}
