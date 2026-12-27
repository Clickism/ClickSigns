package de.clickism.clicksigns.sign.codec;

import de.clickism.clicksigns.serialization.TagReader;
import de.clickism.clicksigns.serialization.codec.CommonCodec;
import de.clickism.clicksigns.serialization.codec.PacketCodec;
import de.clickism.clicksigns.serialization.codec.TagCodec;
import de.clickism.clicksigns.sign.Alignment;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.element.SignElement;
import de.clickism.clicksigns.sign.texture.source.TextureSource;
import de.clickism.clicksigns.util.AxisValues;

import java.util.ArrayList;
import java.util.List;

/**
 * Codec for serializing and deserializing {@link RoadSign} objects.
 */
public interface RoadSignCodec {
    /**
     * Checks if the given {@link TagReader} contains any valid/invalid road sign.
     *
     * @param reader the tag reader to check
     * @return true if the tag reader contains a valid/invalid road sign, false otherwise
     */
    static boolean hasSign(TagReader reader) {
        return reader.getTag("front").isSuccess() || reader.getTag("back").isSuccess();
    }

    /**
     * Gets the codec for serializing and deserializing road signs.
     *
     * @return the codec for road signs
     */
    static CommonCodec<RoadSign> codec() {
        return CommonCodec.of(
            TagCodec.of(
                (tag, sign) -> {
                    tag.putTag("front", front -> {
                        TextureSource.codec().writeTag(front, sign.frontSource());
                    });
                    tag.putTag("back", back -> {
                        TextureSource.codec().writeTag(back, sign.backSource());
                    });
                    tag.putCollection("elements", sign.elements(), SignElementCodec.codec().tagWriter());
                    tag.putString("alignment", sign.alignment().name());
                    if (!sign.offsets().isZero()) {
                        tag.putTag("offsets", offsets -> {
                            AxisValues.codec().writeTag(offsets, sign.offsets());
                        });
                    }
                    if (!sign.rotation().isZero()) {
                        tag.putTag("rotation", rotation -> {
                            AxisValues.codec().writeTag(rotation, sign.rotation());
                        });
                    }
                    if (sign.glowing()) {
                        tag.putBoolean("glowing", true);
                    }
                },
                (tag) -> {
                    var frontTag = tag.getTag("front").orElseThrow();
                    var backTag = tag.getTag("back").orElseThrow();
                    var front = TextureSource.codec().readTag(frontTag);
                    var back = TextureSource.codec().readTag(backTag);
                    var elements = tag.contains("elements")
                        ? tag.getCollection("elements", SignElementCodec.codec().tagReader()).orElseThrow()
                        : List.<SignElement>of();
                    var alignment = Alignment.valueOf(
                        tag.contains("alignment")
                            ? tag.getString("alignment").orElseThrow()
                            : RoadSign.DEFAULT_ALIGNMENT.name()
                    );
                    var offsets = tag.contains("offsets")
                        ? tag.getTag("offsets")
                        .map(AxisValues.codec()::readTagOrThrow)
                        .orElseThrow()
                        : AxisValues.ZERO;
                    var rotation = tag.contains("rotation")
                        ? tag.getTag("rotation")
                        .map(AxisValues.codec()::readTagOrThrow)
                        .orElseThrow()
                        : AxisValues.ZERO;
                    var glowing = tag.getBoolean("glowing").orElse(false);
                    return new RoadSign(front, back, new ArrayList<>(elements), alignment, offsets, rotation, glowing);
                }
            ),
            PacketCodec.of(
                (buf, sign) -> {
                    TextureSource.codec().writePacket(buf, sign.frontSource());
                    TextureSource.codec().writePacket(buf, sign.backSource());
                    PacketCodec.writeCollection(buf, sign.elements(), SignElementCodec.codec().packetWriter());
                    buf.writeInt(sign.alignment().ordinal());
                    AxisValues.codec().writePacket(buf, sign.offsets());
                    AxisValues.codec().writePacket(buf, sign.rotation());
                    buf.writeBoolean(sign.glowing());
                },
                (buf) -> {
                    var front = TextureSource.codec().readPacket(buf);
                    var back = TextureSource.codec().readPacket(buf);
                    var elements = PacketCodec.readList(buf, SignElementCodec.codec().packetReader());
                    var alignment = Alignment.values()[buf.readInt()];
                    var offsets = AxisValues.codec().readPacket(buf);
                    var rotation = AxisValues.codec().readPacket(buf);
                    var glowing = buf.readBoolean();
                    return new RoadSign(front, back, elements, alignment, offsets, rotation, glowing);
                }
            )
        );
    }
}
