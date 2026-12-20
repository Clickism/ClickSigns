plugins {
    id("net.fabricmc.fabric-loom-remap")
    id("build-fabric")
}

repositories {
    maven("https://maven.parchmentmc.org")
}

dependencies {
    @Suppress("UnstableApiUsage")
    mappings(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-${prop("deps.parchment")}@zip")
    })
}
