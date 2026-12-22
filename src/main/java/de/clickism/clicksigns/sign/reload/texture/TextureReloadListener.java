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
 * <p>
 * Runs in three explicit passes (after {@link TexturePresetsListener} has loaded all presets):
 * <ol>
 *     <li><b>Load &amp; apply defaults:</b> load categories (with presets and {@code "inherit": true}),
 *     pair PNGs with {@code .json} files, and layer presets and category defaults underneath each entry.</li>
 *     <li><b>Expand variants:</b> flatten any definition with {@code "variants"} into individual entries
 *     derived from the base via {@link TextureDefinition#extendFrom(TextureDefinition)}.</li>
 *     <li><b>Resolve &amp; register:</b> resolve {@code "extends"} chains across all folders and register
 *     the resulting {@link de.clickism.clicksigns.sign.DefinedTexture}s in {@link SignRegistries#TEXTURES}.</li>
 * </ol>
 */
public class TextureReloadListener implements SignReloadListener {
    private static final String JSON_EXTENSION = ".json";
    private static final String PNG_EXTENSION = ".png";
    private static final String DEFAULT_VARIANT_ID_PATTERN = "{base}_{variant}";

    private static final List<TextureDirectory> DIRECTORIES = List.of(
        new TextureDirectory("tilesets", TextureType.TILESET),
        new TextureDirectory("static", TextureType.STATIC),
        new TextureDirectory("symbols", TextureType.SYMBOL)
    );

    @Override
    public void onReload(ResourceManager manager) {
        SignRegistries.TEXTURES.clear();

        // Pass 1: Load categories, PNGs, and JSONs across all folders with presets & defaults applied
        Map<Identifier, PendingTexture> rawEntries = new LinkedHashMap<>();
        for (var dir : DIRECTORIES) {
            loadDirectory(manager, dir, rawEntries);
        }

        // Pass 2: Flatten variants into individual pending entries
        Map<Identifier, PendingTexture> flattened = expandVariants(rawEntries);

        // Pass 3: Resolve "extends" chains and register final textures
        TextureResolver.resolveAll(flattened).forEach(SignRegistries.TEXTURES::register);
    }

    /**
     * Pass 1 (per directory): loads categories, pairs PNGs with JSONs, applies presets and category defaults,
     * and collects raw entries into {@code out}.
     */
    private void loadDirectory(
        ResourceManager manager,
        TextureDirectory dir,
        Map<Identifier, PendingTexture> out
    ) {
        var categories = loadCategories(manager, dir.subDirectory());
        var definitions = loadDefinitions(manager, dir, categories);

        // Match each PNG with its JSON file (if it has one)
        forEachResource(manager, dir.subDirectory(), PNG_EXTENSION, (location, resource) -> {
            var baseId = stripExtension(location, PNG_EXTENSION);
            var definitionFile = definitions.remove(baseId);
            var category = findCategory(categories, location);
            var resolved = buildEntryDefinition(baseId, location, definitionFile, category);
            out.put(baseId, new PendingTexture(baseId, dir.type(), category != null
                ? category.id()
                : null, resolved));
        });

        // Remaining JSON files have no matching PNG (standalone definitions)
        definitions.forEach((id, file) -> {
            try {
                var category = file.category();
                var resolved = buildEntryDefinition(id, null, file, category);
                out.put(id, new PendingTexture(id, dir.type(), category != null
                    ? category.id()
                    : null, resolved));
            } catch (Exception e) {
                ClickSigns.LOGGER.error(
                    "Error occurred while processing texture definition {}: {}",
                    file.location(), e.getMessage(), e
                );
            }
        });
    }

    /**
     * Applies a file's preset, merges its category default (unless it uses {@code "extends"}),
     * and attaches the paired PNG as {@code image} when no explicit source is declared.
     */
    private static TextureDefinition buildEntryDefinition(
        Identifier id,
        @Nullable Identifier pairedPng,
        @Nullable DefinitionFile file,
        @Nullable LoadedCategory category
    ) {
        var categoryDefault = category != null
            ? category.defaultDefinition()
            : null;
        var def = file != null
            ? applyPreset(file.definition(), id)
            : TextureDefinition.EMPTY;

        // Skip category defaults when extending another texture, since the parent carries its own defaults
        if (def.extendsId() == null) {
            def = def.withDefaults(categoryDefault);
        }
        if (!def.hasOwnSource() && pairedPng != null) {
            def = def.withImage(pairedPng);
        }
        return def;
    }

    /**
     * Expands every entry that declares {@code "variants"} into individual pending entries
     * derived from the base definition, and validates non-variant entries.
     */
    private static Map<Identifier, PendingTexture> expandVariants(Map<Identifier, PendingTexture> rawEntries) {
        Map<Identifier, PendingTexture> flattened = new LinkedHashMap<>();

        for (var entry : rawEntries.values()) {
            var baseDef = entry.definition();
            if (!baseDef.hasVariants()) {
                try {
                    validateSource(entry.identifier(), baseDef);
                    flattened.put(entry.identifier(), entry);
                } catch (Exception e) {
                    ClickSigns.LOGGER.error(
                        "Error occurred while processing texture {}: {}",
                        entry.identifier(), e.getMessage()
                    );
                }
                continue;
            }

            if (baseDef.image() != null && baseDef.extendsId() != null) {
                ClickSigns.LOGGER.error(
                    "Texture definition {} cannot specify both \"image\" and \"extends\".",
                    entry.identifier()
                );
                continue;
            }

            var baseId = entry.identifier();
            var idPattern = baseDef.variantId() != null
                ? baseDef.variantId()
                : DEFAULT_VARIANT_ID_PATTERN;
            var directory = stripFileName(baseId.getPath());

            for (var variantEntry : baseDef.variants().entrySet()) {
                var variantName = variantEntry.getKey();
                var variantPath = idPattern
                    .replace("{base}", baseId.getPath())
                    .replace("{dir}", directory)
                    .replace("{variant}", variantName);
                var variantId = Identifier.tryBuild(baseId.getNamespace(), variantPath);
                if (variantId == null) {
                    ClickSigns.LOGGER.error("Invalid variant name \"{}\" for texture {}; skipping.", variantName, baseId);
                    continue;
                }

                try {
                    var rawVariant = variantEntry.getValue() != null
                        ? variantEntry.getValue()
                        : TextureDefinition.EMPTY;
                    var variantDef = applyPreset(rawVariant, variantId);
                    if (variantDef.hasVariants()) {
                        throw new IllegalArgumentException("Nested \"variants\" are not supported.");
                    }
                    var derived = variantDef.extendFrom(baseDef);
                    if (!derived.hasOwnSource()) {
                        throw new IllegalArgumentException(
                            "Variant " + variantId + " has no \"image\" or \"extends\" on itself or its base definition."
                        );
                    }
                    flattened.put(variantId, new PendingTexture(variantId, entry.type(), entry.categoryId(), derived));
                } catch (Exception e) {
                    ClickSigns.LOGGER.error("Error occurred while processing variant {}: {}", variantId, e.getMessage());
                }
            }
        }
        return flattened;
    }

    private static void validateSource(Identifier id, TextureDefinition definition) {
        if (definition.image() != null && definition.extendsId() != null) {
            throw new IllegalArgumentException(
                "Texture definition " + id + " cannot specify both \"image\" and \"extends\"."
            );
        }
        if (!definition.hasOwnSource()) {
            throw new IllegalArgumentException(
                "Standalone texture definition " + id + " must specify either \"image\" or \"extends\"."
            );
        }
    }

    /**
     * Merges a referenced {@code .preset.json} underneath {@code definition} if {@code "preset"} is set.
     */
    private static TextureDefinition applyPreset(TextureDefinition definition, Identifier sourceId) {
        if (definition.preset() == null) {
            return definition;
        }
        var lookupId = stripExtension(definition.preset(), TexturePresetsListener.EXTENSION);
        var preset = SignRegistries.TEXTURE_PRESETS.get(lookupId);
        if (preset == null) {
            ClickSigns.LOGGER.error("Unknown preset \"{}\" referenced by {}", definition.preset(), sourceId);
            return definition.withoutPreset();
        }
        return definition.withDefaults(preset.definition()).withoutPreset();
    }

    /**
     * Loads all texture JSON files in a folder, keyed by their ID without extension
     * so they can be matched to PNGs with the same name.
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
                  && !TexturePresetsListener.isPresetPath(id.getPath())
        ).forEach((location, resource) -> {
            try {
                // Check legacy suffix first since ".tileset.json" also ends with ".json"
                var isLegacy = location.getPath().endsWith(legacyExtension);
                var baseId = stripExtension(location, isLegacy
                    ? legacyExtension
                    : JSON_EXTENSION);
                var json = fromJsonOrThrow(resource, JsonObject.class, location);
                var normalized = LegacyTextureCompat.normalizeDefinition(json != null
                    ? json
                    : new JsonObject(), isLegacy);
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
     * Loads and registers all {@code _category.json} files in the given folder,
     * resolving each category's preset and optional {@code "inherit": true} chain.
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
     * Resolves a category's effective default definition by expanding its preset first,
     * then inheriting from its parent category when {@code "inherit": true} is set.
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
        var defaultDef = category.defaultDefinition() != null
            ? applyPreset(category.defaultDefinition(), categoryId)
            : null;
        if (category.inherit()) {
            var registered = SignRegistries.TEXTURES.getCategoryOrNull(categoryId);
            var parent = registered != null
                ? registered.parent()
                : null;
            if (parent != null && rawCategories.containsKey(parent.identifier())) {
                var parentDefault = resolveCategory(parent.identifier(), rawCategories, resolved).defaultDefinition();
                defaultDef = defaultDef != null
                    ? defaultDef.withDefaults(parentDefault)
                    : parentDefault;
            }
        }
        var loaded = new LoadedCategory(categoryId, defaultDef);
        resolved.put(categoryId, loaded);
        return loaded;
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

    private record DefinitionFile(
        Identifier location,
        TextureDefinition definition,
        boolean isLegacy,
        @Nullable LoadedCategory category
    ) {}

    protected record CategoryJson(
        @Nullable Component name,
        int priority,
        boolean inherit,
        @SerializedName("default")
        @Nullable TextureDefinition defaultDefinition
    ) {}
}
