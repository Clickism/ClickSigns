package de.clickism.clicksigns.ui.components.sign;

import de.clickism.clicksigns.sign.color.ColorResolver;
import de.clickism.clicksigns.sign.element.PlateElement;
import de.clickism.clicksigns.sign.element.SignElement;
import de.clickism.clickui.UiComponent;

import java.util.Objects;

import static de.clickism.clicksigns.ui.UiConstants.UI_SCALE;

public class PlateView extends UiComponent<PlateView>
    implements ElementProvider {

    private PlateElement element;
    private ColorResolver colorResolver;

    public PlateView(PlateElement element, ColorResolver colorResolver) {
        this.element = element;
        this.colorResolver = colorResolver;
        this.renderChildrenFirst(true);
    }

    public PlateView plateElement(PlateElement element) {
        if (!Objects.equals(this.element, element)) {
            boolean textureChanged = !Objects.equals(this.element.frontSource(), element.frontSource());
            this.element = element;
            if (textureChanged) {
                this.invalidateTree();
            }
        }
        return this;
    }

    public PlateView colorResolver(ColorResolver colorResolver) {
        if (!Objects.equals(this.colorResolver, colorResolver)) {
            this.colorResolver = colorResolver;
            this.invalidateTree();
        }
        return this;
    }

    @Override
    protected void build() {
        var texture = element.frontSource().resolve(colorResolver);
        add(image(
            texture.location(),
            texture.width() * UI_SCALE,
            texture.height() * UI_SCALE
        ));
    }

    @Override
    public SignElement element() {
        return element;
    }
}
