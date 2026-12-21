package de.clickism.clicksigns.registry;

import de.clickism.clicksigns.ClickSigns;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * A registry for categorized entries. Extends the basic {@link Registry} with support for categories.
 * Entries that implement the {@link Categorized} interface can belong to a category, which is represented by the {@link Category} class.
 * Categories are registered separately from entries, and can be retrieved by their identifier.
 *
 * @param <T> the type of the registered entries, which must implement the {@link Categorized} interface
 */
public class CategorizedRegistry<T extends Categorized<T>> extends Registry<T> {
    /**
     * Map from category id to category
     */
    protected final Map<Identifier, Category<T>> categories = new HashMap<>();

    /**
     * Creates a new categorized registry with no default entry.
     */
    public CategorizedRegistry() {
        super();
    }

    /**
     * Creates a new categorized registry with the given default entry.
     *
     * @param defaultEntry the default entry to return when an identifier is not found
     */
    public CategorizedRegistry(T defaultEntry) {
        super(defaultEntry);
    }

    /**
     * Gets the uncategorized category, which is a special category for entries that do not belong to any other category.
     *
     * @return a new uncategorized category
     */
    public Category<T> uncategorized() {
        return new Category<>(
            ClickSigns.identifier("uncategorized"),
            t("clicksigns.category.uncategorized"),
            this,
            Integer.MIN_VALUE
        );
    }

    @Override
    public void register(T entry) {
        super.register(entry);
        // Add to category if it has one when registering
        var categoryId = entry.categoryId();
        if (categoryId == null) return;
        var category = categories.get(categoryId);
        if (category == null) return;
        category.add(entry.identifier());
    }

    /**
     * Registers the given category.
     * Will override any existing category with the same identifier.
     *
     * @param category the category to register
     */
    public void registerCategory(Category<T> category) {
        categories.put(category.identifier(), category);
    }

    /**
     * Gets the category with the given identifier, or null if it doesn't exist.
     *
     * @param id the identifier of the category to get
     * @return the category with the given identifier, or null if it doesn't exist
     */
    public @Nullable Category<T> getCategoryOrNull(Identifier id) {
        return categories.get(id);
    }

    /**
     * Gets the category with the given identifier, or the uncategorized category if it doesn't exist.
     *
     * @param id the identifier of the category to get
     * @return the category with the given identifier, or the uncategorized category if it doesn't exist
     */
    public Category<T> getCategoryOrUncategorized(Identifier id) {
        return categories.getOrDefault(id, uncategorized());
    }

    /**
     * Checks if a category with the given identifier exists in the registry.
     *
     * @param id the identifier to check for
     * @return true if a category with the given identifier exists, false otherwise
     */
    public boolean hasCategory(Identifier id) {
        return categories.containsKey(id);
    }

    /**
     * Gets all registered categories in the registry.
     *
     * @return unmodifiable collection of all registered categories
     */
    public Collection<Category<T>> allCategories() {
        var normalCategories = categories.values();
        var uncategorized = uncategorized();
        return Stream.concat(normalCategories.stream(), Stream.of(uncategorized))
            .toList();
    }

    /**
     * Gets a map of all categories and their resolved entries.
     *
     * @return a map from category to entries
     */
    public Map<Category<T>, Collection<T>> categoryToEntries() {
        return categories.values().stream()
            .collect(Collectors.toMap(
                category -> category,
                Category::resolveEntries
            ));
    }

    /**
     * Gets a map of all categories and their resolved entries, mapped to another type using the given entry mapper function.
     *
     * @param entryMapper a function that maps entries of type T to another type K
     * @param <K>         the type to map entries to
     * @return a map from category to mapped entries
     */
    public <K> Map<Category<T>, Collection<K>> categoryToEntriesAndThen(Function<T, K> entryMapper) {
        return categories.values().stream()
            .collect(Collectors.toMap(
                category -> category,
                category -> category.resolveEntries().stream()
                    .map(entryMapper)
                    .toList()
            ));
    }

    /**
     * Creates a new category with the given identifier and name, associated with this registry.
     *
     * @param identifier the identifier of the category
     * @param name       the display name of the category, or {@code null} for a nameless category
     * @return the created category
     */
    public Category<T> createCategory(Identifier identifier, @Nullable Component name, int priority) {
        return new Category<>(identifier, name, this, priority);
    }

    /**
     * Creates a new category with the given identifier and name, associated with this registry, and registers it.
     *
     * @param identifier the identifier of the category
     * @param name       the display name of the category, or {@code null} for a nameless category
     * @return the created and registered category
     */
    public Category<T> createAndRegisterCategory(Identifier identifier, @Nullable Component name, int priority) {
        var category = createCategory(identifier, name, priority);
        registerCategory(category);
        return category;
    }

    @Override
    public void clear() {
        super.clear();
        categories.clear();
    }
}
