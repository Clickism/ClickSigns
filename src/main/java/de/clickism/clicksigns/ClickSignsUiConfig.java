package de.clickism.clicksigns;

import de.clickism.configured.Config;
import de.clickism.configured.ConfigOption;
import de.clickism.configured.json.JsonFormat;

import java.util.Set;

/**
 * Separate client-side configuration for persisting UI state (e.g. collapsed sections in lists).
 */
public interface ClickSignsUiConfig {
    // Use format directly, since service providers cause problems when running in dev for legacy forge.
    Config CONFIG = Config.of("config/ClickSigns/ui_state.json", JsonFormat.json());

    ConfigOption<Set<String>> COLLAPSED_TEXTURE_GROUPS =
        CONFIG.setOption("collapsed_texture_groups", String.class, Set.of());

    ConfigOption<Set<String>> COLLAPSED_TEMPLATE_GROUPS =
        CONFIG.setOption("collapsed_template_groups", String.class, Set.of());
}
