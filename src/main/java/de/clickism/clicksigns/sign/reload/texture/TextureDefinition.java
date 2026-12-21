package de.clickism.clicksigns.sign.reload.texture;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.annotations.SerializedName;
import de.clickism.clicksigns.serialization.JsonTagImpl;
import de.clickism.clicksigns.sign.reload.sign.ColorDefinition;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.util.Scale;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Unified JSON definition for a defined texture (tileset, static texture, or symbol).
 *
 * @param image         optional raw PNG resource location (uses image only, inherits no processors/metadata)
 * @param extendsId     optional identifier of another defined texture to extend (inherits base, processors, colors, scale)
 * @param processors    optional list of texture processors to apply
 * @param colors        optional color definitions for sign textures
 * @param preferredBack optional preferred back texture for sign textures ({@code "self"} or a texture ID)
 * @param defaultScale  optional default scale for symbols
 * @param variants      optional inline variants to expand from this definition
 * @param variantsFrom  optional identifier of an external {@code .variants.json} file to load variants from
 * @param variantId     optional ID pattern for generated variants (default {@code "{base}_{variant}"}; supports {@code {base}}, {@code {dir}}, {@code {variant}})
 */
public record TextureDefinition(
    @Nullable Identifier image,
    @SerializedName("extends")
    @Nullable Identifier extendsId,
    @Nullable JsonArray processors,
    @Nullable ColorDefinition colors,
    @Nullable String preferredBack,
    @Nullable JsonElement defaultScale,
    @Nullable LinkedHashMap<String, TextureDefinition> variants,
    @Nullable Identifier variantsFrom,
    @Nullable String variantId
) {
    /**
     * Empty definition with all fields unset.
     */
    public static final TextureDefinition EMPTY = new TextureDefinition(
        null, null, null, null, null, null, null, null, null
    );

    /**
     * Returns whether this definition declares inline or external variants.
     */
    public boolean hasVariants() {
        return variantsFrom != null || (variants != null && !variants.isEmpty());
    }

    /**
     * Parses all {@link TextureProcessor}s declared by this definition.
     *
     * @return the parsed list of texture processors
     */
    public List<TextureProcessor> readProcessors() {
        if (processors == null) {
            return List.of();
        }
        List<TextureProcessor> result = new ArrayList<>(processors.size());
        for (var element : processors) {
            var processor = TextureProcessor.codec().readTagOrThrow(new JsonTagImpl(element.getAsJsonObject()));
            result.add(processor);
        }
        return result;
    }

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
            float x = obj.has("x") ? obj.get("x").getAsFloat() : 1.0f;
            float y = obj.has("y") ? obj.get("y").getAsFloat() : 1.0f;
            return new Scale(x, y);
        }
        throw new IllegalArgumentException("Invalid defaultScale: " + defaultScale);
    }

    /**
     * Merges this definition with another definition, with this definition taking precedence.
     * <p>
     * The merge is performed field-by-field, with non-null fields from this definition overriding those from the other definition.
     * @param other the other definition to merge with
     * @return a new {@link TextureDefinition} representing the merged result
     */
    public TextureDefinition merge(@Nullable TextureDefinition other) {
        if (other == null) {
            return this;
        }
        return new TextureDefinition(
            image != null
                ? image
                : other.image,
            extendsId != null
                ? extendsId
                : other.extendsId,
            processors != null
                ? processors
                : other.processors,
            mergeColors(other.colors, colors),
            preferredBack != null
                ? preferredBack
                : other.preferredBack,
            defaultScale != null
                ? defaultScale
                : other.defaultScale,
            variants != null
                ? variants
                : other.variants,
            variantsFrom != null
                ? variantsFrom
                : other.variantsFrom,
            variantId != null
                ? variantId
                : other.variantId
        );
    }

    /**
     * Merges two optional {@link ColorDefinition}s key-by-key, with {@code override} taking precedence.
     *
     * @param base     base color definitions, or {@code null}
     * @param override overriding color definitions, or {@code null}
     * @return merged color definitions, or {@code null} if both inputs are {@code null}
     */
    public static @Nullable ColorDefinition mergeColors(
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
}
