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
     * Resizes this texture processor along a single axis, keeping the other dimension unchanged.
     *
     * @param axis the axis to resize
     * @param size the desired size along that axis
     * @return a new ResizableTextureProcessor instance resized along the specified axis
     */
    default ResizableTextureProcessor resize(Axis axis, int size) {
        return axis == Axis.HORIZONTAL
            ? resize(size, outputHeight())
            : resize(outputWidth(), size);
    }

    /**
     * Checks if this texture processor can be resized in the specified direction.
     *
     * @param axis the axis along which to check for resizability (horizontal or vertical)
     * @return true if the processor can be resized in the specified direction, false otherwise
     */
    boolean isResizable(Axis axis);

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

    /**
     * Returns the minimum size along the specified axis that preserves non-resizable
     * regions (such as edge insets) with a non-empty center.
     *
     * @param axis the axis to query
     * @return the minimum size along the specified axis
     */
    default int minSize(Axis axis) {
        return 1;
    }
}
