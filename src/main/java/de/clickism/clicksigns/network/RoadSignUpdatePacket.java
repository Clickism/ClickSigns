package de.clickism.clicksigns.network;

import de.clickism.clicksigns.ClickSigns;
import de.clickism.clicksigns.entity.RoadSignBlockEntity;
import de.clickism.clicksigns.platform.Platform;
import de.clickism.clicksigns.platform.network.Packet;
import de.clickism.clicksigns.platform.network.PacketType;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clicksigns.sign.codec.RoadSignCodec;
import de.clickism.clicksigns.sign.element.PlateElement;
import de.clickism.clicksigns.sign.element.SignElement;
import de.clickism.clicksigns.sign.element.SymbolElement;
import de.clickism.clicksigns.sign.element.TextElement;
import de.clickism.clicksigns.util.Size;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Packet for updating a road sign
 *
 * @param pos      position of the road sign block entity
 * @param roadSign new road sign data
 */
public record RoadSignUpdatePacket(
    BlockPos pos,
    RoadSign roadSign
) implements Packet {

    /**
     * Maximum distance from the player to the road sign block entity for editing.
     */
    private static final double MAX_EDIT_DISTANCE = 8.0;

    /**
     * Maximum number of elements in a road sign.
     * This is used to prevent malicious clients from sending too many elements.
     */
    private static final double MAX_ELEMENTS = 256;

    public static final PacketType<RoadSignUpdatePacket> TYPE = new PacketType<>(
        ClickSigns.identifier("road_sign_update"),
        // Writer
        (buf, packet) -> {
            try {
                buf.writeBlockPos(packet.pos());
                RoadSignCodec.codec().writePacket(buf, packet.roadSign());
            } catch (Exception e) {
                throw new RuntimeException("Error writing RoadSignUpdatePacket", e);
            }
        },
        // Reader
        (buf) -> {
            try {
                BlockPos pos = buf.readBlockPos();
                RoadSign roadSign = RoadSignCodec.codec().readPacket(buf);
                return new RoadSignUpdatePacket(pos, roadSign);
            } catch (Exception e) {
                throw new RuntimeException("Error reading RoadSignUpdatePacket", e);
            }
        },
        // Server Handler
        (packet, player) -> {
            try {
                //~ if >=26.1 'serverLevel()' -> 'level()'
                var level = player.level();
                var blockEntity = level.getBlockEntity(packet.pos());
                if (!(blockEntity instanceof RoadSignBlockEntity roadSignBlockEntity)) return;
                // Validate packet
                if (!isValid(player, packet.pos(), packet.roadSign())) {
                    ClickSigns.LOGGER.warn("Player {} sent an invalid RoadSignUpdatePacket for road sign at {}.", player.getName().getString(), packet.pos());
                    return;
                }
                // Update road sign
                roadSignBlockEntity.updateRoadSign(packet.roadSign());
                Platform.network().sendToAllInLevel(level, packet);
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Error handling RoadSignUpdatePacket", e);
            }
        },
        // Client Handler
        (packet) -> {
            try {
                var client = Minecraft.getInstance();
                var level = client.level;
                if (level == null) return;
                var blockEntity = level.getBlockEntity(packet.pos());
                if (!(blockEntity instanceof RoadSignBlockEntity roadSignBlockEntity)) return;
                // Update road sign
                roadSignBlockEntity.updateRoadSign(packet.roadSign());
            } catch (Exception e) {
                ClickSigns.LOGGER.error("Error handling RoadSignUpdatePacket on client", e);
            }
        }
    );

    @Override
    public PacketType<?> type() {
        return TYPE;
    }

    /**
     * Validates the road sign update packet.
     *
     * @return true if the packet is valid, false otherwise
     */
    private static boolean isValid(@Nullable Player player, BlockPos pos, RoadSign roadSign) {
        if (player == null) return false;
        // Check distance
        if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > MAX_EDIT_DISTANCE * MAX_EDIT_DISTANCE) {
            ClickSigns.LOGGER.warn("Player {} is too far away from the road sign at {} to edit it.", player.getName().getString(), pos);
            return false;
        }
        // Check number of elements
        if (roadSign.elements().size() > MAX_ELEMENTS) {
            ClickSigns.LOGGER.warn("Player {} tried to send a road sign with too many elements ({}).", player.getName().getString(), roadSign.elements().size());
            return false;
        }
        // Check for null elements
        if (roadSign.elements().stream().anyMatch(Objects::isNull)) {
            ClickSigns.LOGGER.warn("Player {} tried to send a road sign with null elements.", player.getName().getString());
            return false;
        }
        // Check offsets are within bounds
        if (!roadSign.offsets().isWithinBounds(RoadSign.MIN_OFFSET, RoadSign.MAX_OFFSET)) {
            ClickSigns.LOGGER.warn("Player {} tried to send a road sign with invalid offsets ({}).", player.getName().getString(), roadSign.offsets());
            return false;
        }
        // Check rotation is within bounds
        if (!roadSign.rotation().isWithinBounds(RoadSign.MIN_ROTATION, RoadSign.MAX_ROTATION)) {
            ClickSigns.LOGGER.warn("Player {} tried to send a road sign with invalid rotation ({}).", player.getName().getString(), roadSign.rotation());
            return false;
        }
        // Check declared size is within bounds
        if (!isSizeWithinBonuds(roadSign.frontSource().declaredSize(), RoadSign.MIN_SIGN_SIZE, RoadSign.MAX_SIGN_SIZE)) {
            return false;
        }
        if (!isSizeWithinBonuds(roadSign.backSource().declaredSize(), RoadSign.MIN_SIGN_SIZE, RoadSign.MAX_SIGN_SIZE)) {
            return false;
        }
        // Check that elements are valid
        for (SignElement element : roadSign.elements()) {
            if (!isElementValid(element, player)) {
                ClickSigns.LOGGER.warn("Player {} tried to send a road sign with invalid element: {}.", player.getName().getString(), element);
                return false;
            }
        }
        return true;
    }

    /**
     * Checks if a sign element is valid.
     *
     * @param element the sign element to check
     * @param player  the player who sent the packet
     * @return true if the element is valid, false otherwise
     */
    private static boolean isElementValid(SignElement element, Player player) {
        if (element instanceof PlateElement plate) {
            if (!isSizeWithinBonuds(plate.frontSource().declaredSize(), PlateElement.MIN_PLATE_SIZE, PlateElement.MAX_PLATE_SIZE)) {
                return false;
            }
            if (!isSizeWithinBonuds(plate.backSource().declaredSize(), PlateElement.MIN_PLATE_SIZE, PlateElement.MAX_PLATE_SIZE)) {
                return false;
            }
        }
        if (element instanceof SymbolElement symbol) {
            if (!isSizeWithinBonuds(symbol.textureSource().declaredSize(), new Size(0, 0), RoadSign.MAX_SIGN_SIZE)) {
                return false;
            }
            if (!symbol.scale().isWithinBounds(SymbolElement.MIN_SCALE, SymbolElement.MAX_SCALE)) {
                ClickSigns.LOGGER.warn("Player {} tried to send a symbol element with invalid scale ({}).", player.getName().getString(), symbol.scale());
                return false;
            }
        }
        if (element instanceof TextElement text) {
            var pt = TextElement.scaleToPt(text.scale());
            if (pt < TextElement.MIN_TEXT_PT || text.scale() > TextElement.MAX_TEXT_PT) {
                ClickSigns.LOGGER.warn("Player {} tried to send a text element with invalid scale ({}).", player.getName().getString(), text.scale());
                return false;
            }
        }
        return true;
    }

    /**
     * Checks if a size is within bounds of the maximum and minimum sign sizes.
     *
     * @param size    the size to check
     * @return true if the size is within bounds, false otherwise
     */
    private static boolean isSizeWithinBonuds(@Nullable Size size, Size minSize, Size maxSize) {
        if (size == null) {
            return true;
        }
        // Check size is within bounds
        if (size.width() <= 0 || size.height() <= 0) {
            ClickSigns.LOGGER.warn("Size {} is invalid.", size);
            return false;
        }
        if (size.width() > maxSize.width() || size.height() > maxSize.height()) {
            ClickSigns.LOGGER.warn("Size {} is too large.", size);
            return false;
        }
        if (size.width() < minSize.width() || size.height() < minSize.height()) {
            ClickSigns.LOGGER.warn("Size {} is too small.", size);
            return false;
        }
        return true;
    }
}
