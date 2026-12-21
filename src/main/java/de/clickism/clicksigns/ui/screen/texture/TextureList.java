package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.registry.Category;
import de.clickism.clicksigns.sign.texture.Texture;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.elements.Box;
import de.clickism.clickui.layout.Align;
import de.clickism.clickui.util.versioning.KeyUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static de.clickism.clicksigns.util.ComponentUtil.l;
import static de.clickism.clicksigns.util.ComponentUtil.t;

public class TextureList extends UiComponent<TextureList> implements CommonComponents {

    private final Map<Category<?>, List<Entry>> categoryToEntries;
    private final Map<Category<?>, Component> categoryDescriptions = new HashMap<>();
    private final float textureScale;
    private Consumer<Entry> onTextureSelected = texture -> {};

    /**
     * Creates a new TextureList with the given entries.
     *
     * @param entries the collection of entries to display in the list
     */
    public TextureList(Collection<Entry> entries, float textureScale) {
        this.categoryToEntries = entries.stream()
            .collect(Collectors.groupingBy(Entry::category));
        this.textureScale = textureScale;
    }

    /**
     * Sets the callback to be invoked when a texture is selected.
     *
     * @param onTextureSelected the callback to be invoked when a texture is selected
     * @return this TextureList instance for method chaining
     */
    public TextureList onTextureSelected(Consumer<Entry> onTextureSelected) {
        this.onTextureSelected = onTextureSelected;
        return this;
    }

    /**
     * Sets the category descriptions for the texture list.
     *
     * @param categoryDescriptions a map of categories to their corresponding descriptions
     * @return this TextureList instance for method chaining
     */
    public TextureList categoryDescriptions(Map<Category<?>, Component> categoryDescriptions) {
        this.categoryDescriptions.clear();
        this.categoryDescriptions.putAll(categoryDescriptions);
        return this;
    }

    @Override
    protected void build() {
        // Scrollable box
        var box = box()
            .grow()
            .scrollable(true)
            .padding(8)
            .childGap(8)
            .crossAlign(Align.CENTER);
        add(box);

        categoryToEntries.entrySet().stream()
            // Sort via last path segment of the category, so that we can "hack" the order by using a prefix in the category path
            .sorted(Map.Entry.comparingByKey(
                Comparator.comparingInt((Category<?> c) -> -c.priority())
                    .thenComparing(c -> c.displayName().getString()))
            )
            .forEach(mapEntry -> {
                var category = mapEntry.getKey();
                var entries = mapEntry.getValue();
                var label = category.displayName();
                var description = categoryDescriptions.get(category);
                if (description != null) {
                    label = label.copy().append(" ").append(description);
                }
                box.add(box()
                    .padding(4)
                    .growWidth()
                    .alignCenter()
                    .style(style()
                        .borderColor(UiColor.LIGHT_GRAY)
                        .backgroundColor(UiColor.BLACK_A80))
                    .children(
                        text(label)
                    ));
                // Add symbols
                var row = box()
                    .horizontal()
                    .wrapChildren(true)
                    .childGap(2)
                    .crossAlign(Align.START);

                box.add(row);
                entries.forEach(entry -> {
                    var texture = entry.texture();
                    var baseTooltip = describeLeftClick(
                        t("clicksigns.ui.textureList.tooltip.leftClick")
                    );
                    var shiftTooltip = descriptions(
                        describeLeftClick(
                            t("clicksigns.ui.textureList.tooltip.leftClick")
                        ),
                        text(l("📥 " + entry.identifier().toString()))
                            .padding(2, 4)
                            .style(style()
                                .backgroundColor(UiColor.AQUA.alpha(0.2f))
                                .fontScale(0.75f)
                            )
                    );
                    row.add(
                        new Box() {
                            @Override
                            public UiElement<?> tooltip() {
                                return KeyUtil.hasShiftDown()
                                    ? shiftTooltip
                                    : super.tooltip();
                            }
                        }
                            .children(UiUtil.imageOf(texture, textureScale * entry.displayScale()))
                            .tooltip(baseTooltip)
                            .style(style()
                                .whenHovered(style()
                                    .borderColor(UiColor.RED)
                                    .backgroundColor(UiColor.RED.alpha(0.1f))))
                            .onClick(event -> {
                                onTextureSelected.accept(entry);
                            })
                    );
                });
            });
    }

    /**
     * Record representing an entry in the texture list, containing a texture, its identifier, and its category.
     *
     * @param texture    the texture to render
     * @param identifier the identifier of the texture, i.E. tile set name
     * @param category   the category of the texture
     */
    public record Entry(
        Texture texture,
        Identifier identifier,
        @NotNull Category<?> category,
        float displayScale
    ) {

    }

    /**
     * Creates a new Entry with the given texture, identifier, and category.
     *
     * @param texture    the texture to render
     * @param identifier the identifier of the texture, i.E. tile set name
     * @param category   the category of the texture
     * @return a new Entry instance
     */
    public static Entry entry(Texture texture, Identifier identifier, @NotNull Category<?> category) {
        return new Entry(texture, identifier, category, 1.0f);
    }

    /**
     * Creates a new Entry with the given texture, identifier, category, and display scale.
     *
     * @param texture      the texture to render
     * @param identifier   the identifier of the texture, i.E. tile set name
     * @param category     the category of the texture
     * @param displayScale the scale at which to display the texture in the list
     * @return a new Entry instance
     */
    public static Entry entry(Texture texture, Identifier identifier, @NotNull Category<?> category, float displayScale) {
        return new Entry(texture, identifier, category, displayScale);
    }
}
