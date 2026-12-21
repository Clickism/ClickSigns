package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.Category;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.template.Pack;
import de.clickism.clicksigns.util.Util;
import net.minecraft.network.chat.Component;

import java.util.*;

/**
 * Groups {@link TextureList.Entry} items into a tree of sign packs, main categories, and subcategories.
 */
final class TextureTree {
    private static final Comparator<Category<?>> CATEGORY_ORDER =
        Comparator.comparingInt((Category<?> c) -> -c.priority())
            .thenComparing(c -> c.displayName().getString(), String.CASE_INSENSITIVE_ORDER);

    private static final Comparator<PackGroup> PACK_ORDER =
        Comparator.comparing((PackGroup g) -> !g.namespace().equals(ClickSigns.MOD_ID))
            .thenComparing(g -> g.pack().name().getString(), String.CASE_INSENSITIVE_ORDER);

    private TextureTree() {}

    static List<PackGroup> build(Collection<TextureList.Entry> entries) {
        Map<String, List<TextureList.Entry>> byPack = new LinkedHashMap<>();
        for (var entry : entries) {
            byPack.computeIfAbsent(entry.identifier().getNamespace(), ignored -> new ArrayList<>()).add(entry);
        }
        return byPack.entrySet().stream()
            .map(e -> new PackGroup(e.getKey(), resolvePack(e.getKey()), buildCategories(e.getValue())))
            .sorted(PACK_ORDER)
            .toList();
    }

    static String packKey(String namespace) {
        return "pack:" + namespace;
    }

    static String categoryKey(String packNamespace, Category<?> category) {
        var id = category.identifier();
        return id.getNamespace().equals(packNamespace)
            ? "category:" + id
            : "category:" + packNamespace + "/" + id;
    }

    private static Pack resolvePack(String namespace) {
        var pack = SignRegistries.PACKS.get(namespace);
        return pack != null ? pack : new Pack(namespace, Component.literal(Util.capitalize(namespace)));
    }

    private static List<CategoryNode> buildCategories(List<TextureList.Entry> entries) {
        Map<Category<?>, MutableNode> nodes = new LinkedHashMap<>();
        Set<Category<?>> roots = new LinkedHashSet<>();

        for (var entry : entries) {
            var leaf = entry.category();
            nodes.computeIfAbsent(leaf, MutableNode::new).entries.add(entry);

            for (Category<?> current = leaf; ; ) {
                var parent = current.parent();
                if (parent == null) {
                    roots.add(current);
                    break;
                }
                nodes.computeIfAbsent(parent, MutableNode::new)
                    .children.putIfAbsent(current, nodes.get(current));
                current = parent;
            }
        }

        return roots.stream()
            .sorted(CATEGORY_ORDER)
            .map(c -> freeze(nodes.get(c)))
            .toList();
    }

    private static CategoryNode freeze(MutableNode node) {
        var children = node.children.values().stream()
            .sorted(Comparator.comparing(n -> n.category, CATEGORY_ORDER))
            .map(TextureTree::freeze)
            .toList();
        return new CategoryNode(node.category, List.copyOf(node.entries), children);
    }

    record PackGroup(String namespace, Pack pack, List<CategoryNode> categories) {}

    record CategoryNode(Category<?> category, List<TextureList.Entry> entries, List<CategoryNode> children) {}

    private static final class MutableNode {
        final Category<?> category;
        final List<TextureList.Entry> entries = new ArrayList<>();
        final Map<Category<?>, MutableNode> children = new LinkedHashMap<>();

        MutableNode(Category<?> category) {
            this.category = category;
        }
    }
}
