package de.clickism.clicksigns.util;

import de.clickism.clicksigns.serialization.codec.CommonCodec;
import de.clickism.clicksigns.serialization.codec.PacketCodec;
import de.clickism.clicksigns.serialization.codec.TagCodec;

/**
 * Represents integer values along the X, Y, and Z axes.
 *
 * @param x x-axis value
 * @param y y-axis value
 * @param z z-axis value
 */
public record AxisValues(
    int x,
    int y,
    int z
) {
    public static final AxisValues ZERO = new AxisValues(0, 0, 0);

    public boolean isZero() {
        return x == 0 && y == 0 && z == 0;
    }

    public AxisValues withX(int x) {
        return new AxisValues(x, y, z);
    }

    public AxisValues withY(int y) {
        return new AxisValues(x, y, z);
    }

    public AxisValues withZ(int z) {
        return new AxisValues(x, y, z);
    }

    public boolean isWithinBounds(int min, int max) {
        return x >= min && x <= max
            && y >= min && y <= max
            && z >= min && z <= max;
    }

    public static CommonCodec<AxisValues> codec() {
        return CommonCodec.of(
            TagCodec.of(
                (writer, value) -> {
                    writer.putInt("x", value.x);
                    writer.putInt("y", value.y);
                    writer.putInt("z", value.z);
                },
                reader -> new AxisValues(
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
                buffer -> new AxisValues(
                    buffer.readInt(),
                    buffer.readInt(),
                    buffer.readInt()
                )
            )
        );
    }
}
