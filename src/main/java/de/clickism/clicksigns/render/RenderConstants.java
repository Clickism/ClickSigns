package de.clickism.clicksigns.render;

import net.minecraft.util.Mth;

/**
 * Constants for rendering signs and their elements.
 */
public class RenderConstants {
    /**
     * Base Z offset for the sign surface in blocks, to avoid z-fighting with the world geometry.
     */
    public static final float SURFACE_OFFSET = 0.001f;
    /**
     * Minimum element step for per-layer depth separation in blocks, to avoid z-fighting between overlapping elements.
     */
    public static final float MIN_ELEMENT_STEP = 0.0001f;
    /**
     * Maximum element step for per-layer depth separation in blocks, to avoid excessive depth separation at distance.
     */
    public static final float MAX_ELEMENT_STEP = 0.008f;
    /**
     * Scale factor for distance-adaptive per-layer depth separation, in blocks per block^2.
     */
    public static final float DISTANCE_STEP_SCALE = 0.000004f;
    /**
     * Base render order for the sign surface, to ensure it is rendered before any elements.
     */
    public static final int BASE_ORDER = 0;

    /**
     * Computes the per-layer Z separation for a sign at the given distance from the camera.
     *
     * @param cameraDistance distance from the camera to the sign, in blocks
     * @return per-layer Z separation in blocks
     */
    public static float elementStep(float cameraDistance) {
        return Mth.clamp(
            MIN_ELEMENT_STEP + cameraDistance * cameraDistance * DISTANCE_STEP_SCALE,
            MIN_ELEMENT_STEP,
            MAX_ELEMENT_STEP
        );
    }
}
