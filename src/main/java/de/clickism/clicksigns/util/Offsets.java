package de.clickism.clicksigns.util;

import de.clickism.clicksigns.serialization.codec.CommonCodec;
import de.clickism.clicksigns.serialization.codec.PacketCodec;
import de.clickism.clicksigns.serialization.codec.TagCodec;

/**
 * Represents a 3D offset in pixels along the X, Y, and Z axes.
 *
 * @param x horizontal offset in pixels
 * @param y vertical offset in pixels
 * @param z depth offset in pixels
 */
public record Offsets(
    int x,
    int y,
    int z
) {
    public static final Offsets ZERO = new Offsets(0, 0, 0);

    public boolean isZero() {
        return x == 0 && y == 0 && z == 0;
    }

    public Offsets withX(int x) {
        return new Offsets(x, y, z);
    }

    public Offsets withY(int y) {
        return new Offsets(x, y, z);
    }

    public Offsets withZ(int z) {
        return new Offsets(x, y, z);
    }

    public boolean isWithinBounds(int min, int max) {
        return x >= min && x <= max
            && y >= min && y <= max
            && z >= min && z <= max;
    }

    public static CommonCodec<Offsets> codec() {
        return CommonCodec.of(
            TagCodec.of(
                (writer, value) -> {
                    writer.putInt("x", value.x);
                    writer.putInt("y", value.y);
                    writer.putInt("z", value.z);
                },
                reader -> new Offsets(
                    reader.getInt("x").orElse(0),
                    reader.getInt("y").orElse(0),
                    reader.getInt("z").orElse(0)
                )
            ),
            PacketCodec.of(
                (buffer, value) -> {
                    buffer.writeInt(value.x);
                    buffer.writeInt(value.y);
                    buffer.writeInt(value.z);
                },
                buffer -> new Offsets(
                    buffer.readInt(),
                    buffer.readInt(),
                    buffer.readInt()
                )
            )
        );
    }
}
