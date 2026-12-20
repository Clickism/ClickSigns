package de.clickism.clicksigns.render;

import com.mojang.math.Axis;
import de.clickism.clicksigns.render.element.ElementRenderer;
import de.clickism.clicksigns.render.element.PlateRenderer;
import de.clickism.clicksigns.render.element.SymbolRenderer;
import de.clickism.clicksigns.render.element.TextRenderer;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.element.PlateElement;
import de.clickism.clicksigns.sign.element.SignElement;
import de.clickism.clicksigns.sign.element.SymbolElement;
import de.clickism.clicksigns.sign.element.TextElement;
import org.jetbrains.annotations.NotNull;

import static de.clickism.clicksigns.util.Constants.BLOCK_PIXELS;

/**
 * Road sign renderer
 */
public final class RoadSignRenderer {

    private static final int BASE_LAYER = -1;

    private static final TextRenderer TEXT_RENDERER = new TextRenderer();
    private static final SymbolRenderer SYMBOL_RENDERER = new SymbolRenderer();
    private static final PlateRenderer PLATE_RENDERER = new PlateRenderer();

    private final RoadSign roadSign;

    private final RenderContext context;

    /**
     * Creates a new road sign renderer for the given block entity and rendering context.
     */
    public RoadSignRenderer(
        RenderContext context,
        @NotNull RoadSign roadSign
    ) {
        this.context = context;
        this.roadSign = roadSign;
    }

    private void setupTransform() {
        var stack = context.stack();
        // Face the direction of the road sign
        stack.translate(.5, .5, .5); // Rotate from the center of the block
        // Rotate 180 to base around "north", so that X goes right and Y goes up
        context.rotate(Axis.YP, 180);
        // Rotate to match the direction of the road sign
        context.rotate(Axis.YP, -context.direction().toYRot());
        stack.translate(-.5, -.5, -.5);

        // Here, (0,0) is bottom left, and (width, height) is top right of the block

        // Align road sign based on its alignment

        // Alignment assumes center, so first center on block
        float extraWidth = roadSign.blockWidth() - 1;
        float extraHeight = roadSign.blockHeight() - 1;
        stack.translate(-extraWidth / 2, -extraHeight / 2, 0);

        // Apply alignment offset
        var alignment = roadSign.alignment();
        float offsetX = alignment.offset().x * roadSign.blockWidth() / 2;
        float offsetY = alignment.offset().y * roadSign.blockHeight() / 2;

        // To make sure the sign covers the whole block, move back by half alignment offset
        // When width/height is < 1 block, will align to the opposite side of the block, but it's fine.
        offsetX -= alignment.offset().x / 2;
        offsetY -= alignment.offset().y / 2;

        // Align the sign based on its alignment offset
        stack.translate(offsetX, offsetY, 0);
    }

    /**
     * Renders all elements of the road sign using overlap-graph layering,
     * so elements are only pushed forward in Z when they overlap an earlier element.
     */
    private void renderElements() {
        var elements = roadSign.elements();
        int count = elements.size();
        if (count == 0) return;

        float[] minX = new float[count];
        float[] minY = new float[count];
        float[] maxX = new float[count];
        float[] maxY = new float[count];
        boolean[] visible = new boolean[count];
        int[] layers = new int[count];

        int signWidth = roadSign.width();
        int signHeight = roadSign.height();

        for (int i = 0; i < count; i++) {
            var element = elements.get(i);
            if (element instanceof TextElement text && text.text().isEmpty()) {
                continue;
            }
            visible[i] = true;

            float x = element.alignedX();
            float y = element.alignedY();
            minX[i] = x;
            minY[i] = y;
            maxX[i] = x + element.width();
            maxY[i] = y + element.height();

            boolean intersectsSign = minX[i] < signWidth && maxX[i] > 0
                                     && minY[i] < signHeight && maxY[i] > 0;
            // Plates hanging off the sign sit on the base plane unless they overlap an earlier element
            int layer = (element instanceof PlateElement && !intersectsSign)
                ? BASE_LAYER
                : 0;

            for (int j = 0; j < i; j++) {
                if (!visible[j]) continue;
                if (minX[i] < maxX[j] && maxX[i] > minX[j]
                    && minY[i] < maxY[j] && maxY[i] > minY[j]) {
                    layer = Math.max(layer, layers[j] + 1);
                }
            }
            layers[i] = layer;
        }

        for (int i = 0; i < count; i++) {
            if (!visible[i]) continue;
            renderElement(elements.get(i), minX[i], minY[i], layers[i]);
        }
    }

