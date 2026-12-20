package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.registry.Identifiable;
import net.minecraft.resources.Identifier;

/**
 * A named texture variant set loaded from a {@code .variants.json} file.
 * Uses the same JSON format as {@link TextureDefinition}: top-level fields apply to all variants,
 * and individual variants live under {@code "variants"}.
 *
 * @param identifier unique identifier of this variant file (without {@code .variants.json})
 * @param definition the parsed variant set definition
 */
public record TextureVariantSet(
    Identifier identifier,
    TextureDefinition definition
) implements Identifiable {
}
