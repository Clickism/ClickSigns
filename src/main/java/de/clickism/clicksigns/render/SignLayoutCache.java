package de.clickism.clicksigns.render;

import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.element.PlateElement;
import de.clickism.clicksigns.sign.element.SignElement;
import de.clickism.clicksigns.sign.element.TextElement;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import static de.clickism.clicksigns.util.Constants.BLOCK_PIXELS;

/**
 * Computes and caches per-{@link RoadSign} element placements and Z-layers.
 * <p>
 * Elements are only pushed forward in Z when they intersect an earlier visible element,
 * minimizing depth protrusion while preserving render order.
 */
public final class SignLayoutCache {
    public static final int BASE_LAYER = -1;

    private static final PlacedElement[] EMPTY = new PlacedElement[0];

    /**
     * Cache with weak keys to allow garbage collection of road signs when they are no longer referenced elsewhere.
     */
    private static final Map<RoadSign, PlacedElement[]> CACHE =
        Collections.synchronizedMap(new WeakHashMap<>());

    private SignLayoutCache() {
        // Static class
    }

    /**
     * Precomputed placement and layer metadata for a visible sign element.
     *
     * @param element the sign element to render
     * @param blockX  aligned X position in blocks
     * @param blockY  aligned Y position in blocks
     * @param layer   overlap-graph layer ({@link #BASE_LAYER} for base plane, {@code >= 0} for raised layers)
     * @param order   render order derived from {@code layer}
     */
    public record PlacedElement(
        SignElement element,
        float blockX,
        float blockY,
        int layer,
        int order
    ) {
        /**
         * Computes the Z offset in blocks for this element given the current per-layer step.
         *
         * @param elementStep distance-adaptive per-layer Z separation in blocks
         * @return Z offset in blocks
         */
        public float zOffset(float elementStep) {
            return layer == BASE_LAYER
                ? RenderConstants.SURFACE_OFFSET
                : RenderConstants.SURFACE_OFFSET + (layer + 1) * elementStep;
        }
    }

    /**
     * Returns the cached element layout for the given road sign, computing it if absent.
     *
     * @param roadSign the road sign
     * @return precomputed placements for all visible elements in render order
     */
    public static PlacedElement[] layoutOf(RoadSign roadSign) {
        var cached = CACHE.get(roadSign);
        if (cached != null) {
            return cached;
        }
        var computed = computeLayout(roadSign);
        CACHE.put(roadSign, computed);
        return computed;
    }

    /**
     * Clears all cached layouts. Should be called on resource reload,
     * as font widths and texture dimensions may change.
     */
    public static void clear() {
        CACHE.clear();
    }

    /**
     * Computes the layout of all visible elements in the given road sign.
     * <p>
     * Elements are assigned a layer based on their overlap with earlier elements,
     * and their positions are adjusted to ensure they do not intersect.
     *
     * @param roadSign the road sign to compute the layout for
     * @return an array of placed elements in render order
     */
    private static PlacedElement[] computeLayout(RoadSign roadSign) {
        var elements = roadSign.elements();
        int count = elements.size();
        if (count == 0) {
            return EMPTY;
        }

        float[] minX = new float[count];
        float[] minY = new float[count];
        float[] maxX = new float[count];
        float[] maxY = new float[count];
        boolean[] visible = new boolean[count];
        int[] layers = new int[count];
        int visibleCount = 0;

        int signWidth = roadSign.width();
        int signHeight = roadSign.height();

        for (int i = 0; i < count; i++) {
            var element = elements.get(i);
            if (isEmpty(element)) {
                continue;
            }
            visible[i] = true;
            visibleCount++;

            float width = element.width();
            float height = element.height();
            var offset = element.alignment().offset();
            float x = element.x() + (offset.x - 1f) * (width / 2f);
            float y = element.y() + (offset.y - 1f) * (height / 2f);

            minX[i] = x;
            minY[i] = y;
            maxX[i] = x + width;
            maxY[i] = y + height;

            // Plates hanging off the sign sit on the base plane unless they overlap an earlier element
            boolean onBasePlane = element instanceof PlateElement
                && !intersects(minX[i], minY[i], maxX[i], maxY[i], 0, 0, signWidth, signHeight);
            int layer = onBasePlane ? BASE_LAYER : 0;

            for (int j = 0; j < i; j++) {
                if (!visible[j]) continue;
                if (intersects(minX[i], minY[i], maxX[i], maxY[i], minX[j], minY[j], maxX[j], maxY[j])) {
                    layer = Math.max(layer, layers[j] + 1);
                }
            }
            layers[i] = layer;
        }

        var result = new PlacedElement[visibleCount];
        int index = 0;
        for (int i = 0; i < count; i++) {
            if (!visible[i]) continue;
            int layer = layers[i];
            result[index++] = new PlacedElement(
                elements.get(i),
                minX[i] / BLOCK_PIXELS,
                minY[i] / BLOCK_PIXELS,
                layer,
                orderOfLayer(layer)
            );
        }
        return result;
    }

    private static boolean isEmpty(SignElement element) {
        return element instanceof TextElement text && text.text().isEmpty();
    }

    private static boolean intersects(
        float minX1, float minY1, float maxX1, float maxY1,
        float minX2, float minY2, float maxX2, float maxY2
    ) {
        return minX1 < maxX2 && maxX1 > minX2
            && minY1 < maxY2 && maxY1 > minY2;
    }

    private static int orderOfLayer(int layer) {
        return layer == BASE_LAYER
            ? RenderConstants.BASE_ORDER
            : 1 + 2 * layer;
    }
}
