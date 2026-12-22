package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.sign.DefinedTexture;
import de.clickism.clicksigns.sign.SignTexture;
import de.clickism.clicksigns.sign.Symbol;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.util.Scale;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Resolves {@code "extends"} chains into flat {@link TextureDefinition}s
 * via {@link TextureDefinition#extendFrom(TextureDefinition)}, validates tilesets, and builds
 * the final {@link DefinedTexture}s.
 */
final class TextureResolver {
    private final Map<Identifier, PendingTexture> pending;
    private final Map<Identifier, TextureDefinition> resolvedDefs = new LinkedHashMap<>();
    /**
     * Currently resolving IDs, used to catch cycles (A -> B -> A)
     */
    private final Set<Identifier> resolving = new HashSet<>();
    /**
     * Failed IDs so we don't log duplicate errors for children of a broken parent
     */
    private final Set<Identifier> failed = new HashSet<>();

    private TextureResolver(Map<Identifier, PendingTexture> pending) {
        this.pending = pending;
    }

    /**
     * Resolves all pending textures, skipping any that fail.
     */
    static Collection<DefinedTexture> resolveAll(Map<Identifier, PendingTexture> pending) {
        var resolver = new TextureResolver(pending);
        List<DefinedTexture> textures = new ArrayList<>(pending.size());
        for (var entry : pending.values()) {
            var resolved = resolver.resolveDefinition(entry.identifier());
            if (resolved == null) {
                continue;
            }
            try {
                textures.add(buildTexture(entry, resolved));
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Failed to build texture {}: {}", entry.identifier(), e.getMessage());
            }
        }
        return textures;
    }

    /**
     * Resolves one texture's {@link TextureDefinition} by recursively resolving its {@code "extends"} parent first.
     */
    private @Nullable TextureDefinition resolveDefinition(Identifier id) {
        if (resolvedDefs.containsKey(id)) {
            return resolvedDefs.get(id);
        }
        if (failed.contains(id)) {
            return null;
        }
        if (!resolving.add(id)) {
            ClickSigns.LOGGER.error("Circular texture \"extends\" dependency detected involving {}", id);
            failed.add(id);
            return null;
        }

        try {
            var entry = pending.get(id);
            if (entry == null) {
                throw new IllegalArgumentException("Unknown pending texture: " + id);
            }
            var definition = entry.definition();
            if (definition.extendsId() != null) {
                var parentId = definition.extendsId();
                if (!pending.containsKey(parentId)) {
                    throw new IllegalArgumentException("Cannot extend unknown defined texture: " + parentId);
                }
                var parentDef = resolveDefinition(parentId);
                if (parentDef == null) {
                    failed.add(id);
                    return null;
                }
                // Clear extendsId so extendFrom derives from parentDef instead of treating it as a fresh source
                definition = definition.withoutExtends().extendFrom(parentDef);
            }
            resolvedDefs.put(id, definition);
            return definition;
        } catch (Exception e) {
            ClickSigns.LOGGER.error("Failed to resolve texture {}: {}", id, e.getMessage());
            failed.add(id);
            return null;
        } finally {
            resolving.remove(id);
        }
    }

    /**
     * Validates a fully resolved definition and constructs its final {@link SignTexture} or {@link Symbol}.
     */
    private static DefinedTexture buildTexture(PendingTexture entry, TextureDefinition definition) {
        List<TextureProcessor> processors = definition.processors() != null ? definition.processors() : List.of();
        if (entry.type() == TextureType.TILESET
            && processors.stream().noneMatch(Tiler.class::isInstance)) {
            throw new IllegalArgumentException(
                "Tileset texture must have at least one tiler processor: " + entry.identifier()
            );
        }

        var source = TextureSource.of(definition.image(), processors, entry.identifier());
        if (entry.type() == TextureType.SYMBOL) {
            var parsedScale = definition.readDefaultScale();
            var defaultScale = parsedScale != null ? parsedScale : Scale.ONE;
            return new Symbol(entry.identifier(), source, defaultScale, entry.categoryId());
        }

        var colorResolver = definition.colors() != null ? definition.colors().toColorResolver() : null;
        var preferredBackId = resolvePreferredBackId(entry.identifier(), definition.preferredBack());
        return new SignTexture(entry.identifier(), entry.type(), source, colorResolver, preferredBackId, entry.categoryId());
    }

    private static @Nullable Identifier resolvePreferredBackId(Identifier textureId, @Nullable String raw) {
        if (raw == null) {
            return null;
        }
        if ("self".equals(raw)) {
            return textureId;
        }
        var id = Identifier.tryParse(raw);
        if (id == null) {
            throw new IllegalArgumentException("Invalid preferredBack value \"" + raw + "\" in " + textureId);
        }
        return id;
    }
}
