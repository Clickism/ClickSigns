package de.clickism.clicksigns.sign;

import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Represents a sign texture (either tiled or static) that can be used on a road sign or plate.
 *
 * @param identifier    unique identifier of the sign texture
 * @param type          texture type, must be one of {@link TextureType#SIGN_TEXTURES}
 * @param textureSource texture source for this sign texture (including any {@code Tiler} processor for tilesets)
 * @param colorResolver   optional color resolver associated with this sign texture
 * @param preferredBackId optional identifier of the preferred back texture (equals {@link #identifier()} to mirror the front)
 * @param categoryId      optional category identifier for grouping in the sign editor
 */
public record SignTexture(
    Identifier identifier,
    TextureType type,
    TextureSource textureSource,
    @Nullable ColorResolver colorResolver,
    @Nullable Identifier preferredBackId,
    @Nullable Identifier categoryId
) implements DefinedTexture {
    public SignTexture {
        if (!type.isSignTexture()) {
            throw new IllegalArgumentException(
                "SignTexture type must be a sign texture type, got: " + type
            );
        }
    }

    /**
     * Returns whether this sign texture is a tileset.
     *
     * @return {@code true} if {@link #type()} is {@link TextureType#TILESET}
     */
    public boolean isTileset() {
        return type == TextureType.TILESET;
    }

    /**
     * Returns a texture source for this sign texture resized to the given pixel dimensions,
     * if this texture source is resizable.
     *
     * @param width  desired width in pixels
     * @param height desired height in pixels
     * @return the resized texture source, or {@link #textureSource()} if not resizable
     */
    public TextureSource textureSource(int width, int height) {
        return textureSource.resize(width, height);
    }
}
