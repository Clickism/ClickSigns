package de.clickism.clicksigns.util;

import de.clickism.clicksigns.serialization.codec.CommonCodec;
import de.clickism.clicksigns.serialization.codec.PacketCodec;
import de.clickism.clicksigns.serialization.codec.TagCodec;

/**
 * Represents pixel inset sizes for each edge of a rectangle.
 *
 * @param top    inset from the top edge in pixels
 * @param right  inset from the right edge in pixels
 * @param bottom inset from the bottom edge in pixels
 * @param left   inset from the left edge in pixels
 */
public record Insets(
    int top,
    int right,
    int bottom,
    int left
) {
    public static final Insets ZERO = uniform(0);

    public Insets {
        if (top < 0 || right < 0 || bottom < 0 || left < 0) {
            throw new IllegalArgumentException(
                "Inset values cannot be negative: (" + top + ", " + right + ", " + bottom + ", " + left + ")"
            );
        }
    }

    /**
     * Creates uniform insets with the same size on all four edges.
     *
     * @param size inset size in pixels for all edges
     * @return a new uniform Insets instance
     */
    public static Insets uniform(int size) {
        return new Insets(size, size, size, size);
    }

    /**
     * Returns whether all four edges have the same inset size.
     *
     * @return true if top, right, bottom, and left are all equal
     */
    public boolean isUniform() {
        return top == right && right == bottom && bottom == left;
    }

    public Insets withTop(int top) {
        return new Insets(top, right, bottom, left);
    }

    public Insets withRight(int right) {
        return new Insets(top, right, bottom, left);
    }

    public Insets withBottom(int bottom) {
        return new Insets(top, right, bottom, left);
    }

    public Insets withLeft(int left) {
        return new Insets(top, right, bottom, left);
    }

    public static CommonCodec<Insets> codec() {
        return CommonCodec.of(
            TagCodec.of(
                (writer, value) -> {
                    if (value.isUniform()) {
                        writer.putInt("uniform", value.top);
                        return;
                    }
                    writer.putInt("top", value.top);
                    writer.putInt("right", value.right);
                    writer.putInt("bottom", value.bottom);
                    writer.putInt("left", value.left);
                },
                reader -> {
                    // Check uniform first
                    return reader.getInt("uniform")
                        .map(Insets::uniform)
                        .orElseGet(() -> new Insets(
                            reader.getInt("top").orElse(0),
                            reader.getInt("right").orElse(0),
                            reader.getInt("bottom").orElse(0),
                            reader.getInt("left").orElse(0)
                        ));
                }
            ),
            PacketCodec.of(
                (buffer, value) -> {
                    buffer.writeInt(value.top);
                    buffer.writeInt(value.right);
                    buffer.writeInt(value.bottom);
                    buffer.writeInt(value.left);
                },
                buffer -> new Insets(
                    buffer.readInt(),
                    buffer.readInt(),
                    buffer.readInt(),
                    buffer.readInt()
                )
            )
        );
    }
}
