package de.clickism.clicksigns.sign.template;

import de.clickism.clicksigns.util.PackIconLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Represents a sign pack with its metadata.
 *
 * @param namespace   the namespace of the pack, used for resource locations
 * @param name        the display name of the pack
 * @param description the description of the pack
 * @param version     the version of the pack
 * @param author      the author of the pack
 */
public record Pack(
    String namespace,
    Component name,
    @Nullable Component description,
    @Nullable String version,
    @Nullable String author,
    @Nullable Identifier icon
) {
    /**
     * Constructs a Pack with only the namespace and name, leaving other fields as null.
     *
     * @param namespace the namespace of the pack
     * @param name      the display name of the pack
     */
    public Pack(String namespace, Component name) {
        this(namespace, name, null, null, null, null);
    }

    @Override
    public Identifier icon() {
        return icon != null
            ? icon
            // Fallback to pack icon in the namespace if no icon is provided
            : PackIconLoader.getIcon(namespace);
    }
}
