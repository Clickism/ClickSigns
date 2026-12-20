import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import net.neoforged.moddevgradle.dsl.ModDevExtension
import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.the

enum class Loader(val id: String, val displayName: String) {
    FABRIC("fabric", "Fabric"),
    NEOFORGE("neoforge", "NeoForge"),
    FORGE("forge", "Forge");

    companion object {
        val ids: List<String> = entries.map { it.id }

        fun of(id: String): Loader =
            entries.find { it.id == id } ?: error("Unknown mod loader: $id")
    }
}

class ModData(private val project: Project) {
    val id: String get() = project.prop("mod.id")
    val name: String get() = project.prop("mod.name")
    val group: String get() = project.prop("mod.group")
    val version: String get() = project.prop("mod.version")
    val minecraftVersion: String get() = project.sc.current.version
    val minecraftRange: String get() = project.prop("mod.minecraft_version")
    val publishingTargetVersions: List<String>
        get() = project.prop("mod.publishing_target_minecraft_versions")
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

val Project.sc: StonecutterBuildExtension
    get() = the<StonecutterBuildExtension>()

val Project.libs: LibrariesForLibs
    get() = the<LibrariesForLibs>()

val Project.mod: ModData
    get() = ModData(this)

val Project.loader: Loader
    get() = Loader.of(sc.current.project.substringAfterLast('-'))

val Project.isRemap: Boolean
    get() = plugins.hasPlugin("net.fabricmc.fabric-loom-remap")

val Project.isLegacyForge: Boolean
    get() = plugins.hasPlugin("net.neoforged.moddev.legacyforge")

val Project.modImpl: String
    get() = if (isRemap || isLegacyForge) "modImplementation" else "implementation"

val Project.includeConfig: String
    get() = if (loader == Loader.FABRIC) "include" else "jarJar"

val Project.needsAdditionalRuntimeClasspath: Boolean
    get() = loader != Loader.FABRIC && (isLegacyForge
            || extensions.getByType<ModDevExtension>().versionCapabilities.legacyClasspath())

val Project.changelogText: Provider<String>
    get() = providers.fileContents(rootProject.layout.projectDirectory.file("CHANGELOG.md")).asText

fun Project.prop(name: String): String = property(name).toString()

fun Project.clickUiDep(): String =
    "de.clickism:clickui:${libs.versions.clickui.get()}+${mod.minecraftVersion}-${loader.id}"

fun Project.included(
    configuration: String,
    notation: Any,
    isNonMod: Boolean = false,
    configure: ExternalModuleDependency.() -> Unit = {},
): ExternalModuleDependency =
    (dependencies.add(configuration, notation) as ExternalModuleDependency).apply {
        configure()
        dependencies.add(includeConfig, this)
        if (isNonMod && needsAdditionalRuntimeClasspath) {
            // We need this because LegacyForge and older NeoForge versions don't
            // automatically add plain Java libraries to the runtime classpath in dev runs
            dependencies.add("additionalRuntimeClasspath", this)
        }
    }
