package de.clickism.clicksigns.registry;

import de.clickism.clicksigns.sign.DefinedTexture;
import de.clickism.clicksigns.sign.StaticTexture;
import de.clickism.clicksigns.sign.TileSet;
import de.clickism.clicksigns.sign.template.Pack;
import de.clickism.clicksigns.sign.template.Template;

import java.util.HashMap;
import java.util.Map;

/**
 * Central registry holder for sign-related registries.
 */
public class SignRegistries {
    /**
     * Registry for all defined textures (sign textures and symbols).
     */
    public static final CategorizedRegistry<DefinedTexture> TEXTURES = new CategorizedRegistry<>();

    /**
     * Registry for tile sets.
     */
    public static final CategorizedRegistry<TileSet> TILE_SETS = new CategorizedRegistry<>();
    /**
     * Registry for static textures.
     */
    public static final CategorizedRegistry<StaticTexture> STATIC_TEXTURES = new CategorizedRegistry<>();
    /**
     * Registry for templates.
     */
    public static final CategorizedRegistry<Template> RESOURCE_TEMPLATES = new CategorizedRegistry<>();
    /**
     * Registry for sign packs.
     */
    public static final Map<String, Pack> PACKS = new HashMap<>();

    private SignRegistries() {
        // Singleton
    }
}
