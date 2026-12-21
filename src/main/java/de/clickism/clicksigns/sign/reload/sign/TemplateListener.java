package de.clickism.clicksigns.sign.reload.sign;

import com.google.gson.JsonObject;
import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.reload.SimpleReloadListener;
import de.clickism.clicksigns.sign.template.TemplateParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.jetbrains.annotations.Nullable;

/**
 * Template reload listener.
 */
public class TemplateListener extends SimpleReloadListener<TemplateListener.CategoryJson> {
    public static final String TEMPLATE_EXTENSION = ".template.json";
    private static final String TEMPLATE_DIRECTORY = "templates";

    private static final TemplateParser TEMPLATE_PARSER = new TemplateParser();

    /**
     * Creates a new template listener.
     */
    public TemplateListener() {
        super(SignRegistries.RESOURCE_TEMPLATES, TEMPLATE_DIRECTORY, TEMPLATE_EXTENSION, CategoryJson.class);
    }

    @Override
    protected Component categoryName(CategoryJson category) {
        return category.name();
    }

    @Override
    protected int priority(CategoryJson category) {
        return category.priority();
    }

    @Override
    protected void processResource(
        Identifier location,
        Resource resource,
        @Nullable Identifier categoryId,
        @Nullable CategoryJson category
    ) {
        var json = fromJsonOrThrow(resource, JsonObject.class, location);
        try {
            var template = TEMPLATE_PARSER.parse(json, location, categoryId);
            SignRegistries.RESOURCE_TEMPLATES.register(template);
        } catch (Exception e) {
            ClickSigns.LOGGER.error("Failed to parse template {}: {}", location, e.getMessage());
        }
    }

    /**
     * Category JSON format for template categories.
     *
     * @param name name of the category
     */
    protected record CategoryJson(
        Component name,
        int priority
    ) {
    }
}
