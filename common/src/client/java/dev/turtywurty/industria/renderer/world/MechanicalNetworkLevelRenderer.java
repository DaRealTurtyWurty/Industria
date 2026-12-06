package dev.turtywurty.industria.renderer.world;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.turtywurty.industria.block.GearboxBlock;
import dev.turtywurty.industria.data.ClientMechanicalShaftRotations;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.init.ModModels;
import dev.turtywurty.industria.mechanical.MechanicalShaftRotation;
import dev.turtywurty.turtymultiloader.event.client.LevelRenderContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MechanicalNetworkLevelRenderer implements IndustriaLevelRenderer {
    @Override
    public void render(LevelRenderContext context) {
        ClientLevel level = context.level();
        if (level == null)
            return;

        Map<ChunkPos, Map<BlockPos, Long>> chunks = ClientMechanicalShaftRotations.getMechanicalShaftChunks(level);
        if (chunks.isEmpty())
            return;

        var models = context.client().getModelManager();
        List<BlockStateModelPart> shaftParts = collectParts(ModModels.MECHANICAL_SHAFT_MODEL.get(models));
        List<BlockStateModelPart> socketParts = collectParts(ModModels.GEARBOX_SOCKET_MODEL.get(models));

        Vec3 cameraPos = context.gameRenderer().mainCamera().position();
        long gameTick = level.getGameTime();
        float partialTick = context.client().getDeltaTracker().getGameTimeDeltaPartialTick(false);

        Map<Long, Float> angles = new HashMap<>();
        for (Map<BlockPos, Long> chunk : chunks.values()) {
            for (Map.Entry<BlockPos, Long> entry : chunk.entrySet()) {
                BlockPos pos = entry.getKey();
                BlockState state = level.getBlockState(pos);
                if (!state.is(ModBlocks.MECHANICAL_SHAFT.get()) && !state.is(ModBlocks.GEARBOX.get()))
                    continue;

                float angle = angles.computeIfAbsent(entry.getValue(), networkId -> {
                    MechanicalShaftRotation rotation = ClientMechanicalShaftRotations.getRotation(level, networkId);
                    return rotation == null ? 0f : rotation.angleAt(gameTick, partialTick);
                });

                Vec3 center = Vec3.atCenterOf(pos).subtract(cameraPos);
                int light = LightCoordsUtil.getLightCoords(level, pos);

                if (state.getBlock() instanceof GearboxBlock gearbox) {
                    for (Direction port : gearbox.getMechanicalPorts(state)) {
                        submitRotatingPart(context, socketParts, center, port, angle, light);
                    }
                } else {
                    Direction face = state.getValue(BlockStateProperties.AXIS).getNegative();
                    submitRotatingPart(context, shaftParts, center, face, angle, light);
                }
            }
        }
    }

    private static List<BlockStateModelPart> collectParts(@Nullable BlockStateModel model) {
        if (model == null)
            return List.of();

        List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(RandomSource.create(0L), parts);
        return parts;
    }

    private static void submitRotatingPart(
        LevelRenderContext context, List<BlockStateModelPart> parts, Vec3 center, Direction face, float angle, int light
    ) {
        if (parts.isEmpty())
            return;

        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(center.x, center.y, center.z);
        switch (face) {
            case EAST -> poseStack.rotate(Axis.YP.rotationDegrees(-90f));
            case WEST -> poseStack.rotate(Axis.YP.rotationDegrees(90f));
            case SOUTH -> poseStack.rotate(Axis.YP.rotationDegrees(180f));
            case UP -> poseStack.rotate(Axis.XP.rotationDegrees(90f));
            case DOWN -> poseStack.rotate(Axis.XP.rotationDegrees(-90f));
        }
        float localAngle = face.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? angle : -angle;
        poseStack.rotate(Axis.ZP.rotation(localAngle));
        poseStack.translate(-0.5, -0.5, -0.5);
        context.submitNodeCollector().submitBlockModel(poseStack, RenderTypes.solidMovingBlock(), parts,
            BlockModelRenderState.EMPTY_TINTS, light, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
