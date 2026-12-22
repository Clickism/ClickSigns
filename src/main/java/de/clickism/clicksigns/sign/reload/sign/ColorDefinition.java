package de.clickism.clicksigns.sign.reload.sign;

import de.clickism.clicksigns.sign.color.ColorResolver;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;

/**
 * Represents a color definition that maps color names to their corresponding color values.
 * Uses {@link LinkedHashMap} to preserve declaration order when colors reference earlier definitions.
 */
public class ColorDefinition extends LinkedHashMap<String, String> {
    /**
     * Converts this color definition to a ColorResolver.
     *
     * @return a ColorResolver that can resolve colors based on this definition
     */
    public ColorResolver toColorResolver() {
        return toColorResolver(null);
    }

    /**
     * Converts this color definition to a ColorResolver, delegating unresolved colors to the given parent resolver
     * (or the default color resolver if {@code parent} is {@code null}).
     *
     * @param parent optional parent resolver to inherit from
     * @return a ColorResolver that resolves colors defined here with fallback to {@code parent}
     */
    public ColorResolver toColorResolver(@Nullable ColorResolver parent) {
        var resolver = parent != null ? ColorResolver.withParent(parent) : ColorResolver.withDefault();
        this.forEach(resolver::tryParseAndDefine);
        return resolver;
    }
}
