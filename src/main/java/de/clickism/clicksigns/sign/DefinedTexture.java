package de.clickism.clicksigns.sign;

import de.clickism.clicksigns.registry.Categorized;
import de.clickism.clicksigns.registry.CategorizedRegistry;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import net.minecraft.resources.Identifier;

/**
 * Represents a texture defined by a resource pack (either a {@link SignTexture} or a {@link Symbol}).
 */
public sealed interface DefinedTexture extends Categorized<DefinedTexture>
    permits SignTexture, Symbol {
    /**
     * Returns the unique identifier of this defined texture.
     *
     * @return the texture identifier
     */
    @Override
    Identifier identifier();

    /**
     * Returns the type of this texture (tileset, static, or symbol).
     *
     * @return the texture type
     */
    TextureType type();

    /**
     * Returns the {@link TextureSource} for this defined texture.
     *
     * @return the texture source
     */
    TextureSource textureSource();

    @Override
    default CategorizedRegistry<DefinedTexture> registry() {
        return SignRegistries.TEXTURES;
    }
}
