package de.clickism.clicksigns.render.element;

import de.clickism.clicksigns.render.RenderContext;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.element.PlateElement;

import static de.clickism.clicksigns.util.Constants.BLOCK_PIXELS;

/**
 * Renders a {@link PlateElement} on a {@link RoadSign}.
 */
public class PlateRenderer implements ElementRenderer<PlateElement> {
    @Override
    public void render(PlateElement element, RenderContext context, RoadSign roadSign, int order) {
        // Front
        var frontTexture = element.frontSource().resolve(roadSign.colorResolver());
        context.textureRenderer().renderBaseTexture(order, frontTexture, 1f);

        // Back
        var masked = RoadSign.maskedBackOf(element.frontSource(), element.backSource());
        var backTexture = masked.resolve(roadSign.colorResolver());
        context.withFlip(element.width() / BLOCK_PIXELS, () -> {
            context.textureRenderer().renderBaseTexture(order, backTexture, 1f);
        });
    }
}
