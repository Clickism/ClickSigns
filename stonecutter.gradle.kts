plugins {
    id("me.modmuss50.mod-publish-plugin")
}

stonecutter active "26.3-fabric"

stonecutter parameters {
    constants.match(current.project.substringAfterLast('-'), Loader.ids)

    // String replacements
    replacements {
        string(current.parsed < "1.21.11") {
            replace("Identifier", "ResourceLocation")
        }
        string(current.parsed < "26.1") {
            replace("GuiGraphicsExtractor", "GuiGraphics")
            replace("net.minecraft.client.renderer.rendertype.RenderType", "net.minecraft.client.renderer.RenderType")

            // Datagen
            replace("FabricPackOutput", "FabricDataOutput")
            replace("FabricBlockLootSubProvider", "FabricBlockLootTableProvider")
            replace("FabricTagsProvider", "FabricTagProvider")
            replace("BlockTagsProvider", "BlockTagProvider")
        }
    }
}

val modVersion = prop("mod.version")
version = modVersion

publishMods {
    version = modVersion
    displayName = modVersion
    type = STABLE
    changelog = changelogText
    github {
        accessToken = providers.environmentVariable("GITHUB_TOKEN")
        repository = "Clickism/ClickSigns"
        tagName = modVersion
        commitish = "master"
        allowEmptyFiles = true
    }
}
