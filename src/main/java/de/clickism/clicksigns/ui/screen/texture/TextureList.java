package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.ClickSignsUiConfig;
import de.clickism.clicksigns.sign.texture.Texture;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clicksigns.ui.components.CollapseState;
import de.clickism.clicksigns.ui.components.CollapsibleList;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clicksigns.util.Scale;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.elements.Box;
import de.clickism.clickui.layout.Align;
import de.clickism.clickui.util.versioning.KeyUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * Scrollable, searchable tree list of selectable textures backed by {@link CollapsibleList}.
 * Used for both sign pack textures and in-game textures.
 */
public class TextureList extends UiComponent<TextureList> implements CommonComponents {
    private final List<CollapsibleList.Section<Item>> sections;
    private String searchQuery = "";
    private Consumer<TextureSource> onTextureSelected = source -> {};
    private CollapseState collapseState = CollapseState.ofConfig(
        ClickSignsUiConfig.CONFIG,
        ClickSignsUiConfig.COLLAPSED_TEXTURE_GROUPS
    );

    public TextureList(List<CollapsibleList.Section<Item>> sections) {
        this.sections = sections;
    }

    public TextureList filter(@Nullable String searchQuery) {
        this.searchQuery = searchQuery == null
            ? ""
            : searchQuery;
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
        add(new CollapsibleList<>(sections)
            .filter(searchQuery)
            .collapseState(collapseState)
            .itemMatcher(Item::matches)
            .itemsRenderer(this::textureRow)
            .grow());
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
                return KeyUtil.hasShiftDown()
                    ? shiftTooltip
                    : baseTooltip;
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
            return CollapsibleList.containsLower(displayName, lowerQuery)
                   || CollapsibleList.containsLower(identifier.toString(), lowerQuery);
        }
    }
}
