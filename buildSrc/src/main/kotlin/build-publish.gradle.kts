plugins {
    id("me.modmuss50.mod-publish-plugin")
}

publishMods {
    displayName = "${mod.name} ${mod.version} for ${loader.displayName}"
    version = project.version.toString()
    changelog = changelogText
    type = STABLE
    modLoaders.add(loader.id)

    val mcVersions = mod.publishingTargetVersions

    modrinth {
        accessToken = providers.environmentVariable("MODRINTH_TOKEN")
        projectId = "xaXWiLzT"
        minecraftVersions.addAll(mcVersions)
        environment = CLIENT_AND_SERVER
    }
    curseforge {
        accessToken = providers.environmentVariable("CURSEFORGE_TOKEN")
        projectId = "1161795"
        client = true
        server = true
        minecraftVersions.addAll(mcVersions)
    }
    github {
        accessToken = providers.environmentVariable("GITHUB_TOKEN")
        parent(project(":").tasks.named("publishGithub"))
    }
}
