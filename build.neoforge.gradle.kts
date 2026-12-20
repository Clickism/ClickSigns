plugins {
    alias(libs.plugins.moddev)
    id("build-common")
    id("build-publish")
}

neoForge {
    version = prop("deps.neoforge")

    runs {
        configureEach {
            gameDirectory = rootProject.file("runs/neoforge")
        }
        register("client") {
            client()
            ideName = "NeoForge Client (${mod.minecraftVersion})"
            programArgument("--username=Clickism")
        }
        register("server") {
            server()
            ideName = "NeoForge Server (${mod.minecraftVersion})"
        }
    }

    mods {
        register(mod.id) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    val legacyClasspath = neoForge.versionCapabilities.legacyClasspath()

    // Included libraries
    included(libs.updatechecker, addToRuntime = legacyClasspath)
    included(libs.configured.core, addToRuntime = legacyClasspath)
    included(libs.configured.json, addToRuntime = legacyClasspath)
    included(clickUiDep()) {
        isChanging = true
    }

    // Compat
    if (stonecutter.current.parsed < "26.1") {
        compileOnly(libs.jspecify)
    }
    compileOnly(libs.iris)
}

tasks.named("createMinecraftArtifacts") {
    dependsOn(tasks.named("stonecutterGenerate"))
}

publishMods {
    file = tasks.jar.flatMap { it.archiveFile }
}
