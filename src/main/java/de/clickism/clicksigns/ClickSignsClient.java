package de.clickism.clicksigns;

import de.clickism.clicksigns.platform.Platform;
import de.clickism.clicksigns.render.SignLayoutCache;
import de.clickism.clicksigns.sign.reload.sign.*;
import de.clickism.clicksigns.sign.reload.texture.TexturePresetsListener;
import de.clickism.clicksigns.sign.reload.texture.TextureReloadListener;
import de.clickism.clicksigns.sign.template.LocalTemplateManager;
import de.clickism.clicksigns.sign.texture.source.TextureCache;
import de.clickism.clicksigns.ui.screen.texture.GameTextureCatalog;
import de.clickism.configured.LoadPolicy;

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
        // Load persisted UI state
        ClickSignsUiConfig.CONFIG.load(LoadPolicy.IGNORE_MISSING_FILE);
        // Local template manager
        LOCAL_TEMPLATE_MANAGER.initialize();
        // Add reload listeners
        Platform.get().addReloadListener(manager -> {
            TextureCache.clear(); // Clear texture caches on resource reload
            SignLayoutCache.clear(); // Clear cached element layouts (font/texture sizes may change)
            GameTextureCatalog.clearCache(); // Clear cached game texture catalog
        });
        Platform.get().addReloadListener(new PackListener());
        Platform.get().addReloadListener(new TexturePresetsListener());
        Platform.get().addReloadListener(new TextureReloadListener());
        Platform.get().addReloadListener(new TemplateListener());
    }
}
