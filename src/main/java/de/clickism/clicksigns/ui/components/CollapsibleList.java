package de.clickism.clicksigns.ui.components;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.registry.Category;
import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.template.Pack;
import de.clickism.clicksigns.util.Util;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.elements.Box;
import de.clickism.clickui.style.Border;
import de.clickism.clickui.style.Style;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * A reusable scrollable, searchable tree list organized into collapsible {@link Section}s.
 *
 * @param <T> the item type displayed inside sections
 */
public class CollapsibleList<T> extends UiComponent<CollapsibleList<T>> implements CommonComponents {
    private static final int DEFAULT_AUTO_EXPAND_LIMIT = 200;

    private static final UiColor TOP_BORDER = UiColor.LIGHT_GRAY.alpha(0.6f);
    private static final UiColor NESTED_BORDER = UiColor.GRAY.alpha(0.5f);

    private static final Style TOP_HEADER_STYLE = headerStyle(TOP_BORDER, UiColor.WHITE);
    private static final Style NESTED_HEADER_STYLE = headerStyle(NESTED_BORDER, UiColor.LIGHT_GRAY);

    private static final Comparator<PackGroup<?>> PACK_ORDER =
        Comparator.comparing((PackGroup<?> g) -> !g.namespace().equals(ClickSigns.MOD_ID))
            .thenComparing(g -> g.pack().name().getString(), String.CASE_INSENSITIVE_ORDER);

    private final List<Section<T>> sections;
    private String searchQuery = "";
    private int autoExpandLimit = DEFAULT_AUTO_EXPAND_LIMIT;
    private Component emptyMessage = t("clicksigns.ui.noResults");
    private CollapseState collapseState = CollapseState.inMemory(false);
    private BiPredicate<T, String> itemMatcher = (item, query) -> false;
    private Function<List<T>, UiElement<?>> itemsRenderer = items -> box().growWidth();

    public CollapsibleList(List<Section<T>> sections) {
        this.sections = sections;
    }

    public CollapsibleList<T> filter(@Nullable String searchQuery) {
        this.searchQuery = normalizeQuery(searchQuery);
        return this;
    }

    public CollapsibleList<T> collapseState(CollapseState collapseState) {
        this.collapseState = collapseState;
        return this;
    }

    public CollapsibleList<T> autoExpandLimit(int autoExpandLimit) {
        this.autoExpandLimit = autoExpandLimit;
        return this;
    }

    public CollapsibleList<T> emptyMessage(Component emptyMessage) {
        this.emptyMessage = emptyMessage;
        return this;
    }

    public CollapsibleList<T> itemMatcher(BiPredicate<T, String> itemMatcher) {
        this.itemMatcher = itemMatcher;
        return this;
    }

    public CollapsibleList<T> itemsRenderer(Function<List<T>, UiElement<?>> itemsRenderer) {
        this.itemsRenderer = itemsRenderer;
        return this;
    }

    @Override
    protected void build() {
        var scrollBox = memo("scroll-box", () -> box()
            .grow()
            .scrollable(true)
            .padding(6)
            .childGap(6));
        scrollBox.clear();
        add(scrollBox);

        boolean filtering = !searchQuery.isEmpty();
        var visibleSections = filtering ? filterSections(sections, searchQuery, itemMatcher) : sections;
        if (visibleSections.isEmpty()) {
            scrollBox.add(emptyState());
            return;
        }

        int totalMatches = visibleSections.stream().mapToInt(Section::totalCount).sum();
        boolean autoExpand = filtering && totalMatches <= autoExpandLimit;
        for (var section : visibleSections) {
            scrollBox.add(sectionElement(section, 0, null, filtering, autoExpand));
        }
    }

    private UiElement<?> emptyState() {
        return box()
            .growWidth()
            .padding(16)
            .alignCenter()
            .children(
                text(emptyMessage)
                    .style(style().alpha(0.6f))
            );
    }

