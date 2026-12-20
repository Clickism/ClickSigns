plugins {
    alias(libs.plugins.fabric.loom)
    id("build-common")
    id("build-publish")
}

dependencies {
    minecraft("com.mojang:minecraft:${mod.minecraftVersion}")

    // Fabric
    implementation("net.fabricmc:fabric-loader:${prop("deps.fabric_loader")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api")}")

    // Included libraries
    included(libs.updatechecker)
    included(libs.configured.core)
    included(libs.configured.json)

    // Included mod dependencies
    included(clickUiDep()) {
        isChanging = true
        isTransitive = false
    }

    // Compatibility
    compileOnly(libs.iris)
}

fabricApi {
    // Output generated data to a shared directory so all loaders can reuse it
    configureDataGeneration {
        outputDirectory = rootProject.file("versions/datagen/${mod.minecraftVersion}/src/main/generated")
        client = true
    }
}

loom {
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
    file = tasks.jar.flatMap { it.archiveFile }
    modrinth {
        requires("fabric-api")
    }
    curseforge {
        requires("fabric-api")
    }
}
