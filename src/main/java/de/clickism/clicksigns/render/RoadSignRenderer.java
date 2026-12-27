package de.clickism.clicksigns.render;

import com.mojang.math.Axis;
import de.clickism.clicksigns.render.SignLayoutCache.PlacedElement;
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
 * Road sign renderer.
 */
public final class RoadSignRenderer {
    private static final TextRenderer TEXT_RENDERER = new TextRenderer();
    private static final SymbolRenderer SYMBOL_RENDERER = new SymbolRenderer();
    private static final PlateRenderer PLATE_RENDERER = new PlateRenderer();

    private final RoadSign roadSign;
    private final RenderContext context;

    /**
     * Creates a new road sign renderer for the given rendering context and road sign.
     */
    public RoadSignRenderer(
        RenderContext context,
        @NotNull RoadSign roadSign
    ) {
        this.context = context;
        this.roadSign = roadSign;
    }

    /**
     * Renders the road sign with its front texture, elements, and back texture.
     */
    public void render() {
        context.withPose(() -> {
            setupTransform();
            renderFront();
            renderElements();
            renderBack();
        });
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

        // Apply offsets
        var offsets = roadSign.offsets();
        stack.translate(
            offsetX + offsets.x() / BLOCK_PIXELS,
            offsetY + offsets.y() / BLOCK_PIXELS,
            offsets.z() / BLOCK_PIXELS
        );

        // Apply rotation around sign center
        var rotation = roadSign.rotation();
        if (!rotation.isZero()) {
            float centerX = roadSign.blockWidth() / 2;
            float centerY = roadSign.blockHeight() / 2;
            stack.translate(centerX, centerY, 0);
            if (rotation.y() != 0) context.rotate(Axis.YP, rotation.y());
            if (rotation.x() != 0) context.rotate(Axis.XP, -rotation.x());
            if (rotation.z() != 0) context.rotate(Axis.ZP, -rotation.z());
            stack.translate(-centerX, -centerY, 0);
        }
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
     * Renders all visible elements of the road sign using the cached overlap-graph layout.
     */
    private void renderElements() {
        for (var placed : SignLayoutCache.layoutOf(roadSign)) {
            renderElement(placed);
        }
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

    private void renderElement(PlacedElement placed) {
        renderElement(
            placed.element(),
            placed.blockX(),
            placed.blockY(),
            placed.zOffset(context.elementStep()),
            placed.order()
        );
    }

    /**
     * Renders a sign element using its corresponding renderer.
     */
    private <T extends SignElement> void renderElement(T element, float x, float y, float z, int order) {
        var renderer = rendererForElement(element);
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
    private static <T extends SignElement> ElementRenderer<T> rendererForElement(T element) {
        return (ElementRenderer<T>) switch (element.typeKey()) {
            case TextElement.TYPE -> TEXT_RENDERER;
            case SymbolElement.TYPE -> SYMBOL_RENDERER;
            case PlateElement.TYPE -> PLATE_RENDERER;
            default -> throw new IllegalArgumentException("No renderer found for element type: " + element.typeKey());
        };
    }
}