    private UiElement<?> sectionElement(
        Section<T> section,
        int depth,
        @Nullable Component parentSubtitle,
        boolean showCount,
        boolean autoExpand
    ) {
        var subtitle = section.subtitle();
        var effectiveSubtitle = subtitle != null && !section.isNameless() ? subtitle : parentSubtitle;

        Consumer<Box> bodyBuilder = body -> {
            styleTreeBody(body);
            if (!section.items().isEmpty()) {
                body.add(itemsRenderer.apply(section.items()));
            }
            for (var child : section.children()) {
                body.add(sectionElement(child, depth + 1, effectiveSubtitle, showCount, autoExpand));
            }
        };

        if (section.isNameless()) {
            var body = box().growWidth();
            bodyBuilder.accept(body);
            return body;
        }

        var visibleSubtitle = subtitle != null && !Objects.equals(subtitle, parentSubtitle) ? subtitle : null;
        var label = buildHeaderLabel(
            Objects.requireNonNull(section.title()),
            visibleSubtitle,
            section.totalCount(),
            showCount
        );
        var collapsible = new CollapsibleSection(
            header -> buildSectionHeader(header, section, label, depth == 0),
            bodyBuilder
        );
        return autoExpand
            ? collapsible.collapsed(false)
            : collapsible.bind(collapseState, section.key());
    }

    private void buildSectionHeader(Box header, Section<T> section, Component label, boolean topLevel) {
        if (topLevel) {
            header.padding(5, 6)
                .childGap(5)
                .style(TOP_HEADER_STYLE);
            var iconId = section.icon() != null ? section.icon().get() : null;
            if (iconId != null) {
                header.add(image(iconId, 14, 14));
            }
            header.add(headerText(label, 1.0f));
        } else {
            header.style(NESTED_HEADER_STYLE)
                .add(headerText(label, 0.75f));
        }
        if (section.headerExtras() != null) {
            section.headerExtras().accept(header);
        }
    }

    private static Component buildHeaderLabel(
        Component title,
        @Nullable Component subtitle,
        int count,
        boolean showCount
    ) {
        if (subtitle == null && !showCount) {
            return title;
        }
        var label = title.copy();
        if (subtitle != null) {
            label.append(" ").append(subtitle);
        }
        if (showCount) {
            label.append(l(" (" + count + ")").copy().withStyle(ChatFormatting.DARK_GRAY));
        }
        return label;
    }

    private UiElement<?> headerText(Component label, float scale) {
        return text(label)
            .padding(1, 0, 0, 0)
            .style(style()
                .fontScale(scale)
                .textColor(UiColor.WHITE));
    }

    private void styleTreeBody(Box body) {
        body.padding(2, 0, 2, 6)
            .childGap(4)
            .style(style()
                .borderColorLeft(NESTED_BORDER)
                .borderPositionLeft(Border.Position.INSIDE));
    }

    private static Style headerStyle(UiColor border, UiColor hoverBorder) {
        return Style.empty()
            .borderColor(border)
            .borderPosition(Border.Position.INSIDE)
            .backgroundColor(UiColor.BLACK_A80)
            .whenHovered(Style.empty()
                .borderColor(hoverBorder)
                .backgroundColor(UiColor.BLACK_A90));
    }

