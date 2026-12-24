package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.ClickSignsUiConfig;
import de.clickism.clicksigns.sign.texture.Texture;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clicksigns.ui.components.CollapseState;
import de.clickism.clicksigns.ui.components.CollapsibleSection;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clicksigns.util.Scale;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.elements.Box;
import de.clickism.clickui.layout.Align;
import de.clickism.clickui.style.Border;
import de.clickism.clickui.style.Style;
import de.clickism.clickui.util.versioning.KeyUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * Scrollable, searchable tree list of selectable textures organized into collapsible {@link Section}s.
 * Used for both sign pack textures and in-game textures.
 */
public class TextureList extends UiComponent<TextureList> implements CommonComponents {
    private static final int AUTO_EXPAND_LIMIT = 200;

    private static final UiColor TOP_BORDER = UiColor.LIGHT_GRAY.alpha(0.6f);
    private static final UiColor NESTED_BORDER = UiColor.GRAY.alpha(0.5f);

    private static final Style TOP_HEADER_STYLE = headerStyle(TOP_BORDER, UiColor.WHITE);
    private static final Style NESTED_HEADER_STYLE = headerStyle(NESTED_BORDER, UiColor.LIGHT_GRAY);

    private final List<Section> sections;
    private String searchQuery = "";
    private Consumer<TextureSource> onTextureSelected = source -> {};
    private CollapseState collapseState = CollapseState.ofConfig(
        ClickSignsUiConfig.CONFIG,
        ClickSignsUiConfig.COLLAPSED_TEXTURE_GROUPS
    );

    public TextureList(List<Section> sections) {
        this.sections = sections;
    }

    public TextureList filter(@Nullable String searchQuery) {
        this.searchQuery = searchQuery == null
            ? ""
            : searchQuery.trim().toLowerCase(Locale.ROOT);
        return this;
    }

    public TextureList onTextureSelected(Consumer<TextureSource> onTextureSelected) {
        this.onTextureSelected = onTextureSelected;
        return this;
    }

    public TextureList collapseState(CollapseState collapseState) {
        this.collapseState = collapseState;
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
        var visibleSections = filtering ? filterSections(sections, searchQuery) : sections;
        if (visibleSections.isEmpty()) {
            scrollBox.add(emptyState());
            return;
        }

        int totalMatches = visibleSections.stream().mapToInt(Section::totalCount).sum();
        boolean autoExpand = filtering && totalMatches <= AUTO_EXPAND_LIMIT;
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
                text(t("clicksigns.ui.textures.noResults"))
                    .style(style().alpha(0.6f))
            );
    }

    private static List<Section> filterSections(List<Section> sections, String lowerQuery) {
        return sections.stream()
            .map(section -> section.filter(lowerQuery))
            .filter(Objects::nonNull)
            .toList();
    }

    private UiElement<?> sectionElement(
        Section section,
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
                body.add(textureRow(section.items()));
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
        var label = buildHeaderLabel(Objects.requireNonNull(section.title()), visibleSubtitle, section.totalCount(), showCount);
        var collapsible = new CollapsibleSection(
            header -> buildSectionHeader(header, section, label, depth == 0),
            bodyBuilder
        );
        return autoExpand
            ? collapsible.collapsed(false)
            : collapsible.bind(collapseState, section.key());
    }

    private void buildSectionHeader(Box header, Section section, Component label, boolean topLevel) {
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

    private UiElement<?> textureRow(List<Item> items) {
        var row = box()
            .horizontal()
            .growWidth()
            .wrapChildren(true)
            .childGap(2)
            .crossAlign(Align.START);
        for (var item : items) {
            row.add(textureItem(item));
        }
        return row;
    }

    private UiElement<?> textureItem(Item item) {
        var texture = item.previewTexture().get();
        var displayScale = item.displayScale().apply(texture);
        var baseTooltip = buildItemTooltip(item, false);
        var shiftTooltip = buildItemTooltip(item, true);

        return new Box() {
            @Override
            public UiElement<?> tooltip() {
                return KeyUtil.hasShiftDown() ? shiftTooltip : baseTooltip;
            }
        }
            .children(UiUtil.imageOf(texture, displayScale))
            .style(style()
                .whenHovered(style()
                    .borderColor(UiColor.RED)
                    .backgroundColor(UiColor.RED.alpha(0.1f))))
            .onClick(event -> onTextureSelected.accept(item.textureSource().get()));
    }

    private UiElement<?> buildItemTooltip(Item item, boolean showIdentifier) {
        var lines = new ArrayList<UiElement<?>>();
        if (item.displayName() != null) {
            lines.add(
                smallHeader(item.displayName())
                    .padding(0, 0, 1, 0)
            );
        }
        lines.add(describeLeftClick(t("clicksigns.ui.textureList.tooltip.leftClick")));
        if (showIdentifier) {
            lines.add(
                text(l("📥 " + item.identifier().toString()))
                    .padding(2, 4)
                    .style(style()
                        .backgroundColor(UiColor.AQUA.alpha(0.2f))
                        .fontScale(0.75f))
            );
        }
        return descriptions(lines.toArray(UiElement[]::new));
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

    private static boolean containsLower(@Nullable Component component, String lowerQuery) {
        return component != null && containsLower(component.getString(), lowerQuery);
    }

    private static boolean containsLower(String text, String lowerQuery) {
        return text.toLowerCase(Locale.ROOT).contains(lowerQuery);
    }

    /**
     * A single selectable texture item inside a {@link TextureList}.
     *
     * @param identifier     resource location displayed in Shift-tooltip and matched by search
     * @param displayName    optional human-readable name displayed in the tooltip and matched by search
     * @param previewTexture lazy supplier for the preview {@link Texture}
     * @param displayScale   computes the UI preview {@link Scale} for the resolved preview texture
     * @param textureSource  supplies the {@link TextureSource} emitted when this item is selected
     */
    public record Item(
        Identifier identifier,
        @Nullable Component displayName,
        Supplier<Texture> previewTexture,
        Function<Texture, Scale> displayScale,
        Supplier<TextureSource> textureSource
    ) {
        public boolean matches(String lowerQuery) {
            return containsLower(displayName, lowerQuery)
                || containsLower(identifier.toString(), lowerQuery);
        }
    }

    /**
     * A collapsible (or nameless passthrough) group of {@link Item}s and nested child {@link Section}s.
     *
     * @param key      unique key used to persist/track collapsed state
     * @param title    section header title, or {@code null} for a nameless passthrough section
     * @param subtitle optional muted suffix appended to the title (e.g. {@code (Tileset)})
     * @param icon     optional lazy supplier for a 14×14 header icon (used for top-level sections)
     * @param items    direct texture items in this section
     * @param children nested subsections
     */
    public record Section(
        String key,
        @Nullable Component title,
        @Nullable Component subtitle,
        @Nullable Supplier<Identifier> icon,
        List<Item> items,
        List<Section> children
    ) {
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

        private @Nullable Section filter(String lowerQuery) {
            if (containsLower(title, lowerQuery)) {
                return this;
            }
            var matchedItems = items.stream()
                .filter(item -> item.matches(lowerQuery))
                .toList();
            var matchedChildren = filterSections(children, lowerQuery);
            if (matchedItems.isEmpty() && matchedChildren.isEmpty()) {
                return null;
            }
            return new Section(key, title, subtitle, icon, matchedItems, matchedChildren);
        }
    }
}
