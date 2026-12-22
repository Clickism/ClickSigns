package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.registry.Identifiable;
import net.minecraft.resources.Identifier;

/**
 * A reusable texture preset loaded from a {@code .preset.json} file.
 * Uses the same JSON schema as {@link TextureDefinition} and is already flattened
 * if it chained from another preset.
 *
 * @param identifier unique identifier of this preset (without {@code .preset.json})
 * @param definition the resolved preset definition
 */
public record TexturePreset(
    Identifier identifier,
    TextureDefinition definition
) implements Identifiable {
}