    public static String normalizeQuery(@Nullable String query) {
        return query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean containsLower(@Nullable Component component, String lowerQuery) {
        return component != null && containsLower(component.getString(), lowerQuery);
    }

    public static boolean containsLower(@Nullable String text, String lowerQuery) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    private static <T> List<Section<T>> filterSections(
        List<Section<T>> sections,
        String lowerQuery,
        BiPredicate<T, String> itemMatcher
    ) {
        return sections.stream()
            .map(section -> section.filter(lowerQuery, itemMatcher))
            .filter(Objects::nonNull)
            .toList();
    }

    /**
     * Groups categorized items into a tree of sign pack sections, main categories, and subcategories.
     *
     * @param items             items to organize
     * @param namespaceOf       extracts the pack namespace of an item
     * @param categoryOf        extracts the leaf category of an item
     * @param categorySubtitles optional map of category subtitles (e.g. {@code (Tileset)})
     * @param <T>               item type
     * @return sorted list of top-level pack sections
     */
    public static <T> List<Section<T>> groupByPackAndCategory(
        Collection<T> items,
        Function<T, String> namespaceOf,
        Function<T, Category<?>> categoryOf,
        Map<Category<?>, Component> categorySubtitles
    ) {
        Map<String, List<T>> byPack = new LinkedHashMap<>();
        for (var item : items) {
            byPack.computeIfAbsent(namespaceOf.apply(item), ignored -> new ArrayList<>()).add(item);
        }
        return byPack.entrySet().stream()
            .map(e -> new PackGroup<>(e.getKey(), resolvePack(e.getKey()), e.getValue()))
            .sorted(PACK_ORDER)
            .map(group -> toPackSection(group, categoryOf, categorySubtitles))
            .toList();
    }

    private static <T> Section<T> toPackSection(
        PackGroup<T> group,
        Function<T, Category<?>> categoryOf,
        Map<Category<?>, Component> categorySubtitles
    ) {
        var pack = group.pack();
        return new Section<>(
            packKey(group.namespace()),
            pack.name(),
            null,
            pack.icon() != null ? pack::icon : null,
            null,
            List.of(),
            buildCategories(group.namespace(), group.items(), categoryOf, categorySubtitles)
        );
    }

    private static <T> List<Section<T>> buildCategories(
        String packNamespace,
        List<T> items,
        Function<T, Category<?>> categoryOf,
        Map<Category<?>, Component> categorySubtitles
    ) {
        Map<Category<?>, MutableNode<T>> nodes = new LinkedHashMap<>();
        Set<Category<?>> roots = new LinkedHashSet<>();

        for (var item : items) {
            var leaf = categoryOf.apply(item);
            nodes.computeIfAbsent(leaf, MutableNode::new).items.add(item);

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

    private static <T> Section<T> freeze(
        String packNamespace,
        MutableNode<T> node,
        Map<Category<?>, Component> categorySubtitles
    ) {
        var children = node.children.values().stream()
            .sorted(Comparator.comparing(n -> n.category, Category.ORDER))
            .map(child -> freeze(packNamespace, child, categorySubtitles))
            .toList();
        var category = node.category;
        return new Section<>(
            categoryKey(packNamespace, category),
            category.displayName(),
            categorySubtitles.get(category),
            null,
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

    private record PackGroup<T>(String namespace, Pack pack, List<T> items) {}

    private static final class MutableNode<T> {
        final Category<?> category;
        final List<T> items = new ArrayList<>();
        final Map<Category<?>, MutableNode<T>> children = new LinkedHashMap<>();

        MutableNode(Category<?> category) {
            this.category = category;
        }
    }

    /**
     * A collapsible (or nameless passthrough) group of items and nested child {@link Section}s.
     *
     * @param key          unique key used to persist/track collapsed state
     * @param title        section header title, or {@code null} for a nameless passthrough section
     * @param subtitle     optional muted suffix appended to the title (e.g. {@code (Tileset)})
     * @param icon         optional lazy supplier for a 14×14 header icon (used for top-level sections)
     * @param headerExtras optional callback to append extra controls to the section header
     * @param items        direct items in this section
     * @param children     nested subsections
     * @param <T>          item type
     */
    public record Section<T>(
        String key,
        @Nullable Component title,
        @Nullable Component subtitle,
        @Nullable Supplier<Identifier> icon,
        @Nullable Consumer<Box> headerExtras,
        List<T> items,
        List<Section<T>> children
    ) {
        public Section(
            String key,
            @Nullable Component title,
            @Nullable Component subtitle,
            @Nullable Supplier<Identifier> icon,
            List<T> items,
            List<Section<T>> children
        ) {
            this(key, title, subtitle, icon, null, items, children);
        }

        public boolean isNameless() {
            return title == null;
        }

        public int totalCount() {
            int count = items.size();
            for (var child : children) {
                count += child.totalCount();
            }
            return count;
        }

        public void collectItems(List<T> out) {
            out.addAll(items);
            for (var child : children) {
                child.collectItems(out);
            }
        }

        private @Nullable Section<T> filter(String lowerQuery, BiPredicate<T, String> itemMatcher) {
            if (containsLower(title, lowerQuery)) {
                return this;
            }
            var matchedItems = items.stream()
                .filter(item -> itemMatcher.test(item, lowerQuery))
                .toList();
            var matchedChildren = filterSections(children, lowerQuery, itemMatcher);
            if (matchedItems.isEmpty() && matchedChildren.isEmpty()) {
                return null;
            }
            return new Section<>(key, title, subtitle, icon, headerExtras, matchedItems, matchedChildren);
        }
    }
}
