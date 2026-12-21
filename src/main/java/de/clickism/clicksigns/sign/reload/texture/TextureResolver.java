package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.sign.DefinedTexture;
import de.clickism.clicksigns.sign.SignTexture;
import de.clickism.clicksigns.sign.Symbol;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.util.Scale;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Turns {@link PendingTexture}s into {@link DefinedTexture}s by resolving {@code "extends"} chains
 * and checking that tilesets have a tiler.
 */
final class TextureResolver {
    private final Map<Identifier, PendingTexture> pending;
    private final Map<Identifier, DefinedTexture> resolved = new LinkedHashMap<>();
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
        for (var id : pending.keySet()) {
            resolver.resolve(id);
        }
        return resolver.resolved.values();
    }

    /**
     * Resolves one texture by ID (recursively resolving its parent first if it uses {@code "extends"}).
     */
    private @Nullable DefinedTexture resolve(Identifier id) {
        if (resolved.containsKey(id)) {
            return resolved.get(id);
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
            var texture = entry.extendsId() != null
                ? resolveExtended(entry)
                : buildTexture(entry, entry.image(), entry.processors(), null, null, Scale.ONE);
            if (texture == null) {
                failed.add(id);
                return null;
            }
            resolved.put(id, texture);
            return texture;
        } catch (Exception e) {
            ClickSigns.LOGGER.error("Failed to resolve texture {}: {}", id, e.getMessage());
            failed.add(id);
            return null;
        } finally {
            resolving.remove(id);
        }
    }

    /**
     * Resolves a texture that extends another one, copying the parent's image, processors, colors, and scale.
     */
    private @Nullable DefinedTexture resolveExtended(PendingTexture entry) {
        var parentId = entry.extendsId();
        if (!pending.containsKey(parentId)) {
            throw new IllegalArgumentException("Cannot extend unknown defined texture: " + parentId);
        }
        var parent = resolve(parentId);
        if (parent == null) {
            return null;
        }

        // Parent processors go first, then this texture's own processors
        List<TextureProcessor> processors = new ArrayList<>(parent.textureSource().processors());
        processors.addAll(entry.processors());

        var inheritedColors = parent instanceof SignTexture sign ? sign.colorResolver() : null;
        var inheritedPreferredBack = parent instanceof SignTexture sign && sign.preferredBackId() != null
            ? (sign.preferredBackId().equals(sign.identifier()) ? entry.identifier() : sign.preferredBackId())
            : null;
        var inheritedScale = parent instanceof Symbol symbol ? symbol.defaultScale() : Scale.ONE;

        return buildTexture(
            entry,
            parent.textureSource().base(),
            processors,
            inheritedColors,
            inheritedPreferredBack,
            inheritedScale
        );
    }

    /**
     * Validates and creates the final {@link SignTexture} or {@link Symbol}.
     */
    private DefinedTexture buildTexture(
        PendingTexture entry,
        Identifier baseImage,
        List<TextureProcessor> processors,
        @Nullable ColorResolver inheritedColors,
        @Nullable Identifier inheritedPreferredBack,
        Scale inheritedScale
    ) {
        var colorResolver = entry.colors() != null
            ? entry.colors().toColorResolver(inheritedColors)
            : inheritedColors;
        var preferredBackId = resolvePreferredBackId(entry, inheritedPreferredBack);
        Scale defaultScale = entry.defaultScale() != null
            ? entry.defaultScale()
            : inheritedScale;

        // Tilesets need at least one Tiler (own or inherited)
        if (entry.type() == TextureType.TILESET
            && processors.stream().noneMatch(Tiler.class::isInstance)) {
            throw new IllegalArgumentException(
                "Tileset texture must have at least one tiler processor: " + entry.identifier()
            );
        }

        var source = TextureSource.of(baseImage, processors, entry.identifier());
        return entry.type() == TextureType.SYMBOL
            ? new Symbol(entry.identifier(), source, defaultScale, entry.categoryId())
            : new SignTexture(entry.identifier(), entry.type(), source, colorResolver, preferredBackId, entry.categoryId());
    }

    private @Nullable Identifier resolvePreferredBackId(PendingTexture entry, @Nullable Identifier inherited) {
        var raw = entry.preferredBack();
        if (raw == null) {
            return inherited;
        }
        if ("self".equals(raw)) {
            return entry.identifier();
        }
        var id = Identifier.tryParse(raw);
        if (id == null) {
            throw new IllegalArgumentException("Invalid preferredBack value \"" + raw + "\" in " + entry.identifier());
        }
        return id;
    }
}
