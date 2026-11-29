package dev.turtywurty.industria.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.state.IndustriaBlockEntityRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class MultiblockProjectorBlockEntityRenderer extends IndustriaBlockEntityRenderer<
        MultiblockProjectorBlockEntity,
        MultiblockProjectorBlockEntityRenderer.MultiblockProjectorState
        > {
    public MultiblockProjectorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public MultiblockProjectorState createRenderState() {
        return new MultiblockProjectorState();
    }

    @Override
    public void extractRenderState(MultiblockProjectorBlockEntity blockEntity, MultiblockProjectorState state, float tickProgress, Vec3 cameraPos, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        super.extractRenderState(blockEntity, state, tickProgress, cameraPos, crumblingOverlay);
        state.projecting = blockEntity.isProjecting();
        state.offsetX = blockEntity.getOffsetX();
        state.offsetY = blockEntity.getOffsetY();
        state.offsetZ = blockEntity.getOffsetZ();
        state.multiblockParts.clear();
        state.multiblockParts.addAll(blockEntity.getMultiblockParts());
    }

    @Override
    protected void onRender(
            MultiblockProjectorBlockEntityRenderer.MultiblockProjectorState state,
            PoseStack matrices,
            SubmitNodeCollector queue,
            int light,
            int overlay
    ) {
        if (state.projecting) {
            int offsetX = state.offsetX;
            int offsetY = state.offsetY;
            int offsetZ = state.offsetZ;

            Player player = Minecraft.getInstance().player;
            if (player == null)
                return;

            float tickProgress = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            Vec3 start = player.getEyePosition(tickProgress);
            Vec3 end = start.add(player.getViewVector(tickProgress).scale(player.blockInteractionRange()));
            MultiblockProjectorBlockEntity.TargetedPart targetedPart = MultiblockProjectorBlockEntity.findTargetedPart(
                    state.multiblockParts,
                    state.offsetX, state.offsetY, state.offsetZ,
                    state.blockPos,
                    start, end
            );

            var random = new Random(state.multiblockParts.hashCode());
            for (MultiblockProjectorBlockEntity.MultiblockPart part : state.multiblockParts) {
                AABB bounds = part.getBounds().move(state.blockPos).move(offsetX, offsetY, offsetZ);
                if(part.isFilled()) {
                    Gizmos.cuboid(bounds, GizmoStyle.stroke(0xFF00FF00));
                    continue;
                }

                int color = ARGB.color(255, random.nextInt(255), random.nextInt(255), random.nextInt(255));

                HitResult vanillaHit = Minecraft.getInstance().hitResult;
                boolean targeted = targetedPart.part() == part &&
                        (vanillaHit == null
                                || vanillaHit.getType() == HitResult.Type.MISS
                                || start.distanceToSqr(targetedPart.hit()) < start.distanceToSqr(vanillaHit.getLocation()));

                if (targeted) {
                    color = ARGB.scaleRGB(color, 1.5f);
                }

                Gizmos.cuboid(bounds, GizmoStyle.stroke(color));
            }
        }
    }

    public static class MultiblockProjectorState extends IndustriaBlockEntityRenderState {
        private boolean projecting;
        private int offsetX, offsetY, offsetZ;
        private final List<MultiblockProjectorBlockEntity.MultiblockPart> multiblockParts = new ArrayList<>();

        public MultiblockProjectorState() {
            super(0);
        }
    }
}
