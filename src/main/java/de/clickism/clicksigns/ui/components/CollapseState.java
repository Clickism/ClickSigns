package de.clickism.clicksigns.ui.components;

import de.clickism.configured.Config;
import de.clickism.configured.ConfigOption;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tracks and persists the collapsed state of collapsible UI sections by key.
 */
public interface CollapseState {
    boolean isCollapsed(String key);

    void setCollapsed(String key, boolean collapsed);

    static CollapseState inMemory(boolean defaultCollapsed) {
        var toggled = new HashSet<String>();
        return new CollapseState() {
            @Override
            public boolean isCollapsed(String key) {
                return defaultCollapsed != toggled.contains(key);
            }

            @Override
            public void setCollapsed(String key, boolean collapsed) {
                if (collapsed == defaultCollapsed) {
                    toggled.remove(key);
                } else {
                    toggled.add(key);
                }
            }
        };
    }

    static CollapseState ofConfig(Config config, ConfigOption<Set<String>> option) {
        return new CollapseState() {
            @Override
            public boolean isCollapsed(String key) {
                var keys = option.get();
                return keys != null && keys.contains(key);
            }

            @Override
            public void setCollapsed(String key, boolean collapsed) {
                var current = option.get();
                var updated = current != null ? new TreeSet<>(current) : new TreeSet<String>();
                boolean changed = collapsed ? updated.add(key) : updated.remove(key);
                if (!changed) return;
                option.set(updated);
                config.save();
            }
        };
    }
}
