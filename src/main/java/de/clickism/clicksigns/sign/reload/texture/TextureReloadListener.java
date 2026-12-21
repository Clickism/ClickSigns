package de.clickism.clicksigns.sign.reload.texture;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.reload.SignReloadListener;
import de.clickism.clicksigns.sign.texture.TextureType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static de.clickism.clicksigns.sign.reload.SignReloadListener.*;

/**
 * Reload listener for all textures (tilesets, static textures, and symbols).
 * Loads categories and files from all texture folders, resolves {@code "extends"} chains,
 * and registers everything in {@link SignRegistries#TEXTURES}.
 */
public class TextureReloadListener implements SignReloadListener {
    private static final String JSON_EXTENSION = ".json";
    private static final String PNG_EXTENSION = ".png";

    private static final List<TextureDirectory> DIRECTORIES = List.of(
        new TextureDirectory("tilesets", TextureType.TILESET),
        new TextureDirectory("static", TextureType.STATIC),
        new TextureDirectory("symbols", TextureType.SYMBOL)
    );

    @Override
    public void onReload(ResourceManager manager) {
        SignRegistries.TEXTURES.clear();

        // Load all folders first so "extends" can reference textures from other folders too
        Map<Identifier, PendingTexture> pending = new LinkedHashMap<>();
        for (var dir : DIRECTORIES) {
            loadDirectory(manager, dir, pending);
        }

        TextureResolver.resolveAll(pending).forEach(SignRegistries.TEXTURES::register);
    }

    /**
     * Loads categories, PNGs, and JSON files from one texture folder into {@code pending}.
     */
    private void loadDirectory(
        ResourceManager manager,
        TextureDirectory dir,
        Map<Identifier, PendingTexture> pending
    ) {
        var categories = loadCategories(manager, dir.subDirectory());
        var definitions = loadDefinitions(manager, dir, categories);

        // Match each PNG with its JSON file (if it has one)
        forEachResource(manager, dir.subDirectory(), PNG_EXTENSION, (location, resource) -> {
            var baseId = stripExtension(location, PNG_EXTENSION);
            var definitionFile = definitions.remove(baseId);
            var category = findCategory(categories, location);
            var categoryId = category != null ? category.id() : null;
            var defaultDefinition = category != null ? category.defaultDefinition() : null;

            var definition = applyCategoryDefault(definitionFile, defaultDefinition);
            PendingTexture.addTo(pending, baseId, location, dir.type(), categoryId, definition);
        });

        // Any JSON files left over have no matching PNG (standalone definitions)
        definitions.forEach((id, file) -> {
            try {
                var defaultDefinition = file.category() != null ? file.category().defaultDefinition() : null;
                var categoryId = file.category() != null ? file.category().id() : null;
                var definition = applyCategoryDefault(file, defaultDefinition);
                PendingTexture.addTo(pending, id, null, dir.type(), categoryId, definition);
            } catch (Exception e) {
                ClickSigns.LOGGER.error(
                    "Error occurred while processing texture definition {}: {}",
                    file.location(), e.getMessage(), e
                );
            }
        });
    }

    /**
     * Loads all texture JSON files in a folder, keyed by their ID without extension
     * so we can match them to PNGs with the same name.
     */
    private Map<Identifier, DefinitionFile> loadDefinitions(
        ResourceManager manager,
        TextureDirectory dir,
        Map<Identifier, LoadedCategory> categories
    ) {
        var legacyExtension = LegacyTextureCompat.legacyExtensionFor(dir.type());
        Map<Identifier, DefinitionFile> definitions = new LinkedHashMap<>();

        manager.listResources(
            fromRoot(dir.subDirectory()),
            id -> id.getPath().endsWith(JSON_EXTENSION)
                && !isCategoryPath(id.getPath())
                && !TextureVariantsListener.isVariantsPath(id.getPath())
        ).forEach((location, resource) -> {
            try {
                // Check legacy suffix first since ".tileset.json" also ends with ".json"
                var isLegacy = location.getPath().endsWith(legacyExtension);
                var baseId = stripExtension(location, isLegacy ? legacyExtension : JSON_EXTENSION);
                var json = fromJsonOrThrow(resource, JsonObject.class, location);
                var normalized = LegacyTextureCompat.normalizeDefinition(json != null ? json : new JsonObject(), isLegacy);
                var definition = fromJsonOrThrow(normalized, TextureDefinition.class, location);
                if (definition == null) {
                    definition = TextureDefinition.EMPTY;
                }

                // Prefer plain .json over legacy files if both exist
                var existing = definitions.get(baseId);
                if (existing != null && (!existing.isLegacy() || isLegacy)) {
                    ClickSigns.LOGGER.warn("Both {} and {} exist; ignoring {}.", existing.location(), location, location);
                    return;
                }
                if (existing != null) {
                    ClickSigns.LOGGER.warn("Both {} and {} exist; preferring {}.", existing.location(), location, location);
                }

                var category = findCategory(categories, location);
                definitions.put(baseId, new DefinitionFile(location, definition, isLegacy, category));
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Error occurred while loading texture definition {}: {}", location, e.getMessage(), e);
            }
        });
        return definitions;
    }

