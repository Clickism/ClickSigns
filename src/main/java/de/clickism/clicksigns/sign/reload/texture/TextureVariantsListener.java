package de.clickism.clicksigns.sign.reload.texture;

import com.google.gson.JsonObject;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.reload.SignReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;

import static de.clickism.clicksigns.sign.reload.SignReloadListener.stripExtension;

/**
 * Reload listener for external {@code .variants.json} files under {@code signs/}.
 */
public class TextureVariantsListener implements SignReloadListener {
    public static final String EXTENSION = ".variants.json";

    /**
     * Checks if the path is a {@code .variants.json} file.
     */
    public static boolean isVariantsPath(String path) {
        return path.endsWith(EXTENSION);
    }

    @Override
    public void onReload(ResourceManager manager) {
        SignRegistries.TEXTURE_VARIANTS.clear();
        forEachResource(manager, "", EXTENSION, (location, resource) -> {
            var json = fromJsonOrNull(resource, JsonObject.class, location);
            if (json == null) return;

            var definition = fromJsonOrNull(json, TextureDefinition.class, location);
            if (definition == null) return;

            var id = stripExtension(location, EXTENSION);
            SignRegistries.TEXTURE_VARIANTS.register(new TextureVariantSet(id, definition));
        });
    }
}
