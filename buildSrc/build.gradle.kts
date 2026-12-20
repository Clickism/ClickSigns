plugins {
    `kotlin-dsl`
}

repositories {
    mavenCentral()
    gradlePluginPortal()
    maven("https://maven.kikugie.dev/snapshots")
}

fun Provider<PluginDependency>.toDep(): Provider<String> =
    map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" }

dependencies {
    // Expose version catalog accessors to precompiled script plugins
    implementation(files(libs.javaClass.superclass.protectionDomain.codeSource.location))

    // Stonecutter is applied as a settings plugin; compileOnly avoids classloader conflicts
    compileOnly(libs.stonecutter)

    implementation(libs.plugins.mod.publish.toDep())
}
