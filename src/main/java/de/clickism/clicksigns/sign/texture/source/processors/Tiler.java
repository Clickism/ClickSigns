package de.clickism.clicksigns.sign.texture.source.processors;

import de.clickism.clicksigns.serialization.codec.CommonCodec;
import de.clickism.clicksigns.serialization.codec.PacketCodec;
import de.clickism.clicksigns.serialization.codec.TagCodec;
import de.clickism.clicksigns.sign.texture.source.Image;
import de.clickism.clicksigns.sign.texture.source.ResizableTextureProcessor;
import de.clickism.clicksigns.sign.texture.source.TextureContext;
import de.clickism.clicksigns.sign.texture.source.TextureProcessor;
import de.clickism.clicksigns.util.Insets;

/**
 * Tiles a given image based on the specified edge insets and output dimensions.
 *
 * @param insets       the inset sizes for each edge in pixels
 * @param outputWidth  the width of the tiled image in pixels
 * @param outputHeight the height of the tiled image in pixels
 */
public record Tiler(
    Insets insets,
    int outputWidth,
    int outputHeight
) implements ResizableTextureProcessor {
    public static final String TYPE = "tiler";

    /**
     * Creates a new Tiler with uniform corner size on all four edges.
     *
     * @param cornerSize   the size of each edge inset in pixels
     * @param outputWidth  the width of the tiled image in pixels
     * @param outputHeight the height of the tiled image in pixels
     */
    public Tiler(int cornerSize, int outputWidth, int outputHeight) {
        this(Insets.uniform(cornerSize), outputWidth, outputHeight);
    }

    public static CommonCodec<Tiler> codec() {
        return CommonCodec.of(
            TagCodec.of(
                (writer, value) -> {
                    writer.putTag("insets", tag -> Insets.codec().writeTag(tag, value.insets));
                    writer.putInt("outputWidth", value.outputWidth);
                    writer.putInt("outputHeight", value.outputHeight);
                },
                reader -> {
                    var insets = reader.getTag("insets")
                        .map(tag -> Insets.codec().readTagOrThrow(tag))
                        .orElseGet(() -> Insets.uniform(
                            reader.getInt("cornerSize").orElseThrow(
                                "Tiler must have either uniform or non-uniform insets defined."
                            ))
                        );
                    return new Tiler(
                        insets,
                        reader.getInt("outputWidth").orElseThrow(),
                        reader.getInt("outputHeight").orElseThrow()
                    );
                }
            ),
            PacketCodec.of(
                (buffer, tiler) -> {
                    Insets.codec().writePacket(buffer, tiler.insets);
                    buffer.writeInt(tiler.outputWidth);
                    buffer.writeInt(tiler.outputHeight);
                },
                buffer -> new Tiler(
                    Insets.codec().readPacket(buffer),
                    buffer.readInt(),
                    buffer.readInt()
                )
            )
        );
    }

    @Override
    public Image process(Image input, TextureContext context) {
        var output = new Image(outputWidth, outputHeight);
        int inputWidth = input.width();
        int inputHeight = input.height();
        output.forEachPixel((x, y, empty) -> {
            int tiledX = tileCoordinate(x, inputWidth, outputWidth, insets.left(), insets.right());
            int tiledY = tileCoordinate(y, inputHeight, outputHeight, insets.top(), insets.bottom());
            int color = input.pixelAt(tiledX, tiledY);
            output.setPixelAt(x, y, color);
        });
        return output;
    }

    @Override
    public TextureProcessor resize(int width, int height) {
        return new Tiler(insets, width, height);
    }

    @Override
    public String identity(TextureContext context) {
        return this.toString();
    }

    /**
     * Maps an output pixel coordinate to its source coordinate in the input image along one axis
     * using 9-slice tiling: the start and end edges are kept at 1:1 scale, while the center
     * region between them is repeated to fill the remaining space.
     *
     * @param coord      the output pixel coordinate (x or y)
     * @param inputSize  the size of the input image along this axis
     * @param outputSize the size of the output image along this axis
     * @param startSize  the inset size at the start edge (left or top)
     * @param endSize    the inset size at the end edge (right or bottom)
     * @return the source coordinate in the input image
     */
    private int tileCoordinate(int coord, int inputSize, int outputSize, int startSize, int endSize) {
        int insetSum = startSize + endSize;
        int centerSize = inputSize - insetSum;
        if (centerSize < 0) {
            throw new IllegalArgumentException("Input size must be at least the sum of opposite edge insets.");
        }

        // Output is too small to fit both edges: crop them proportionally so they meet at `split`.
        if (outputSize < insetSum) {
            int split = (outputSize * startSize) / insetSum;
            return coord < split
                ? coord
                : inputSize - (outputSize - coord);
        }

        // Start edge: copy from the start of the input.
        if (coord < startSize) {
            return coord;
        }

        // End edge: copy keeping the same distance from the end of the image.
        if (coord >= outputSize - endSize) {
            return inputSize - (outputSize - coord);
        }

        // Center region: tile the input's center strip.
        // If the input has no center pixels left, repeat the seam pixel instead.
        if (centerSize == 0) {
            return Math.min(startSize, inputSize - 1);
        }
        int offsetInCenter = (coord - startSize) % centerSize;
        return startSize + offsetInCenter;
    }

    @Override
    public String typeKey() {
        return TYPE;
    }

    /**
     * Creates a new Tiler instance with the specified output size, keeping the insets the same.
     *
     * @param width  the new output width in pixels
     * @param height the new output height in pixels
     * @return a new Tiler instance with the specified output size
     */
    public Tiler withOutputSize(int width, int height) {
        return new Tiler(insets, width, height);
    }

    /**
     * Creates a new Tiler instance with the specified edge insets, keeping the output size the same.
     *
     * @param insets the new edge insets in pixels
     * @return a new Tiler instance with the specified insets
     */
    public Tiler withInsets(Insets insets) {
        return new Tiler(insets, outputWidth, outputHeight);
    }
}
