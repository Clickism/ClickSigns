plugins {
    java
}

group = mod.group
version = "${mod.version}+${mod.minecraftVersion}-${loader.id}"

base {
    archivesName = mod.name
}

repositories {
    mavenCentral()
    mavenLocal()
    // Restrict Modrinth Maven to its own group so Gradle doesn't query it for other dependencies
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven")
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
}

dependencies {
    // Add Minecraft development annotations
    compileOnly("com.demonwav.mcdev:annotations:2.1.0")
}

sourceSets {
    main {
        // Include generated resources from Fabric Loom's data generation
        resources.srcDir("${rootDir}/versions/datagen/${mod.minecraftVersion}/src/main/generated")
        // Exclude platform-specific sources belonging to other mod loaders
        java {
            val platform = "de/clickism/clicksigns/platform"
            Loader.entries
                .filter { it != loader }
                .forEach { exclude("$platform/${it.id}/**") }
        }
    }
}

// Target Java version required by each Minecraft release
val javaVersion = when {
    sc.current.parsed >= "26.1" -> 25
    sc.current.parsed >= "1.20.5" -> 21
    else -> 17
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = javaVersion
}

// Stonecutter must preprocess sources/resources before processResources expands mod metadata
tasks.processResources {
    dependsOn(tasks.named("stonecutterGenerate"))

    val props = mutableMapOf<String, String>()
    props["mod_version"] = mod.version
    props["minecraft_version"] = mod.minecraftRange

    inputs.properties(props)
    filesMatching(listOf("fabric.mod.json", "META-INF/neoforge.mods.toml", "META-INF/mods.toml")) {
        expand(props)
    }
}

// Always re-resolve changing dependencies (e.g. local/snapshot ClickUI builds) instead of caching for 24h
configurations.all {
    resolutionStrategy {
        cacheChangingModulesFor(0, "seconds")
    }
}
