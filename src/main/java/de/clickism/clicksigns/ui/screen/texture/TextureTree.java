package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.Category;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.DefinedTexture;
import de.clickism.clicksigns.sign.Symbol;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.template.Pack;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.util.Scale;
import de.clickism.clicksigns.util.Util;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static de.clickism.clicksigns.ui.components.TextureButton.TEXTURE_SIZE;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * Builds {@link TextureList.Section} trees for registered sign pack textures,
 * grouped by sign pack, main category, and subcategories.
 */
final class TextureTree {
    private static final Comparator<PackGroup> PACK_ORDER =
        Comparator.comparing((PackGroup g) -> !g.namespace().equals(ClickSigns.MOD_ID))
            .thenComparing(g -> g.pack().name().getString(), String.CASE_INSENSITIVE_ORDER);

    private TextureTree() {}

    static List<TextureList.Section> build(
        Collection<TextureType> types,
        ColorResolver colorResolver,
        float textureScale
    ) {
        var categorySubtitles = new HashMap<Category<?>, Component>();
        var entries = new ArrayList<CategorizedItem>();

        for (var type : types) {
            var subtitle = subtitleFor(type);
            for (var texture : SignRegistries.TEXTURES.all()) {
                if (texture.type() != type) continue;
                var category = texture.resolveCategory();
                if (subtitle != null) {
                    for (var c = category; c != null; c = c.parent()) {
                        categorySubtitles.putIfAbsent(c, subtitle);
                    }
                }
                entries.add(new CategorizedItem(toItem(texture, colorResolver, textureScale), category));
            }
        }

        Map<String, List<CategorizedItem>> byPack = new LinkedHashMap<>();
        for (var entry : entries) {
            byPack.computeIfAbsent(entry.item().identifier().getNamespace(), ignored -> new ArrayList<>()).add(entry);
        }

        return byPack.entrySet().stream()
            .map(e -> new PackGroup(e.getKey(), resolvePack(e.getKey()), e.getValue()))
            .sorted(PACK_ORDER)
            .map(group -> toPackSection(group, categorySubtitles))
            .toList();
    }

    private static TextureList.Item toItem(
        DefinedTexture texture,
        ColorResolver colorResolver,
        float textureScale
    ) {
        var displayScale = (texture instanceof Symbol symbol ? symbol.defaultScale() : Scale.ONE)
            .multiplied(textureScale);
        return new TextureList.Item(
            texture.identifier(),
            null,
            () -> texture.textureSource()
                .resizeAtLeast(TEXTURE_SIZE, TEXTURE_SIZE)
                .resolve(colorResolver),
            ignored -> displayScale,
            () -> texture.textureSource().resize(TEXTURE_SIZE, TEXTURE_SIZE)
        );
    }

    private static TextureList.Section toPackSection(
        PackGroup group,
        Map<Category<?>, Component> categorySubtitles
    ) {
        var pack = group.pack();
        return new TextureList.Section(
            packKey(group.namespace()),
            pack.name(),
            null,
            pack.icon() != null ? pack::icon : null,
            List.of(),
            buildCategories(group.namespace(), group.entries(), categorySubtitles)
        );
    }

    private static List<TextureList.Section> buildCategories(
        String packNamespace,
        List<CategorizedItem> entries,
        Map<Category<?>, Component> categorySubtitles
    ) {
        Map<Category<?>, MutableNode> nodes = new LinkedHashMap<>();
        Set<Category<?>> roots = new LinkedHashSet<>();

        for (var entry : entries) {
            var leaf = entry.category();
            nodes.computeIfAbsent(leaf, MutableNode::new).items.add(entry.item());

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
            .sorted(Category.ORDER)
            .map(c -> freeze(packNamespace, nodes.get(c), categorySubtitles))
            .toList();
    }

    private static TextureList.Section freeze(
        String packNamespace,
        MutableNode node,
        Map<Category<?>, Component> categorySubtitles
    ) {
        var children = node.children.values().stream()
            .sorted(Comparator.comparing(n -> n.category, Category.ORDER))
            .map(child -> freeze(packNamespace, child, categorySubtitles))
            .toList();
        var category = node.category;
        return new TextureList.Section(
            categoryKey(packNamespace, category),
            category.displayName(),
            categorySubtitles.get(category),
            null,
            List.copyOf(node.items),
            children
        );
    }

    private static String packKey(String namespace) {
        return "pack:" + namespace;
    }

    private static String categoryKey(String packNamespace, Category<?> category) {
        var id = category.identifier();
        return id.getNamespace().equals(packNamespace)
            ? "category:" + id
            : "category:" + packNamespace + "/" + id;
    }

    private static Pack resolvePack(String namespace) {
        var pack = SignRegistries.PACKS.get(namespace);
        return pack != null ? pack : new Pack(namespace, Component.literal(Util.capitalize(namespace)));
    }

    private static @Nullable Component subtitleFor(TextureType type) {
        return switch (type) {
            case TILESET -> t("clicksigns.ui.textures.tileset").copy()
                .withStyle(ChatFormatting.DARK_GRAY);
            case STATIC -> t("clicksigns.ui.textures.static").copy()
                .withStyle(ChatFormatting.DARK_GRAY);
            default -> null;
        };
    }

    private record CategorizedItem(TextureList.Item item, Category<?> category) {}

    private record PackGroup(String namespace, Pack pack, List<CategorizedItem> entries) {}

    private static final class MutableNode {
        final Category<?> category;
        final List<TextureList.Item> items = new ArrayList<>();
        final Map<Category<?>, MutableNode> children = new LinkedHashMap<>();

        MutableNode(Category<?> category) {
            this.category = category;
        }
    }
}
