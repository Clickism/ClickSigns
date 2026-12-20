package de.clickism.clicksigns.sign;

import de.clickism.clicksigns.registry.Categorized;
import de.clickism.clicksigns.registry.CategorizedRegistry;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.sign.texture.source.processors.Tiler;
import de.clickism.clicksigns.util.Insets;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Represents a tileset
 *
 * @param identifier     the identifier and resource location of the tileset texture
 * @param categoryId     optional category id for this tileset, used for grouping tilesets in the sign editor
 * @param insets         inset sizes for each edge in pixels
 * @param tileHorizontal whether this tileset can be tiled horizontally
 * @param tileVertical   whether this tileset can be tiled vertically
 */
public record TileSet(
    Identifier identifier,
    @Nullable Identifier categoryId,
    Insets insets,
    boolean tileHorizontal,
    boolean tileVertical
) implements Categorized<TileSet> {
    public TileSet(Identifier identifier, @Nullable Identifier categoryId, Insets insets) {
        this(identifier, categoryId, insets, true, true);
    }

    @Override
    public CategorizedRegistry<TileSet> registry() {
        return SignRegistries.TILE_SETS;
    }

    /**
     * Returns a texture source for this tileset, with the given width and height.
     *
     * @param width  the width of the texture in pixels
     * @param height the height of the texture in pixels
     * @return a texture source that provides the texture for this tileset
     */
    public TextureSource textureSource(int width, int height) {
        return new TextureSource(identifier, List.of(
            new Tiler(insets, width, height, tileHorizontal, tileVertical)
        ));
    }
}
