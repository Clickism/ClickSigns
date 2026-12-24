package de.clickism.clicksigns.ui.components.sign;

import de.clickism.clicksigns.registry.SignRegistries;
import de.clickism.clicksigns.sign.Symbol;
import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.element.SignElement;
import de.clickism.clicksigns.sign.element.SymbolElement;
import de.clickism.clicksigns.sign.texture.TextureType;
import de.clickism.clicksigns.ui.UiUtil;
import de.clickism.clicksigns.ui.editable.Editable;
import de.clickism.clicksigns.ui.editable.EditableRoadSign;
import de.clickism.clicksigns.ui.screen.texture.TextureSelectScreen;
import de.clickism.clicksigns.util.Scale;
import de.clickism.clickui.UiComponent;
import de.clickism.clickui.event.events.MouseClickEvent;

import java.util.List;
import java.util.Objects;

import static de.clickism.clicksigns.ui.UiConstants.UI_SCALE;

public class SymbolView extends UiComponent<SymbolView>
    implements ElementProvider {

    private SymbolElement element;
    private ColorResolver colorResolver;

    public SymbolView(SymbolElement element, ColorResolver colorResolver) {
        this.element = element;
        this.colorResolver = colorResolver;
        this.renderChildrenFirst(true);
    }

    public SymbolView symbolElement(SymbolElement element) {
        if (!Objects.equals(this.element, element)) {
            boolean visualChanged = !Objects.equals(this.element.textureSource(), element.textureSource())
                || !Objects.equals(this.element.scale(), element.scale());
            this.element = element;
            if (visualChanged) {
                this.invalidateTree();
            }
        }
        return this;
    }

    public SymbolView colorResolver(ColorResolver colorResolver) {
        if (!Objects.equals(this.colorResolver, colorResolver)) {
            this.colorResolver = colorResolver;
            this.invalidateTree();
        }
        return this;
    }

    /**
     * Handles the symbol change logic for a given sign and symbol element based on mouse click events.
     * <p>
     * If the left mouse button is clicked, it cycles to the next symbol in the same category.
     * <p>
     * If the right mouse button is clicked, it opens a symbol selection menu allowing the
     * user to choose a new symbol from the available options.
     *
     * @param sign          The editable road sign containing the symbol element.
     * @param symbolElement The symbol element to be updated.
     * @param event         The mouse click event that triggered the symbol change.
     */
    public static void handleSymbolChange(
        EditableRoadSign sign,
        Editable<SignElement> symbolElement,
        MouseClickEvent event
    ) {
        var current = symbolElement.current();
        if (!(current instanceof SymbolElement symbol)) return;
        if (event.isLeftClick()) {
            // Cycle to next symbol in the same category (only for registered symbols)
            var currentSymbol = symbol.resolveSymbol();
            if (currentSymbol.isError()) return;
            if (!(currentSymbol.nextInCategory() instanceof Symbol nextSymbol)) return;
            sign.updateSymbolElement(
                symbolElement.id(),
                element -> element.withTextureSource(nextSymbol.textureSource())
                    // Only change scale if scale wasn't changed from default
                    .withScale(element.scale().equals(currentSymbol.defaultScale())
                        ? nextSymbol.defaultScale()
                        : element.scale())
            );
        }
        if (event.isRightClick()) {
            // Open symbol menu
            TextureSelectScreen.forTextureCategories(
                sign.frontSource(),
                sign.colorResolver(),
                List.of(TextureType.SYMBOL),
                textureSource -> {
                    var selectedDefaultScale = SignRegistries.TEXTURES.get(textureSource.effectiveParentId()) instanceof Symbol s
                        ? s.defaultScale()
                        : Scale.ONE;
                    sign.updateSymbolElement(
                        symbolElement.id(),
                        // Only change scale if scale wasn't changed from default
                        element -> element.withTextureSource(textureSource)
                            .withScale(element.scale().equals(element.resolveSymbol().defaultScale())
                                ? selectedDefaultScale
                                : element.scale())
                    );
                }
            ).open();
        }
    }

    @Override
    protected void build() {
        var texture = element.textureSource().resolve(colorResolver);
        add(UiUtil.imageOf(texture, element.scale().multiplied(UI_SCALE)));
    }

    @Override
    public SignElement element() {
        return element;
    }
}
