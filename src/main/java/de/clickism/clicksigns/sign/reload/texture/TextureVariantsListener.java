package de.clickism.clicksigns.sign.reload.texture;

import com.google.gson.JsonObject;
import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.reload.SignReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.LinkedHashMap;
import java.util.Map;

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
        // Don't limit variants to a set directory
        forEachResource(manager, "", EXTENSION, (location, resource) -> {
            var json = fromJsonOrThrow(resource, JsonObject.class);
            if (json == null) return;

            Map<String, TextureDefinition> variants = new LinkedHashMap<>();
            for (var entry : json.entrySet()) {
                if (!entry.getValue().isJsonObject()) {
                    ClickSigns.LOGGER.error("Variant \"{}\" in {} is not a JSON object; skipping.", entry.getKey(), location);
                    continue;
                }
                var normalized = LegacyTextureCompat.normalizeDefinition(entry.getValue().getAsJsonObject(), false);
                var definition = fromJsonOrThrow(normalized, TextureDefinition.class);
                variants.put(entry.getKey(), definition != null ? definition : TextureDefinition.EMPTY);
            }

            var id = stripExtension(location, EXTENSION);
            SignRegistries.TEXTURE_VARIANTS.register(new TextureVariantSet(id, variants));
        });
    }
}
