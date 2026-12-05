package de.clickism.clicksigns.sign.template;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.sign.RoadSign;
import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles loading/saving of personal templates stored in .minecraft/sign_templates
 */
public class LocalTemplateManager {
    private static final String LOCAL_TEMPLATE_DIR = "sign_templates";

    private final Map<Path, Template> templates = new ConcurrentHashMap<>();

    private final Path root;
    private final LocalTemplateLoader loader;

    /**
     * Creates a new LocalTemplateManager.
     * The local template directory is located at .minecraft/sign_templates
     */
    public LocalTemplateManager() {
        this.root = Minecraft.getInstance().gameDirectory.toPath().resolve(LOCAL_TEMPLATE_DIR);
        this.loader = new LocalTemplateLoader(root);
    }

    /**
     * Initializes the local template manager by loading all templates from the local template directory.
     */
    public void initialize() {
        loader.tryProcessAll(templates::put);
    }

    /**
     * Reloads the local templates from the local template directory.
     */
    public void reload() {
        templates.clear();
        initialize();
    }

    /**
     * Returns an unmodifiable collection of all loaded templates.
     *
     * @return an unmodifiable collection of all loaded templates
     */
    public Collection<Template> templates() {
        return Collections.unmodifiableCollection(templates.values());
    }

    /**
     * Deletes a template from the local template directory.
     *
     * @param template the template to delete
     */
    public void deleteTemplate(Template template) {
        var path = templates.entrySet().stream()
            .filter(entry -> entry.getValue().equals(template))
            .map(Map.Entry::getKey)
            .findFirst()
            .orElse(null);
        if (path != null) {
            try {
                loader.deleteTemplate(path);
                templates.remove(path);
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Failed to delete local template: {}", template.meta().name(), e);
            }
        }
    }

    /**
     * Saves a road sign as a template to the local template directory.
     *
     * @param meta         the metadata for the template
     * @param sign         the road sign to save as a template
     * @param includeTexts whether to include texts in the template
     */
    public void saveAsTemplate(Template.Meta meta, RoadSign sign, boolean includeTexts) {
        var pathName = cleanName(meta.name().getString());
        var path = root.resolve(pathName + ".template.json");
        int counter = 1;
        while (path.toFile().exists()) {
            path = root.resolve(pathName + "_" + counter + ".template.json");
            counter++;
        }
        saveAsTemplate(path, meta, sign, includeTexts);
    }

    /**
     * Saves a road sign as a template to the specified path.
     *
     * @param path         the path to save the template to
     * @param meta         the metadata for the template
     * @param sign         the road sign to save as a template
     * @param includeTexts whether to include texts in the template
     */
    public void saveAsTemplate(Path path, Template.Meta meta, RoadSign sign, boolean includeTexts) {
        loader.saveAsTemplate(path, meta, sign, includeTexts);
    }

    /**
     * Cleans a name to be used as a file name.
     *
     * @param name the name to clean
     * @return the cleaned name
     */
    public static String cleanName(String name) {
        return name.toLowerCase().replaceAll("[^a-z0-9_\\-.]", "_");
    }

    /**
     * Returns the path to the local template directory.
     *
     * @return the path to the local template directory
     */
    public static Path localTemplateDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve(LOCAL_TEMPLATE_DIR);
    }
}
