package de.clickism.clicksigns.sign.reload.texture;

import com.google.gson.JsonObject;
import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.reload.SignReloadListener;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static de.clickism.clicksigns.sign.reload.SignReloadListener.stripExtension;

/**
 * Reload listener for reusable {@code .preset.json} files under {@code signs/}.
 * Resolves preset-to-preset {@code "preset"} chains (with cycle detection) before
 * registering flattened {@link TexturePreset}s into {@link SignRegistries#TEXTURE_PRESETS}.
 */
public class TexturePresetsListener implements SignReloadListener {
    public static final String EXTENSION = ".preset.json";

    /**
     * Checks if the path is a {@code .preset.json} file.
     */
    public static boolean isPresetPath(String path) {
        return path.endsWith(EXTENSION);
    }

    @Override
    public void onReload(ResourceManager manager) {
        SignRegistries.TEXTURE_PRESETS.clear();

        Map<Identifier, TextureDefinition> rawPresets = new LinkedHashMap<>();
        forEachResource(manager, "", EXTENSION, (location, resource) -> {
            var json = fromJsonOrNull(resource, JsonObject.class, location);
            if (json == null) return;

            var definition = fromJsonOrNull(json, TextureDefinition.class, location);
            if (definition == null) return;

            rawPresets.put(stripExtension(location, EXTENSION), definition);
        });

        resolveAll(rawPresets).forEach((id, definition) ->
            SignRegistries.TEXTURE_PRESETS.register(new TexturePreset(id, definition))
        );
    }

    private static Map<Identifier, TextureDefinition> resolveAll(Map<Identifier, TextureDefinition> rawPresets) {
        Map<Identifier, TextureDefinition> resolved = new LinkedHashMap<>();
        Set<Identifier> resolving = new HashSet<>();
        Set<Identifier> failed = new HashSet<>();

        for (var id : rawPresets.keySet()) {
            resolve(id, rawPresets, resolved, resolving, failed);
        }
        return resolved;
    }

    private static @Nullable TextureDefinition resolve(
        Identifier id,
        Map<Identifier, TextureDefinition> rawPresets,
        Map<Identifier, TextureDefinition> resolved,
        Set<Identifier> resolving,
        Set<Identifier> failed
    ) {
        if (resolved.containsKey(id)) {
            return resolved.get(id);
        }
        if (failed.contains(id)) {
            return null;
        }
        if (!resolving.add(id)) {
            ClickSigns.LOGGER.error("Circular texture \"preset\" dependency detected involving {}", id);
            failed.add(id);
            return null;
        }

        try {
            var definition = rawPresets.get(id);
            if (definition == null) {
                return null;
            }
            if (definition.preset() != null) {
                var parentId = stripExtension(definition.preset(), EXTENSION);
                if (!rawPresets.containsKey(parentId)) {
                    ClickSigns.LOGGER.error("Preset {} references unknown preset \"{}\"", id, definition.preset());
                    failed.add(id);
                    return null;
                }
                var parent = resolve(parentId, rawPresets, resolved, resolving, failed);
                if (parent == null) {
                    failed.add(id);
                    return null;
                }
                definition = definition.withDefaults(parent).withoutPreset();
            }
            resolved.put(id, definition);
            return definition;
        } finally {
            resolving.remove(id);
        }
    }
}
