package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.ClickSignsUiConfig;
import de.clickism.clicksigns.registry.Category;
import de.clickism.clicksigns.sign.texture.Texture;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TextureList extends UiComponent<TextureList> implements CommonComponents {

    private static final UiColor PACK_BORDER = UiColor.LIGHT_GRAY.alpha(0.6f);
    private static final UiColor CATEGORY_BORDER = UiColor.GRAY.alpha(0.5f);

    private static final Style PACK_HEADER_STYLE = headerStyle(PACK_BORDER, UiColor.WHITE);
    private static final Style CATEGORY_HEADER_STYLE = headerStyle(CATEGORY_BORDER, UiColor.LIGHT_GRAY);

    private final List<TextureTree.PackGroup> packGroups;
    private final Map<Category<?>, Component> categoryDescriptions = new HashMap<>();
    private final float textureScale;
    private Consumer<Entry> onTextureSelected = texture -> {};

    private CollapseState collapseState = CollapseState.ofConfig(
        ClickSignsUiConfig.CONFIG,
        ClickSignsUiConfig.COLLAPSED_TEXTURE_GROUPS
    );

    public TextureList(Collection<Entry> entries, float textureScale) {
        this.packGroups = TextureTree.build(entries);
        this.textureScale = textureScale;
    }

    public TextureList onTextureSelected(Consumer<Entry> onTextureSelected) {
        this.onTextureSelected = onTextureSelected;
        return this;
    }

    public TextureList categoryDescriptions(Map<Category<?>, Component> categoryDescriptions) {
        this.categoryDescriptions.clear();
        this.categoryDescriptions.putAll(categoryDescriptions);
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

        for (var group : packGroups) {
            scrollBox.add(packSection(group));
        }
    }

    private CollapsibleSection packSection(TextureTree.PackGroup group) {
        var pack = group.pack();
        return new CollapsibleSection(
            header -> {
                header.padding(5, 6)
                    .childGap(5)
                    .style(PACK_HEADER_STYLE);
                if (pack.icon() != null) {
                    header.add(image(pack.icon(), 14, 14));
                }
                header.add(headerText(pack.name(), 1.0f));
            },
            body -> {
                styleTreeBody(body);
                for (var category : group.categories()) {
                    body.add(categorySection(group.namespace(), category, null));
                }
            }
        ).bind(collapseState, TextureTree.packKey(group.namespace()));
    }

    private UiElement<?> categorySection(
        String packNamespace,
        TextureTree.CategoryNode node,
        @Nullable Component parentDescription
    ) {
        var category = node.category();
        var description = categoryDescriptions.get(category);
        var effectiveDescription = category.isNameless()
            ? parentDescription
            : (description != null ? description : parentDescription);

        Consumer<Box> bodyBuilder = body -> {
            styleTreeBody(body);
            if (!node.entries().isEmpty()) {
                body.add(textureRow(node.entries()));
            }
            for (var child : node.children()) {
                body.add(categorySection(packNamespace, child, effectiveDescription));
            }
        };

        if (category.isNameless()) {
            var body = box().growWidth();
            bodyBuilder.accept(body);
            return body;
        }

        var name = Objects.requireNonNull(category.displayName());
        var label = description != null && !Objects.equals(description, parentDescription)
            ? name.copy().append(" ").append(description)
            : name;

        return new CollapsibleSection(
            header -> header.style(CATEGORY_HEADER_STYLE)
                .add(headerText(label, 0.75f)),
            bodyBuilder
        ).bind(collapseState, TextureTree.categoryKey(packNamespace, category));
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
                .borderColorLeft(CATEGORY_BORDER)
                .borderPositionLeft(Border.Position.INSIDE));
    }

    private UiElement<?> textureRow(List<Entry> entries) {
        var row = box()
            .horizontal()
            .growWidth()
            .wrapChildren(true)
            .childGap(2)
            .crossAlign(Align.START);
        for (var entry : entries) {
            row.add(textureItem(entry));
        }
        return row;
    }

    private UiElement<?> textureItem(Entry entry) {
        var leftClickText = t("clicksigns.ui.textureList.tooltip.leftClick");
        var baseTooltip = describeLeftClick(leftClickText);
        var shiftTooltip = descriptions(
            describeLeftClick(leftClickText),
            text(l("📥 " + entry.identifier().toString()))
                .padding(2, 4)
                .style(style()
                    .backgroundColor(UiColor.AQUA.alpha(0.2f))
                    .fontScale(0.75f))
        );
        return new Box() {
            @Override
            public UiElement<?> tooltip() {
                return KeyUtil.hasShiftDown() ? shiftTooltip : baseTooltip;
            }
        }
            .children(UiUtil.imageOf(entry.texture(), entry.displayScale().multiplied(textureScale)))
            .style(style()
                .whenHovered(style()
                    .borderColor(UiColor.RED)
                    .backgroundColor(UiColor.RED.alpha(0.1f))))
            .onClick(event -> onTextureSelected.accept(entry));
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

    public record Entry(
        Texture texture,
        Identifier identifier,
        @NotNull Category<?> category,
        Scale displayScale
    ) {}

    public static Entry entry(Texture texture, Identifier identifier, @NotNull Category<?> category) {
        return new Entry(texture, identifier, category, Scale.ONE);
    }

    public static Entry entry(Texture texture, Identifier identifier, @NotNull Category<?> category, Scale displayScale) {
        return new Entry(texture, identifier, category, displayScale);
    }
}
