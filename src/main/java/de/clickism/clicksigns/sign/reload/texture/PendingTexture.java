package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.sign.reload.sign.ColorDefinition;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
    @Nullable Float defaultScale
) {
    /**
     * Adds this texture (or its expanded variants) to {@code pending}.
     * If {@code def} has {@code "variants"}, only the variants are added, not the base texture itself.
     *
     * @param pending the map to add to
     * @param baseId the identifier of the base texture (used for naming variants)
     * @param defaultImage optional default image to use if neither {@code "image"} nor {@code "extends"} is specified in the definition
     * @param type the texture type
     * @param categoryId optional category identifier for this texture
     * @param definition the texture definition to add
     */
    static void addTo(
        Map<Identifier, PendingTexture> pending,
        Identifier id,
        Identifier baseId,
        @Nullable Identifier defaultImage,
        TextureType type,
        @Nullable Identifier categoryId,
        TextureDefinition definition
    ) {
        // Variants declared, add only variants
        if (definition.hasVariants()) {
            addVariants(pending, baseId, defaultImage, type, categoryId, definition);
            return;
        }
        // Add self
        var source = requireSource(id, definition, defaultImage);
        pending.put(id, new PendingTexture(
            id,
            type,
            categoryId,
            source.image(),
            source.extendsId(),
            definition.readProcessors(),
            definition.colors(),
            definition.defaultScale()
        ));
    }

    /**
     * Expands inline {@code "variants"} into separate entries named {@code <baseId>_<variantName>}.
     */
    private static void addVariants(
        Map<Identifier, PendingTexture> pending,
        Identifier baseId,
        @Nullable Identifier defaultImage,
        TextureType type,
        @Nullable Identifier categoryId,
        TextureDefinition baseDefinition
    ) {
        // Base image/extends can be null if every variant defines its own
        var baseSource = findSource(baseId, baseDefinition, defaultImage);
        var baseProcessors = baseDefinition.readProcessors();

        for (var entry : baseDefinition.variants().entrySet()) {
            var variantName = entry.getKey();
            var variantDefinition = entry.getValue() != null
                ? entry.getValue()
                : TextureDefinition.EMPTY;
            var variantId = Identifier.tryBuild(baseId.getNamespace(), baseId.getPath() + "_" + variantName);
            if (variantId == null) {
                ClickSigns.LOGGER.error("Invalid variant name \"{}\" for texture {}; skipping.", variantName, baseId);
                continue;
            }
            try {
                pending.put(variantId, createVariant(
                    variantId, type, categoryId, baseDefinition, baseSource, baseProcessors, variantDefinition
                ));
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Error occurred while processing variant {}: {}", variantId, e.getMessage(), e);
            }
        }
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
            throw new IllegalArgumentException("Nested \"variants\" are not supported.");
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

        // Merge rest manually
        var colors = TextureDefinition.mergeColors(baseDefinition.colors(), variantDefinition.colors());
        var defaultScale = variantDefinition.defaultScale() != null
            ? variantDefinition.defaultScale()
            : baseDefinition.defaultScale();

        return new PendingTexture(
            variantId,
            type,
            categoryId,
            source.image(),
            source.extendsId(),
            processors,
            colors,
            defaultScale
        );
    }

    /**
     * Gets the image/extends source for a definition, throwing if neither is present.
     */
    private static Source requireSource(Identifier id, TextureDefinition def, @Nullable Identifier defaultImage) {
        var source = findSource(id, def, defaultImage);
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
    private static Source findSource(Identifier id, TextureDefinition def, @Nullable Identifier defaultImage) {
        if (def.image() != null && def.extendsId() != null) {
            throw new IllegalArgumentException(
                "Texture definition " + id + " cannot specify both \"image\" and \"extends\"."
            );
        }
        if (def.extendsId() != null) {
            return new Source(null, def.extendsId());
        }
        var image = def.image() != null
            ? def.image()
            : defaultImage;
        return new Source(image, null);
    }

    /**
     * Represents the source of a texture, either an image or an extends reference.
     */
    private record Source(@Nullable Identifier image, @Nullable Identifier extendsId) {
        boolean isPresent() {
            return image != null || extendsId != null;
        }
    }
}
