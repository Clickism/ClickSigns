package de.clickism.clicksigns.sign.texture;

import java.util.Collection;
import java.util.List;

/**
 * Represents the category of a texture, which determines how it can be used, or where it's loaded from.
 */
public enum TextureType {
    /**
     * Tiled textures, that can be tiled to any size. Located in the tilesets directory.
     */
    TILESET,
    /**
     * Static textures, that have a set size. Located in the static directory.
     */
    STATIC,
    /**
     * Textures that are only allowed to be used as symbols on signs. Located in the symbols directory.
     */
    SYMBOL;

    /**
     * Returns whether this texture type is allowed to be used on signs, as front and back textures.
     *
     * @return true if this texture type is a sign texture, false otherwise
     */
    public boolean isSignTexture() {
        return this == TILESET || this == STATIC;
    }

    /**
     * Textures that are only allowed to be used on signs, as front and back textures.
     * Includes both {@link TILESET} and {@link STATIC}.
     */
    public static final Collection<TextureType> SIGN_TEXTURES = List.of(TILESET, STATIC);
}
