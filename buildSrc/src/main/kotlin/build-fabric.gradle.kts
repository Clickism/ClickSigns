import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.api.fabricapi.FabricApiExtension

plugins {
    id("build-common")
    id("build-publish")
}

dependencies {
    "minecraft"("com.mojang:minecraft:${mod.minecraftVersion}")

    // Fabric
    modImpl("net.fabricmc:fabric-loader:${prop("deps.fabric_loader")}")
    modImpl("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api")}")

    // Bundled libraries
    included("implementation", libs.bundles.bundled, isNonMod = true)

    // Click UI (snapshot/changing build; exclude transitive deps to keep the mod classpath clean)
    included(modImpl, clickUiDep()) {
        isChanging = true
        isTransitive = false
    }
}

tasks.processResources {
    val props = mapOf(
        "mod_version" to mod.version,
        "minecraft_version" to mod.minecraftRange,
        "fabric_loader_version" to prop("deps.fabric_loader"),
    )
    inputs.properties(props)
    filesMatching("fabric.mod.json") {
        expand(props)
    }
}

extensions.configure<FabricApiExtension> {
    // Output generated data to a shared per-MC-version directory so all loaders can reuse it
    configureDataGeneration {
        outputDirectory = rootProject.file("versions/datagen/${mod.minecraftVersion}/src/main/generated")
        client = true
    }
}

extensions.configure<LoomGradleExtensionAPI> {
    runConfigs.all {
        generateRunConfig = true
        runDirectory = rootProject.file("runs/fabric")
        if (runtimeEnvironment.orNull == "client") {
            programArguments.add("--username=Clickism")
        }
    }
}

tasks.register<Delete>("cleanLoomCache") {
    description = "Cleans the Loom cache for remapped mods"
    delete(rootProject.file(".gradle/loom-cache/remapped_mods"))
}

publishMods {
    modrinth {
        requires("fabric-api")
    }
    curseforge {
        requires("fabric-api")
    }
}
