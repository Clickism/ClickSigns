package de.clickism.clicksigns.sign.reload.texture;

import de.clickism.clicksigns.sign.texture.TextureType;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * A texture entry collected during resource reload before {@code "extends"} chains are resolved
 * into final {@link de.clickism.clicksigns.sign.DefinedTexture} instances.
 *
 * @param identifier unique identifier of this texture
 * @param type       texture type derived from its folder ({@code tilesets}, {@code static}, or {@code symbols})
 * @param categoryId optional category identifier from the nearest enclosing {@code _category.json}
 * @param definition the texture's definition (with presets and category defaults already applied)
 */
record PendingTexture(
    Identifier identifier,
    TextureType type,
    @Nullable Identifier categoryId,
    TextureDefinition definition
) {
}
