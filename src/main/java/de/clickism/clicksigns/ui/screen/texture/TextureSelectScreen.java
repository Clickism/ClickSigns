package de.clickism.clicksigns.ui.screen.texture;

import de.clickism.clicksigns.ClickSignsUiConfig;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.ui.UiConstants;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clicksigns.ui.components.CollapseState;
import de.clickism.clicksigns.ui.components.CollapsibleList;
import de.clickism.clicksigns.ui.components.CommonComponents;
import de.clickism.clicksigns.ui.components.SearchBar;
import de.clickism.clickui.State;
import de.clickism.clickui.UiColor;
import de.clickism.clickui.UiElement;
import de.clickism.clickui.UiScreen;
import de.clickism.clickui.layout.Align;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static de.clickism.clicksigns.util.ComponentUtil.t;

/**
 * A screen that allows the user to select a texture from sign packs or in-game textures.
 * The screen displays a title, top category tabs (Sign Textures / Game Textures), a search bar,
 * and a scrollable categorized {@link TextureList}.
 */
public class TextureSelectScreen extends UiScreen<TextureSelectScreen> implements CommonComponents {
    private static final int PANEL_WIDTH = 300;

    private final Component title;
    private final List<CollapsibleList.Section<TextureList.Item>> signSections;
    private final UiColor backgroundColor;
    private final State<Boolean> showGameTextures = state(false);
    private final State<String> searchQuery = state("");
    private final CollapseState signCollapseState = CollapseState.ofConfig(
        ClickSignsUiConfig.CONFIG,
        ClickSignsUiConfig.COLLAPSED_TEXTURE_GROUPS
    );
    private final CollapseState gameCollapseState = CollapseState.inMemory(true);
    private Consumer<TextureSource> onTextureSelected = source -> {};
    private @Nullable Supplier<List<CollapsibleList.Section<TextureList.Item>>> gameSectionsSupplier;

    public TextureSelectScreen(
        Component title,
        List<CollapsibleList.Section<TextureList.Item>> signSections,
        UiColor backgroundColor
    ) {
        this.title = title;
        this.signSections = signSections;
        this.backgroundColor = backgroundColor;
    }

    /**
     * Creates a TextureSelectScreen that displays textures from the given categories.
     *
     * @param colorResolver     the color resolver to apply to the textures
     * @param categoriesToShow  the collection of texture categories to display in the screen
     * @param onTextureSelected a consumer that will be called when a texture is selected, receiving the selected TextureSource
     * @return a TextureSelectScreen instance configured to display the specified texture categories
     */
    public static TextureSelectScreen forTextureCategories(
        ColorResolver colorResolver,
        Collection<TextureType> categoriesToShow,
        Consumer<TextureSource> onTextureSelected
    ) {
        return forTextureCategories((TextureSource) null, colorResolver, categoriesToShow, onTextureSelected);
    }

    /**
     * Creates a TextureSelectScreen that displays textures from the given categories.
     *
     * @param background        the background texture source to determine the background color
     * @param colorResolver     the color resolver to apply to the textures
     * @param categoriesToShow  the collection of texture categories to display in the screen
     * @param onTextureSelected a consumer that will be called when a texture is selected, receiving the selected TextureSource
     * @return a TextureSelectScreen instance configured to display the specified texture categories
     */
    public static TextureSelectScreen forTextureCategories(
        @Nullable TextureSource background,
        ColorResolver colorResolver,
        Collection<TextureType> categoriesToShow,
        Consumer<TextureSource> onTextureSelected
    ) {
        var backgroundColor = background != null
            ? UiUtil.primaryColorOf(background.resolveImage(colorResolver))
            : UiColor.BLACK.alpha(0.5f);
        return forTextureCategories(backgroundColor, colorResolver, categoriesToShow, onTextureSelected);
    }

    /**
     * Creates a TextureSelectScreen that displays textures from the given categories.
     *
     * @param backgroundColor   the background color of the screen
     * @param colorResolver     the color resolver to apply to the textures
     * @param categoriesToShow  the collection of texture categories to display in the screen
     * @param onTextureSelected a consumer that will be called when a texture is selected, receiving the selected TextureSource
     * @return a TextureSelectScreen instance configured to display the specified texture categories
     */
    public static TextureSelectScreen forTextureCategories(
        UiColor backgroundColor,
        ColorResolver colorResolver,
        Collection<TextureType> categoriesToShow,
        Consumer<TextureSource> onTextureSelected
    ) {
        float textureScale = categoriesToShow.contains(TextureType.SYMBOL)
            ? 3.0f
            : 2.0f;
        var signSections = TextureTree.build(categoriesToShow, colorResolver, textureScale);
        return new TextureSelectScreen(
            t("clicksigns.ui.textureButton.textureMenu.header"),
            signSections,
            backgroundColor
        )
            .withGameTextures(colorResolver)
            .onTextureSelected(onTextureSelected);
    }

    public TextureSelectScreen onTextureSelected(Consumer<TextureSource> onTextureSelected) {
        this.onTextureSelected = onTextureSelected;
        return this;
    }

    public TextureSelectScreen withGameTextures(ColorResolver colorResolver) {
        this.gameSectionsSupplier = () -> GameTextureCatalog.sections(colorResolver);
        return this;
    }

    @Override
    public void build() {
        boolean hasGameTextures = gameSectionsSupplier != null;
        boolean showingGame = hasGameTextures && showGameTextures.get();
        var sections = showingGame
            ? gameSectionsSupplier.get()
            : signSections;
        var collapseState = showingGame
            ? gameCollapseState
            : signCollapseState;

        this.alignCenter()
            .grow()
            .padding(8)
            .childGap(6)
            .children(
                islandHeader(title),
                hasGameTextures
                    ? categoryToggleBar()
                    : null,
                memo("search-bar", () -> new SearchBar()
                    .onQueryChanged(searchQuery::update)
                    .maxWidth(PANEL_WIDTH)),
                darkBoxOutlined()
                    .grow()
                    .scrollable(false)
                    .maxHeight(400)
                    .crossAlign(Align.CENTER)
                    .maxWidth(PANEL_WIDTH)
                    .padding(0)
                    .style(style()
                        .backgroundColor(backgroundColor))
                    .children(
                        new TextureList(sections)
                            .collapseState(collapseState)
                            .filter(searchQuery.get())
                            .onTextureSelected(source -> {
                                onTextureSelected.accept(source);
                                close();
                            })
                            .grow()
                    )
            );
    }

    private UiElement<?> categoryToggleBar() {
        return box()
            .horizontal()
            .growWidth()
            .maxWidth(PANEL_WIDTH)
            .childGap(4)
            .children(
                button(t("clicksigns.ui.textures.signTextures"))
                    .growWidth()
                    .style(style()
                        .when(context -> showGameTextures.get(), style()
                            .alpha(UiConstants.INACTIVE_ALPHA)))
                    .onClick(event -> {
                        if (showGameTextures.get()) {
                            showGameTextures.update(false);
                        }
                    }),
                button(t("clicksigns.ui.textures.gameTextures"))
                    .growWidth()
                    .style(style()
                        .when(context -> !showGameTextures.get(), style()
                            .alpha(UiConstants.INACTIVE_ALPHA)))
                    .onClick(event -> {
                        if (!showGameTextures.get()) {
                            showGameTextures.update(true);
                        }
                    })
            );
    }
}