    private float zOfLayer(int layer) {
        return layer == BASE_LAYER
            ? RenderConstants.SURFACE_OFFSET
            : RenderConstants.SURFACE_OFFSET + (layer + 1) * context.elementStep();
    }

    private static int orderOfLayer(int layer) {
        return layer == BASE_LAYER
            ? RenderConstants.BASE_ORDER
            : 1 + 2 * layer;
    }

    /**
     * Renders the front texture of the road sign.
     */
    private void renderFront() {
        var frontTexture = roadSign.frontTexture();
        context.withTranslation(0, 0, RenderConstants.SURFACE_OFFSET, () -> {
            context.textureRenderer().renderBaseTexture(RenderConstants.BASE_ORDER, frontTexture, 1f);
        });
    }

    /**
     * Renders the back texture of the road sign.
     */
    private void renderBack() {
        context.withFlip(roadSign.blockWidth(), () -> {
            var backTexture = RoadSign.maskedBackOf(roadSign.frontSource(), roadSign.backSource())
                .resolve(roadSign.colorResolver());
            context.withTranslation(0, 0, RenderConstants.SURFACE_OFFSET, () -> {
                context.textureRenderer().renderBaseTexture(RenderConstants.BASE_ORDER, backTexture, 1f);
            });
        });
    }

    /**
     * Renders the road sign with its elements and textures.
     */
    public void render() {
        context.stack().pushPose();
        // Set up the transformatiosn for the road sign based on its direction and alignment
        setupTransform();
        // Render the front texture of the road sign
        renderFront();
        // Render elements
        renderElements();
        // Render the back texture of the road sign
        renderBack();

        // End pose
        context.stack().popPose();
    }


    /**
     * Renders a sign element using its corresponding renderer.
     *
     * @param element  the sign element to render
     * @param alignedX the precomputed aligned X position in sign space
     * @param alignedY the precomputed aligned Y position in sign space
     * @param layer    the computed overlap layer for this element
     * @param <T>      the type of the sign element, which must extend SignElement
     */
    private <T extends SignElement> void renderElement(T element, float alignedX, float alignedY, int layer) {
        var renderer = rendererForElement(element);
        var x = alignedX / BLOCK_PIXELS;
        var y = alignedY / BLOCK_PIXELS;
        var z = zOfLayer(layer);
        var order = orderOfLayer(layer);
        context.withTranslation(x, y, z, () -> {
            renderer.render(element, context, roadSign, order);
        });
    }

    /**
     * Returns the renderer for a given sign element based on its type.
     *
     * @param element the sign element for which to retrieve the renderer
     * @param <T>     the type of the sign element, which must extend SignElement
     * @return the renderer corresponding to the type of the sign element
     */
    @SuppressWarnings("unchecked")
    private <T extends SignElement> ElementRenderer<T> rendererForElement(T element) {
        return (ElementRenderer<T>) switch (element.typeKey()) {
            case TextElement.TYPE -> TEXT_RENDERER;
            case SymbolElement.TYPE -> SYMBOL_RENDERER;
            case PlateElement.TYPE -> PLATE_RENDERER;
            default -> throw new IllegalArgumentException("No renderer found for element type: " + element.typeKey());
        };
    }
}
