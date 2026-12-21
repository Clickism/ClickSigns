package de.clickism.clicksigns.util;

/**
 * Represents a 2D scale factor with independent horizontal ({@code x}) and vertical ({@code y}) components.
 *
 * @param x horizontal scale factor
 * @param y vertical scale factor
 */
public record Scale(
    float x,
    float y
) {
    public static final Scale ONE = uniform(1.0f);

    /**
     * Creates a uniform scale with the same factor on both axes.
     *
     * @param scale the scale factor for both x and y
     * @return a new uniform {@link Scale}
     */
    public static Scale uniform(float scale) {
        return new Scale(scale, scale);
    }

    /**
     * Returns whether both axes have the same scale factor.
     *
     * @return true if x and y are equal
     */
    public boolean isUniform() {
        return Float.compare(x, y) == 0;
    }

    /**
     * Multiplies both axes by the given scalar factor.
     *
     * @param factor the multiplier
     * @return a new scaled {@link Scale}
     */
    public Scale multiplied(float factor) {
        return new Scale(x * factor, y * factor);
    }

    /**
     * Checks whether both components are finite and within {@code [min, max]}.
     *
     * @param min minimum allowed scale (inclusive)
     * @param max maximum allowed scale (inclusive)
     * @return true if both x and y are finite and within bounds
     */
    public boolean isWithinBounds(float min, float max) {
        return Float.isFinite(x) && Float.isFinite(y)
            && x >= min && x <= max
            && y >= min && y <= max;
    }
}
