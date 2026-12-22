package de.clickism.clicksigns.sign.reload.texture;

import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;
import de.clickism.clicksigns.sign.reload.sign.ColorDefinition;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.util.Scale;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Unified JSON definition for a texture (tileset, static texture, or symbol), category default,
 * variant entry, or reusable {@code .preset.json}.
 *
 * @param image         optional raw PNG resource location (uses image only, inherits no processors/metadata)
 * @param extendsId     optional identifier of another defined texture to extend
 * @param preset        optional identifier of a {@code .preset.json} file to merge underneath this definition
 * @param processors    optional list of texture processors to apply
 * @param colors        optional color definitions for sign textures
 * @param preferredBack optional preferred back texture for sign textures ({@code "self"} or a texture ID)
 * @param defaultScale  optional default scale for symbols
 * @param variants      optional inline variants to expand from this definition
 * @param variantId     optional ID pattern for generated variants (default {@code "{base}_{variant}"};
 *                      supports {@code {base}}, {@code {dir}}, {@code {variant}})
 */
public record TextureDefinition(
    @Nullable Identifier image,
    @SerializedName("extends")
    @Nullable Identifier extendsId,
    @Nullable Identifier preset,
    @Nullable List<TextureProcessor> processors,
    @Nullable ColorDefinition colors,
    @Nullable String preferredBack,
    @Nullable JsonElement defaultScale,
    @Nullable LinkedHashMap<String, TextureDefinition> variants,
    @Nullable String variantId
) {
    /**
     * Empty definition with all fields unset.
     */
    public static final TextureDefinition EMPTY = new TextureDefinition(
        null, null, null, null, null, null, null, null, null
    );

    /**
     * Parses the optional {@code defaultScale} field, supporting either a single number
     * (uniform scale) or an object with {@code x} and/or {@code y} fields.
     *
     * @return the parsed {@link Scale}, or {@code null} if unset
     */
    public @Nullable Scale readDefaultScale() {
        if (defaultScale == null || defaultScale.isJsonNull()) {
            return null;
        }
        if (defaultScale.isJsonPrimitive() && defaultScale.getAsJsonPrimitive().isNumber()) {
            return Scale.uniform(defaultScale.getAsFloat());
        }
        if (defaultScale.isJsonObject()) {
            var obj = defaultScale.getAsJsonObject();
            float x = obj.has("x")
                ? obj.get("x").getAsFloat()
                : 1.0f;
            float y = obj.has("y")
                ? obj.get("y").getAsFloat()
                : 1.0f;
            return new Scale(x, y);
        }
        throw new IllegalArgumentException("Invalid defaultScale: " + defaultScale);
    }

    /**
     * Returns whether this definition declares any variants to expand.
     */
    public boolean hasVariants() {
        return variants != null && !variants.isEmpty();
    }

    /**
     * Returns whether this definition specifies its own {@code image} or {@code extends} source.
     */
    public boolean hasOwnSource() {
        return image != null || extendsId != null;
    }

    /**
     * Returns a copy of this definition with {@code image} set to the given location.
     */
    public TextureDefinition withImage(@Nullable Identifier image) {
        return new TextureDefinition(
            image, extendsId, preset, processors, colors, preferredBack, defaultScale, variants, variantId
        );
    }

    /**
     * Returns a copy of this definition with {@code preset} cleared (after the preset has been applied).
     */
    public TextureDefinition withoutPreset() {
        if (preset == null) {
            return this;
        }
        return new TextureDefinition(
            image, extendsId, null, processors, colors, preferredBack, defaultScale, variants, variantId
        );
    }

    /**
     * Returns a copy of this definition with {@code extendsId} cleared (used when applying {@link #extendFrom}).
     */
    public TextureDefinition withoutExtends() {
        if (extendsId == null) {
            return this;
        }
        return new TextureDefinition(
            image, null, preset, processors, colors, preferredBack, defaultScale, variants, variantId
        );
    }

    /**
     * Layers this definition on top of {@code defaults} (override semantics).
     * <p>
     * Non-null scalar and list fields from this definition override those from {@code defaults}.
     * Map fields ({@code colors} and {@code variants}) are merged key-by-key, with this definition
     * taking precedence on colliding keys.
     *
     * @param defaults fallback definition to merge underneath, or {@code null}
     * @return a new {@link TextureDefinition} combining both
     */
    public TextureDefinition withDefaults(@Nullable TextureDefinition defaults) {
        if (defaults == null) {
            return this;
        }
        return new TextureDefinition(
            image != null
                ? image
                : defaults.image,
            extendsId != null
                ? extendsId
                : defaults.extendsId,
            preset != null
                ? preset
                : defaults.preset,
            processors != null
                ? processors
                : defaults.processors,
            mergeColors(defaults.colors, colors),
            preferredBack != null
                ? preferredBack
                : defaults.preferredBack,
            defaultScale != null
                ? defaultScale
                : defaults.defaultScale,
            mergeVariants(defaults.variants, variants),
            variantId != null
                ? variantId
                : defaults.variantId
        );
    }

    /**
     * Derives this definition from a {@code parent} definition (derivation semantics).
     * <p>
     * Used uniformly for both {@code "extends"} resolution and variant expansion.
     *
     * @param parent the base/parent definition to derive from
     * @return a flat derived {@link TextureDefinition} without preset/variant metadata
     */
    public TextureDefinition extendFrom(TextureDefinition parent) {
        if (image != null && extendsId != null) {
            throw new IllegalArgumentException("Texture definition cannot specify both \"image\" and \"extends\".");
        }
        boolean ownSource = hasOwnSource();
        return new TextureDefinition(
            ownSource
                ? image
                : parent.image,
            ownSource
                ? extendsId
                : parent.extendsId,
            null,
            // Concat processors if no source override
            ownSource
                ? processors
                : concatProcessors(parent.processors, processors),
            mergeColors(parent.colors, colors),
            preferredBack != null
                ? preferredBack
                : parent.preferredBack,
            defaultScale != null
                ? defaultScale
                : parent.defaultScale,
            null,
            null
        );
    }

    private static @Nullable List<TextureProcessor> concatProcessors(
        @Nullable List<TextureProcessor> first,
        @Nullable List<TextureProcessor> second
    ) {
        if (first == null || first.isEmpty()) {
            return second;
        }
        if (second == null || second.isEmpty()) {
            return first;
        }
        var combined = new ArrayList<TextureProcessor>(first.size() + second.size());
        combined.addAll(first);
        combined.addAll(second);
        return combined;
    }

    private static @Nullable ColorDefinition mergeColors(
        @Nullable ColorDefinition base,
        @Nullable ColorDefinition override
    ) {
        if (base == null && override == null) {
            return null;
        }
        var merged = new ColorDefinition();
        if (base != null) {
            merged.putAll(base);
        }
        if (override != null) {
            merged.putAll(override);
        }
        return merged;
    }

    private static @Nullable LinkedHashMap<String, TextureDefinition> mergeVariants(
        @Nullable LinkedHashMap<String, TextureDefinition> base,
        @Nullable LinkedHashMap<String, TextureDefinition> override
    ) {
        if (base == null && override == null) {
            return null;
        }
        var merged = new LinkedHashMap<String, TextureDefinition>();
        if (base != null) {
            merged.putAll(base);
        }
        if (override != null) {
            merged.putAll(override);
        }
        return merged;
    }
}