    /**
     * Loads and registers all {@code _category.json} files in the given folder.
     */
    private Map<Identifier, LoadedCategory> loadCategories(ResourceManager manager, String subDirectory) {
        Map<Identifier, CategoryJson> rawCategories = new LinkedHashMap<>();
        manager.listResources(
            fromRoot(subDirectory),
            id -> isCategoryPath(id.getPath())
        ).forEach((location, resource) -> {
            var json = fromJsonOrNull(resource, JsonObject.class, location);
            if (json == null) return;
            var category = fromJsonOrNull(LegacyTextureCompat.normalizeCategory(json), CategoryJson.class, location);
            if (category == null) return;
            var categoryId = Identifier.tryBuild(location.getNamespace(), stripFileName(location.getPath()));
            if (categoryId == null) return;
            rawCategories.put(categoryId, category);
            SignRegistries.TEXTURES.createAndRegisterCategory(categoryId, category.name(), category.priority());
        });

        Map<Identifier, LoadedCategory> categories = new HashMap<>();
        rawCategories.keySet().forEach(id -> resolveCategory(id, rawCategories, categories));
        return categories;
    }

    /**
     * Resolves a category's effective default definition, inheriting from its parent category
     * when {@code "inherit": true} is set.
     */
    private static LoadedCategory resolveCategory(
        Identifier categoryId,
        Map<Identifier, CategoryJson> rawCategories,
        Map<Identifier, LoadedCategory> resolved
    ) {
        var existing = resolved.get(categoryId);
        if (existing != null) {
            return existing;
        }
        var category = rawCategories.get(categoryId);
        var defaultDefinition = category.defaultDefinition();
        if (category.inherit()) {
            var registered = SignRegistries.TEXTURES.getCategoryOrNull(categoryId);
            var parent = registered != null ? registered.parent() : null;
            if (parent != null && rawCategories.containsKey(parent.identifier())) {
                var parentDefault = resolveCategory(parent.identifier(), rawCategories, resolved).defaultDefinition();
                defaultDefinition = defaultDefinition != null
                    ? defaultDefinition.merge(parentDefault)
                    : parentDefault;
            }
        }
        var loaded = new LoadedCategory(categoryId, defaultDefinition);
        resolved.put(categoryId, loaded);
        return loaded;
    }

    /**
     * Merges a file's definition with its category default.
     * Skipped when using {@code "extends"} since the parent already has its own defaults.
     */
    private static TextureDefinition applyCategoryDefault(
        @Nullable DefinitionFile file,
        @Nullable TextureDefinition categoryDefault
    ) {
        if (file == null) {
            return categoryDefault != null ? categoryDefault : TextureDefinition.EMPTY;
        }
        var definition = file.definition();
        if (definition.extendsId() != null) {
            return definition;
        }
        return definition.merge(categoryDefault);
    }

    /**
     * Finds the category for a file by walking up its parent directories.
     */
    private static @Nullable LoadedCategory findCategory(
        Map<Identifier, LoadedCategory> categories,
        Identifier location
    ) {
        var directory = stripFileName(location.getPath());
        while (!directory.isEmpty()) {
            var categoryId = Identifier.tryBuild(location.getNamespace(), directory);
            var category = categories.get(categoryId);
            if (category != null) {
                return category;
            }
            directory = popDirectory(directory);
        }
        return null;
    }

    private record TextureDirectory(String subDirectory, TextureType type) {}

    private record LoadedCategory(Identifier id, @Nullable TextureDefinition defaultDefinition) {}

    /**
     * Represents a texture definition file along with its location and category.
     */
    private record DefinitionFile(
        Identifier location,
        TextureDefinition definition,
        boolean isLegacy,
        @Nullable LoadedCategory category
    ) {}

    /**
     * Represents the JSON structure of a category file.
     */
    protected record CategoryJson(
        @Nullable Component name,
        int priority,
        boolean inherit,
        @SerializedName("default")
        @Nullable TextureDefinition defaultDefinition
    ) {}
}
