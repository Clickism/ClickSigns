package de.clickism.clicksigns.registry;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Represents a category of symbols.
 */
public class Category<T extends Categorized<T>> {
    public static final Comparator<Category<?>> ORDER =
        Comparator.comparingInt((Category<?> c) -> -c.priority())
            .thenComparing(c -> !c.isNameless())
            .thenComparing(Category::sortKey, String.CASE_INSENSITIVE_ORDER);
    private final Identifier identifier;
    private final @Nullable Component name;
    private final Set<Identifier> entries = new LinkedHashSet<>();
    private final CategorizedRegistry<T> registry;
    private final int priority;

    /**
     * Creates a new category with the given name.
     *
     * @param identifier the unique identifier for this category
     * @param name       the name of the category, or {@code null} for a nameless category
     * @param priority   the priority of the category
     */
    public Category(Identifier identifier, @Nullable Component name, CategorizedRegistry<T> registry, int priority) {
        this.identifier = identifier;
        this.name = name;
        this.registry = registry;
        this.priority = priority;
    }

    /**
     * Adds an entry to this category.
     *
     * @param identifier the unique identifier of the entry to add
     */
    public void add(Identifier identifier) {
        entries.add(identifier);
    }

    /**
     * Gets the unique identifier of this category.
     *
     * @return the unique identifier of this category
     */
    public Identifier identifier() {
        return identifier;
    }

    /**
     * Gets the name of this category, or {@code null} if this category is nameless.
     *
     * @return the name of this category, or {@code null}
     */
    public @Nullable Component displayName() {
        return name;
    }

    /**
     * Checks whether this category has no display name.
     *
     * @return true if this category is nameless, false otherwise
     */
    public boolean isNameless() {
        return name == null || name.getString().isEmpty();
    }

    /**
     * Gets the priority of this category.
     *
     * @return the priority of this category
     */
    public int priority() {
        return priority;
    }

    /**
     * Resolves the nearest registered ancestor category by walking up directory segments
     * of this category's identifier path within the same namespace.
     *
     * @return the parent category, or null if this is a top-level category
     */
    public @Nullable Category<T> parent() {
        var path = identifier.getPath();
        var lastSlash = path.lastIndexOf('/');
        while (lastSlash != -1) {
            path = path.substring(0, lastSlash);
            var parentId = Identifier.tryBuild(identifier.getNamespace(), path);
            if (parentId != null) {
                var parent = registry.getCategoryOrNull(parentId);
                if (parent != null) {
                    return parent;
                }
            }
            lastSlash = path.lastIndexOf('/');
        }
        return null;
    }

    /**
     * Gets the set of entry identifiers in this category.
     *
     * @return the set of entry identifiers in this category
     */
    public Set<Identifier> entries() {
        return Collections.unmodifiableSet(entries);
    }

    /**
     * Resolves all entries for this category, including those from included categories.
     *
     * @return a list of all resolved entries, without duplicates
     */
    public List<T> resolveEntries() {
        return entries.stream()
            .map(registry::get)
            .toList();
    }

    private static String sortKey(Category<?> category) {
        return category.name != null ? category.name.getString() : category.identifier.getPath();
    }

    @Override
    public int hashCode() {
        return identifier.hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Category<?> other = (Category<?>) obj;
        return identifier.equals(other.identifier);
    }
}
