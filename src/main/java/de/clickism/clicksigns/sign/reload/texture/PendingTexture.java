package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.reload.sign.ColorDefinition;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.util.Scale;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static de.clickism.clicksigns.sign.reload.SignReloadListener.stripExtension;
import static de.clickism.clicksigns.sign.reload.SignReloadListener.stripFileName;

/**
 * A texture that has been loaded from JSON/PNG but hasn't had its {@code "extends"} parent resolved yet.
 */
record PendingTexture(
    Identifier identifier,
    TextureType type,
    @Nullable Identifier categoryId,
    @Nullable Identifier image,
    @Nullable Identifier extendsId,
    List<TextureProcessor> processors,
    @Nullable ColorDefinition colors,
    @Nullable String preferredBack,
    @Nullable Scale defaultScale
) {
    /**
     * Adds this texture (or its expanded variants) to {@code pending}.
     * If {@code definition} has {@code "variants"} or {@code "variantsFrom"}, only the variants are added,
     * not the base texture itself.
     */
    static void addTo(
        Map<Identifier, PendingTexture> pending,
        Identifier id,
        @Nullable Identifier defaultImage,
        TextureType type,
        @Nullable Identifier categoryId,
        TextureDefinition definition
    ) {
        if (definition.hasVariants()) {
            addVariants(pending, id, defaultImage, type, categoryId, definition);
            return;
        }
        var source = requireSource(id, definition, defaultImage);
        pending.put(id, new PendingTexture(
            id,
            type,
            categoryId,
            source.image(),
            source.extendsId(),
            definition.readProcessors(),
            definition.colors(),
            definition.preferredBack(),
            definition.readDefaultScale()
        ));
    }

    /**
     * Expands {@code variantsFrom} and/or inline {@code variants} into separate entries
     * named {@code <baseId>_<variantName>}.
     */
    private static void addVariants(
        Map<Identifier, PendingTexture> pending,
        Identifier baseId,
        @Nullable Identifier defaultImage,
        TextureType type,
        @Nullable Identifier categoryId,
        TextureDefinition baseDefinition
    ) {
        TextureDefinition externalDefinition = null;
        if (baseDefinition.variantsFrom() != null) {
            var lookupId = stripExtension(baseDefinition.variantsFrom(), TextureVariantsListener.EXTENSION);
            var variantSet = SignRegistries.TEXTURE_VARIANTS.get(lookupId);
            if (variantSet == null) {
                ClickSigns.LOGGER.error("Unknown variants file \"{}\" referenced by {}", baseDefinition.variantsFrom(), baseId);
            } else {
                externalDefinition = variantSet.definition();
            }
        }

        var variants = collectVariantDefinitions(baseId, baseDefinition, externalDefinition);
        if (variants.isEmpty()) {
            return;
        }

        // Merge shared fields from the external .variants.json underneath the base definition
        var sharedDefinition = externalDefinition != null
            ? baseDefinition.merge(externalDefinition)
            : baseDefinition;
        var baseSource = findSource(baseId, sharedDefinition, defaultImage);

        var baseProcessors = sharedDefinition.readProcessors();

        var idPattern = sharedDefinition.variantId() != null
            ? sharedDefinition.variantId()
            : "{base}_{variant}";
        var directory = stripFileName(baseId.getPath());

        for (var entry : variants.entrySet()) {
            var variantName = entry.getKey();
            var variantDefinition = entry.getValue() != null ? entry.getValue() : TextureDefinition.EMPTY;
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
                pending.put(variantId, createVariant(
                    variantId, type, categoryId, sharedDefinition, baseSource, baseProcessors, variantDefinition
                ));
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Error occurred while processing variant {}: {}", variantId, e.getMessage(), e);
            }
        }
    }

    /**
     * Combines external {@code variantsFrom} (if set) with inline {@code variants} (inline overrides external).
     */
    private static Map<String, TextureDefinition> collectVariantDefinitions(
        Identifier baseId,
        TextureDefinition baseDefinition,
        @Nullable TextureDefinition externalDefinition
    ) {
        Map<String, TextureDefinition> combined = new LinkedHashMap<>();
        if (externalDefinition != null && externalDefinition.variants() != null) {
            combined.putAll(externalDefinition.variants());
        }
        if (baseDefinition.variants() != null) {
            combined.putAll(baseDefinition.variants());
        }
        if (combined.isEmpty() && baseDefinition.variantsFrom() == null) {
            ClickSigns.LOGGER.warn("Texture definition {} declares \"variants\" but no variants were found.", baseId);
        }
        return combined;
    }

    /**
     * Builds a single variant entry by merging it with its base definition.
     */
    private static PendingTexture createVariant(
        Identifier variantId,
        TextureType type,
        @Nullable Identifier categoryId,
        TextureDefinition baseDefinition,
        Source baseSource,
        List<TextureProcessor> baseProcessors,
        TextureDefinition variantDefinition
    ) {
        if (variantDefinition.hasVariants()) {
            throw new IllegalArgumentException("Nested \"variants\" or \"variantsFrom\" are not supported.");
        }
        var ownSource = findSource(variantId, variantDefinition, null);

        Source source;
        List<TextureProcessor> processors = new ArrayList<>();
        if (ownSource.isPresent()) {
            // Variant specifies its own image/extends, so start fresh instead of inheriting base processors
            source = ownSource;
            processors.addAll(variantDefinition.readProcessors());
        } else {
            // Inherit base source and append this variant's processors after the base ones
            if (!baseSource.isPresent()) {
                throw new IllegalArgumentException(
                    "Variant " + variantId + " has no \"image\" or \"extends\" on itself or its base definition."
                );
            }
            source = baseSource;
            processors.addAll(baseProcessors);
            processors.addAll(variantDefinition.readProcessors());
        }

        var colors = TextureDefinition.mergeColors(baseDefinition.colors(), variantDefinition.colors());
        var preferredBack = variantDefinition.preferredBack() != null
            ? variantDefinition.preferredBack()
            : baseDefinition.preferredBack();
        var defaultScale = variantDefinition.defaultScale() != null
            ? variantDefinition.readDefaultScale()
            : baseDefinition.readDefaultScale();

        return new PendingTexture(
            variantId,
            type,
            categoryId,
            source.image(),
            source.extendsId(),
            processors,
            colors,
            preferredBack,
            defaultScale
        );
    }

    /**
     * Gets the image/extends source for a definition, throwing if neither is present.
     */
    private static Source requireSource(Identifier id, TextureDefinition definition, @Nullable Identifier defaultImage) {
        var source = findSource(id, definition, defaultImage);
        if (!source.isPresent()) {
            throw new IllegalArgumentException(
                "Standalone texture definition " + id + " must specify either \"image\" or \"extends\"."
            );
        }
        return source;
    }

    /**
     * Picks either {@code "image"} or {@code "extends"} (never both), falling back to {@code defaultImage}.
     */
    private static Source findSource(Identifier id, TextureDefinition definition, @Nullable Identifier defaultImage) {
        if (definition.image() != null && definition.extendsId() != null) {
            throw new IllegalArgumentException(
                "Texture definition " + id + " cannot specify both \"image\" and \"extends\"."
            );
        }
        if (definition.extendsId() != null) {
            return new Source(null, definition.extendsId());
        }
        var image = definition.image() != null ? definition.image() : defaultImage;
        return new Source(image, null);
    }

    private record Source(@Nullable Identifier image, @Nullable Identifier extendsId) {
        boolean isPresent() {
            return image != null || extendsId != null;
        }
    }
}
