package dev.turtywurty.industria.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.turtywurty.industria.blockentity.SteamGeneratorBlockEntity;
import dev.turtywurty.industria.state.IndustriaBlockEntityRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class SteamGeneratorBlockEntityRenderer
    extends IndustriaBlockEntityRenderer<SteamGeneratorBlockEntity, IndustriaBlockEntityRenderState> {
    public SteamGeneratorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void setupBlockEntityTransformations(PoseStack matrices, IndustriaBlockEntityRenderState state) {
        matrices.pushPose();
        if (state.multiblockFormed) {
            matrices.translate(-1.0, 0.0, -1.0);
            matrices.scale(3.0f, 2.0f, 3.0f);
        }
    }

    @Override
    protected void onRender(
        IndustriaBlockEntityRenderState state,
        PoseStack matrices,
        SubmitNodeCollector queue,
        int light,
        int overlay
    ) {
        if (state.movingBlockRenderState != null) {
            queue.submitMovingBlock(matrices, state.movingBlockRenderState, 0);
        }
    }
}
