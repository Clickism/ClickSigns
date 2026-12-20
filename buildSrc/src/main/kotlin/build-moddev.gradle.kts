import net.neoforged.moddevgradle.dsl.ModDevExtension
import net.neoforged.moddevgradle.dsl.NeoForgeExtension
import net.neoforged.moddevgradle.legacyforge.dsl.LegacyForgeExtension

plugins {
    id("build-common")
    id("build-publish")
}

val mcVersion = mod.minecraftVersion

val modDev: ModDevExtension = if (isLegacyForge) {
    extensions.getByType<LegacyForgeExtension>().apply {
        version = "$mcVersion-${prop("deps.forge")}"
    }
} else {
    extensions.getByType<NeoForgeExtension>().apply {
        version = prop("deps.neoforge")
    }
}

modDev.apply {
    runs {
        configureEach {
            gameDirectory = rootProject.file("runs/${loader.id}")
        }
        register("client") {
            client()
            ideName = "${loader.displayName} Client ($mcVersion)"
            programArgument("--username=Clickism")
        }
        register("server") {
            server()
            ideName = "${loader.displayName} Server ($mcVersion)"
        }
    }

    mods {
        register(mod.id) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    included("implementation", libs.bundles.bundled, isNonMod = true)

    // Click UI
    included(modImpl, clickUiDep()) {
        isChanging = true
    }
}

tasks.processResources {
    val props = mapOf(
        "mod_version" to mod.version,
        "minecraft_version" to mcVersion,
    )
    inputs.properties(props)
    filesMatching(listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml")) {
        expand(props)
    }
}

tasks.named("createMinecraftArtifacts") {
    dependsOn(tasks.named("stonecutterGenerate"))
}

// LegacyForge requires reobfuscating the built jar after the jar task completes
if (isLegacyForge) {
    tasks.jar {
        finalizedBy("reobfJar")
    }
}
