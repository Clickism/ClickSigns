package de.clickism.clicksigns.sign.texture.source;

/**
 * A texture processor that can be resized to produce output images of different dimensions.
 */
public interface ResizableTextureProcessor extends TextureProcessor {
    /**
     * Resizes this texture processor to output images of the specified width and height.
     * <p>
     * Fails silently if the processor does not support resizing in the specified direction(s).
     *
     * @param width  the desired width of the output image
     * @param height the desired height of the output image
     * @return a new ResizableTextureProcessor instance that produces images of the specified size
     */
    ResizableTextureProcessor resize(int width, int height);

    /**
     * Checks if this texture processor can be resized horizontally.
     * @return true if the processor can be resized horizontally, false otherwise
     */
    default boolean isHorizontallyResizable() {
        return isResizable(true);
    }

    /**
     * Checks if this texture processor can be resized vertically.
     * @return true if the processor can be resized vertically, false otherwise
     */
    default boolean isVerticallyResizable() {
        return isResizable(false);
    }

    /**
     * Checks if this texture processor can be resized in the specified direction.
     *
     * @param horizontal true to check for horizontal resizing, false for vertical resizing
     * @return true if the processor can be resized in the specified direction, false otherwise
     */
    boolean isResizable(boolean horizontal);

    /**
     * Returns the width of the output image produced by this texture processor.
     * @return the width of the output image
     */
    int outputWidth();

    /**
     * Returns the height of the output image produced by this texture processor.
     * @return the height of the output image
     */
    int outputHeight();


}
