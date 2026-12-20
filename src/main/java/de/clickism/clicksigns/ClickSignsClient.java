package de.clickism.clicksigns;

import de.clickism.clicksigns.platform.Platform;
import de.clickism.clicksigns.render.SignLayoutCache;
import de.clickism.clicksigns.sign.reload.sign.*;
import de.clickism.clicksigns.sign.template.LocalTemplateManager;
import de.clickism.clicksigns.sign.texture.source.TextureSource;

/**
 * Client mod class.
 */
public class ClickSignsClient {
    /**
     * Manager for local templates stored in .minecraft/sign_templates
     */
    public static final LocalTemplateManager LOCAL_TEMPLATE_MANAGER = new LocalTemplateManager();

    /**
     * Initializes the client mod.
     */
    public static void initialize() {
        Platform.network().registerClient(); // Register network
        // Local template manager
        LOCAL_TEMPLATE_MANAGER.initialize();
        // Add reload listeners
        Platform.get().addReloadListener(manager -> {
            TextureSource.clearCaches(); // Clear texture source caches on resource reload
            SignLayoutCache.clear(); // Clear cached element layouts (font/texture sizes may change)
        });
        Platform.get().addReloadListener(new PackListener());
        Platform.get().addReloadListener(new TileSetListener());
        Platform.get().addReloadListener(new StaticTextureListener());
        Platform.get().addReloadListener(new SymbolListener());
        Platform.get().addReloadListener(new TemplateListener());
    }
}
