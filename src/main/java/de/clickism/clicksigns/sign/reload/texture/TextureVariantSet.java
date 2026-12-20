package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.registry.Identifiable;
import net.minecraft.resources.Identifier;

import java.util.Map;

/**
 * A named set of texture variants loaded from a {@code .variants.json} file.
 *
 * @param identifier unique identifier of this variant file (without {@code .variants.json})
 * @param variants   map from variant name to its definition
 */
public record TextureVariantSet(
    Identifier identifier,
    Map<String, TextureDefinition> variants
) implements Identifiable {
}
