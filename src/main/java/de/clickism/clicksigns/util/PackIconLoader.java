package de.clickism.clicksigns.util;

import com.mojang.blaze3d.platform.NativeImage;
import de.clickism.clicksigns.ClickSigns;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Utility class for loading pack icons from resource packs.
 */
public class PackIconLoader {
    private static final Map<String, Optional<Identifier>> CACHE = new HashMap<>();

    /**
     * Retrieves the icon for the given namespace, loading it from the resource packs if necessary.
     *
     * @param namespace the namespace of the pack
     * @return the Identifier of the pack icon, or null if no icon could be found
     */
    public static @Nullable Identifier getIcon(String namespace) {
        return CACHE.computeIfAbsent(namespace, PackIconLoader::loadIcon)
            .orElse(null);
    }

    /**
     * Attempts to load the pack icon for the given namespace from the resource packs.
     * @param namespace the namespace of the pack
     * @return an Optional containing the Identifier of the loaded icon, or an empty Optional if the icon could not be loaded
     */
    private static Optional<Identifier> loadIcon(String namespace) {
        if (namespace == null || namespace.isEmpty()) {
            return Optional.empty();
        }
        var client = Minecraft.getInstance();
        var textureId = ClickSigns.identifier("pack_icons/" + namespace);
        var resourceManager = client.getResourceManager();

        for (PackResources pack : resourceManager.listPacks().toList()) {
            if (!pack.getNamespaces(PackType.CLIENT_RESOURCES).contains(namespace)) {
                continue;
            }
            var iconSupplier = pack.getRootResource("pack.png");
            if (iconSupplier == null) {
                break;
            }
            try (var stream = iconSupplier.get()) {
                var image = NativeImage.read(stream);
                var texture = new DynamicTexture(textureId::toString, image);
                client.getTextureManager().register(textureId, texture);
                return Optional.of(textureId);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        return Optional.empty();
    }

    /**
     * Clears the cache of loaded pack icons.
     */
    public static void clearCache() {
        CACHE.clear();
    }
}