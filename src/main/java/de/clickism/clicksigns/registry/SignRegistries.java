package de.clickism.clicksigns.registry;

import de.clickism.clicksigns.sign.DefinedTexture;
import de.clickism.clicksigns.sign.reload.SignReloadListener;
import de.clickism.clicksigns.sign.reload.texture.TextureVariantSet;
import de.clickism.clicksigns.sign.template.Pack;
import de.clickism.clicksigns.sign.template.Template;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Central registry holder for sign-related registries.
 */
public class SignRegistries {
    /**
     * Registry for all defined textures (sign textures and symbols).
     * Falls back to stripping {@code .png} so legacy saved texture IDs still resolve
     * after PNGs are replaced by generated variants.
     */
    public static final CategorizedRegistry<DefinedTexture> TEXTURES = new CategorizedRegistry<>() {
        @Override
        public DefinedTexture get(Identifier id) {
            var exact = super.get(id);
            if (exact != null || id == null || !id.getPath().endsWith(".png")) {
                return exact;
            }
            return super.get(SignReloadListener.stripExtension(id, ".png"));
        }
    };
    /**
     * Registry for external texture variant files ({@code .variants.json}).
     */
    public static final Registry<TextureVariantSet> TEXTURE_VARIANTS = new Registry<>();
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
