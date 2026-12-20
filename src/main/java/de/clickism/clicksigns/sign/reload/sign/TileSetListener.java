package de.clickism.clicksigns.sign.reload.sign;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.serialization.JsonTagImpl;
import de.clickism.clicksigns.sign.TileSet;
import de.clickism.clicksigns.sign.reload.DefinedTextureListener;
import de.clickism.clicksigns.util.Insets;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

/**
 * Tile set reload listener.
 */
public class TileSetListener extends DefinedTextureListener<TileSetListener.TileSetDefinition, TileSetListener.CategoryJson> {

    public static final String TILESET_EXTENSION = ".tileset.json";
    private static final String TILESET_DIRECTORY = "tilesets";

    /**
     * Creates a new tile set listener.
     */
    public TileSetListener() {
        super(SignRegistries.TILE_SETS, TILESET_DIRECTORY, TILESET_EXTENSION, CategoryJson.class, TileSetDefinition.class);
    }

    @Override
    public void onReload(ResourceManager manager) {
        SignRegistries.TILE_SET_COLOR_RESOLVERS.clear();
        super.onReload(manager);
    }

    @Override
    protected Component categoryName(CategoryJson category) {
        return category.name();
    }

    @Override
    protected int priority(CategoryJson category) {
        return category.priority();
    }

    @Override
    protected void processImage(
        Identifier location,
        Resource resource,
        @Nullable TileSetDefinition definition,
        @Nullable Identifier categoryId,
        @Nullable TileSetListener.CategoryJson category
    ) {
        if (definition == null) {
            throw new IllegalArgumentException("No " + TILESET_EXTENSION + " or category definition found for tile set: " + location);
        }
        if (definition.colors != null) {
            var resolver = definition.colors.toColorResolver();
            SignRegistries.TILE_SET_COLOR_RESOLVERS.put(location, resolver);
        }
        SignRegistries.TILE_SETS.register(definition.toTileSet(location, categoryId));
    }

    /**
     * Tile set json format for tile set definitions.
     *
     * @param insets         edge inset sizes in pixels ({@code {"uniform": n}} or {@code {"top", "right", "bottom", "left"}})
     * @param cornerSize     deprecated uniform corner size in pixels (kept for backwards compatibility)
     * @param tileHorizontal whether the tileset can be tiled horizontally (defaults to {@code true})
     * @param tileVertical   whether the tileset can be tiled vertically (defaults to {@code true})
     * @param colors         optional color definitions for the tile set
     */
    public record TileSetDefinition(
        @Nullable JsonObject insets,
        @Nullable Integer cornerSize,
        @Nullable Boolean tileHorizontal,
        @Nullable Boolean tileVertical,
        @Nullable ColorDefinition colors
    ) {
        TileSet toTileSet(Identifier location, @Nullable Identifier categoryId) {
            return new TileSet(
                location,
                categoryId,
                readInsets(),
                tileHorizontal == null || tileHorizontal,
                tileVertical == null || tileVertical
            );
        }

        private Insets readInsets() {
            if (insets != null) {
                return Insets.codec().readTagOrThrow(new JsonTagImpl(insets));
            }
            if (cornerSize != null) {
                return Insets.uniform(cornerSize);
            }
            throw new IllegalArgumentException("TileSetDefinition must have insets or cornerSize defined.");
        }
    }

    /**
     * Category JSON format for tileset category definitions.
     *
     * @param name name of the category
     * @param priority priority of the category
     */
    protected record CategoryJson(
        Component name,
        int priority,
        @SerializedName("default")
        @Nullable TileSetDefinition defaultDefinition
    ) implements CategoryWithDefault<TileSetDefinition> {
    }
}
