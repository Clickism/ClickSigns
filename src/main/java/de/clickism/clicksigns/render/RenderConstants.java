package de.clickism.clicksigns.render;

import net.minecraft.util.Mth;

public class RenderConstants {
    public static final float SURFACE_OFFSET = 0.001f; // base plane, in blocks
    public static final float MIN_ELEMENT_STEP = 0.0001f; // per-layer depth separation up close, in blocks
    public static final float MAX_ELEMENT_STEP = 0.04f; // per-layer depth separation at max distance, in blocks
    // 24-bit depth buffer precision degrades ~d^2 / (near * 2^24) (~1.2e-6 * d^2);
    // scaled to keep even half-step text offsets comfortably above z-fighting at distance.
    public static final float DISTANCE_STEP_SCALE = 0.000016f;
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
