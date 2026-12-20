plugins {
    alias(libs.plugins.moddev.legacyforge)
    id("build-common")
    id("build-publish")
}

legacyForge {
    version = "${mod.minecraftVersion}-${prop("deps.forge")}"

    runs {
        configureEach {
            gameDirectory = rootProject.file("runs/forge")
        }
        register("client") {
            client()
            ideName = "Forge Client (${mod.minecraftVersion})"
            programArgument("--username=Clickism")
        }
        register("server") {
            server()
            ideName = "Forge Server (${mod.minecraftVersion})"
        }
    }

    mods {
        register(mod.id) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    // Included libraries
    included(libs.updatechecker, addToRuntime = true)
    included(libs.configured.core, addToRuntime = true)
    included(libs.configured.json, addToRuntime = true)
    included(clickUiDep(), configuration = "modImplementation") {
        isChanging = true
    }

    // Compat
    compileOnly(libs.jspecify)
    compileOnly(libs.iris)
}

tasks.named("createMinecraftArtifacts") {
    dependsOn(tasks.named("stonecutterGenerate"))
}

tasks.jar {
    finalizedBy("reobfJar")
}

publishMods {
    file = tasks.named<Jar>("reobfJar").flatMap { it.archiveFile }
}
