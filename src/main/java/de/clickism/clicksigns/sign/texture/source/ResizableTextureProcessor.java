package de.clickism.clicksigns.sign.texture.source;

/**
 * A texture processor that can be resized to produce output images of different dimensions.
 */
public interface ResizableTextureProcessor extends TextureProcessor {
    /**
     * Resizes this texture processor to output images of the specified width and height.
     *
     * @param width  the desired width of the output image
     * @param height the desired height of the output image
     * @return a new ResizableTextureProcessor instance that produces images of the specified size
     */
    TextureProcessor resize(int width, int height);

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
