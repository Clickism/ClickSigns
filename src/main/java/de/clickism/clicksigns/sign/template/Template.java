package de.clickism.clicksigns.sign.template;

import de.clickism.clicksigns.registry.Categorized;
import de.clickism.clicksigns.registry.CategorizedRegistry;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.RoadSign;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static de.clickism.clicksigns.util.ComponentUtil.t;

public record Template(
    Meta meta,
    RoadSign signData,
    // Other data
    @NotNull Identifier identifier,
    @Nullable Identifier categoryId
) implements Categorized<Template> {
    /**
     * Builds a road sign based on this template.
     *
     * @return a new RoadSign instance based on this template and the specified dimensions
     */
    public RoadSign roadSign() {
        return signData.withAlignment(RoadSign.DEFAULT_ALIGNMENT);
    }

    @Override
    public CategorizedRegistry<Template> registry() {
        return SignRegistries.RESOURCE_TEMPLATES;
    }

    /**
     * Gets the pack that this template belongs to.
     *
     * @return the pack that this template belongs to, or null if the pack is not found
     */
    public @Nullable Pack pack() {
        return SignRegistries.PACKS.get(identifier.getNamespace());
    }

    /**
     * Checks if this template is a local template.
     *
     * @return true if the template is local, false otherwise
     */
    public boolean isLocal() {
        return identifier.getNamespace().equals(LocalTemplateLoader.LOCAL_TEMPLATE_NAMESPACE);
    }

    /**
     * Metadata for a sign template.
     *
     * @param name   the display name of the template
     * @param author the author of the template
     */
    public record Meta(
        Component name,
        @Nullable Component author
    ) {
        /**
         * Creates a placeholder meta instance with default values.
         *
         * @return a new Meta instance with placeholder values
         */
        public static Meta placeholder() {
            var name = t("clicksigns.template.placeholder.name");
            var author = t("clicksigns.template.placeholder.author");
            return new Meta(name, author);
        }
    }
}
