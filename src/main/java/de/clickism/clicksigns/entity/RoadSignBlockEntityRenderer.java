package de.clickism.clicksigns.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import de.clickism.clicksigns.render.RenderConstants;
import de.clickism.clicksigns.render.RenderContext;
import de.clickism.clicksigns.render.RoadSignRenderer;
import de.clickism.clicksigns.sign.RoadSign;
import de.clickism.clickui.util.Util;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

//? if >=26.1 {
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.SubmitNodeCollector;
//?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
*///?}

/**
 * Renderer for road signs
 */
public class RoadSignBlockEntityRenderer
    //? if >=26.1 {
    implements BlockEntityRenderer<RoadSignBlockEntity, RoadSignBlockEntityRenderer.RenderState>
    //?} else
    //implements BlockEntityRenderer<RoadSignBlockEntity>
{

    private static BlockPos previewPos = null;
    private static RoadSign previewSign = null;

    /**
     * Keep the default road sign cached
     */
    private RoadSign defaultRoadSign = null;

    /**
     * Sets a client-side preview road sign to render at the given position.
     *
     * @param pos      the position of the road sign block entity
     * @param roadSign the preview road sign to render
     */
    public static void setPreview(BlockPos pos, RoadSign roadSign) {
        previewPos = pos;
        previewSign = roadSign;
    }

    /**
     * Clears any active client-side preview road sign.
     */
    public static void clearPreview() {
        previewPos = null;
        previewSign = null;
    }

    public RoadSignBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        // No initialization needed
    }

    //? if >=26.1 {

    @Override
    public void submit(
        @NonNull RenderState state,
        @NonNull PoseStack poseStack,
        @NonNull SubmitNodeCollector submitNodeCollector,
        @NonNull CameraRenderState camera
    ) {
        var roadSign = state.roadSign;
        var direction = state.direction;
        var light = roadSign.glowing()
            ? RenderConstants.FULL_BRIGHT
            : state.lightCoords;
        var renderer = new RoadSignRenderer(
            new RenderContext(poseStack, submitNodeCollector, light, direction, state.cameraDistance),
            roadSign
        );
        renderer.render();
    }

    @Override
    public void extractRenderState(
        @NonNull RoadSignBlockEntity blockEntity,
        @NonNull RenderState state,
        float partialTicks,
        @NonNull Vec3 cameraPosition,
        ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.roadSign = roadSignToRender(blockEntity);
        state.direction = blockEntity.getBlockState().getValue(HORIZONTAL_FACING);
        state.cameraDistance = cameraDistance(blockEntity, cameraPosition);
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    public static class RenderState extends BlockEntityRenderState {
        private RoadSign roadSign;
        private Direction direction;
        private float cameraDistance;
    }

    //?} else {

    /*@Override
    public void render(
        RoadSignBlockEntity entity,
        float partialTicks,
        PoseStack stack,
        MultiBufferSource source,
        int light,
        int overlay
    ) {
        // Use road sign renderer
        var roadSign = roadSignToRender(entity);
        var direction = entity.getBlockState().getValue(HORIZONTAL_FACING);
        var cameraPosition = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var effectiveLight = roadSign.glowing() ? RenderConstants.FULL_BRIGHT : light;
        var renderer = new RoadSignRenderer(
            new RenderContext(stack, source, effectiveLight, direction, cameraDistance(entity, cameraPosition)),
            roadSign
        );
        renderer.render();
    }

    *///?}

    private static float cameraDistance(RoadSignBlockEntity blockEntity, Vec3 cameraPosition) {
        var pos = blockEntity.getBlockPos();
        double dx = (pos.getX() + 0.5) - cameraPosition.x;
        double dy = (pos.getY() + 0.5) - cameraPosition.y;
        double dz = (pos.getZ() + 0.5) - cameraPosition.z;
        return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /**
     * Returns the road sign to render for the given block entity.
     * If the block entity has no road sign, a default road sign is created and returned.
     *
     * @param entity the block entity to get the road sign from
     * @return the road sign to render
     */
    private RoadSign roadSignToRender(RoadSignBlockEntity entity) {
        if (previewPos != null && previewSign != null) {
            if (Util.currentScreen() == null) {
                clearPreview();
            } else if (entity.getBlockPos().equals(previewPos)) {
                return previewSign;
            }
        }
        var roadSign = entity.roadSign();
        if (roadSign == null) {
            roadSign = getOrCreateDefault();
        }
        return roadSign;
    }

    /**
     * Returns the default road sign, creating it if it does not exist.
     *
     * @return the default road sign
     */
    private RoadSign getOrCreateDefault() {
        if (defaultRoadSign == null) {
            defaultRoadSign = RoadSign.createDefault();
        }
        return defaultRoadSign;
    }
}