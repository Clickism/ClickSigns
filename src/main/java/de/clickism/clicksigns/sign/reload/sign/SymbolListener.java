package de.clickism.clicksigns.sign.reload.sign;

import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.serialization.JsonTagImpl;
import de.clickism.clicksigns.sign.Symbol;
import de.clickism.clicksigns.sign.reload.DefinedTextureListener;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

/**
 * Symbol reload listener.
 */
public class SymbolListener extends DefinedTextureListener<SymbolListener.SymbolDefinition, SymbolListener.CategoryJson> {
    private static final String SYMBOL_DIRECTORY = "symbols";
    private static final String SYMBOL_EXTENSION = ".symbol.json";

    /**
     * Creates a new symbol listener.
     */
    public SymbolListener() {
        super(SignRegistries.TEXTURES, SYMBOL_DIRECTORY, SYMBOL_EXTENSION, CategoryJson.class, SymbolDefinition.class);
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
        @Nullable SymbolListener.SymbolDefinition definition,
        @Nullable Identifier categoryId,
        @Nullable SymbolListener.CategoryJson category
    ) {
        TextureSource textureSource = TextureSource.ofStatic(location);
        if (definition != null && definition.texture != null) {
            var textureJson = definition.texture;
            textureJson.addProperty("base", location.toString());
            try {
                textureSource = TextureSource.codec().tagReader().read(new JsonTagImpl(textureJson));
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Failed to read texture processors for symbol: {}: {}", location, e.getMessage());
            }
        }
        float defaultScale = definition != null && definition.defaultScale != null
            ? definition.defaultScale
            : 1f;
        var symbol = new Symbol(location, textureSource, defaultScale, categoryId);
        SignRegistries.TEXTURES.register(symbol);
    }

    /**
     * Symbol JSON format for symbol definitions.
     *
     * @param texture supposed to be a {@link TextureSource} object, without the "base" field,
     *                as that is automatically set to the symbol's identifier.
     */
    protected record SymbolDefinition(
        @Nullable JsonObject texture,
        @Nullable Float defaultScale
    ) {
    }

    /**
     * Category JSON format for symbol categories.
     * Important: The category JSON will assign its category to all symbols in the same directory as the JSON file.
     *
     * @param name name of the category
     */
    protected record CategoryJson(
        Component name,
        int priority,
        @SerializedName("default")
        @Nullable SymbolDefinition defaultDefinition
    ) implements CategoryWithDefault<SymbolDefinition> {
    }
}
