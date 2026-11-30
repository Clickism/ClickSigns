package de.clickism.clicksigns.sign.template;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Represents a sign pack with its metadata.
 *
 * @param name        the display name of the pack
 * @param description the description of the pack
 * @param version     the version of the pack
 * @param author     the author of the pack
 */
public record Pack(
    Component name,
    @Nullable Component description,
    @Nullable String version,
    @Nullable String author,
    @Nullable Identifier icon
) {
    /**
     * Creates a sign pack with only a name.
     *
     * @param name the display name of the pack
     */
    public Pack(Component name) {
        this(name, null, null, null, null);
    }
}
