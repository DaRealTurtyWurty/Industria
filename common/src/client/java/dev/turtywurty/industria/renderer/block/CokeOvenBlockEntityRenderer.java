package dev.turtywurty.industria.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.turtywurty.industria.blockentity.CokeOvenBlockEntity;
import dev.turtywurty.industria.model.CokeOvenModel;
import dev.turtywurty.industria.state.IndustriaBlockEntityRenderState;
import dev.turtywurty.industria.util.ModelSubmitUtils;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class CokeOvenBlockEntityRenderer
    extends IndustriaBlockEntityRenderer<CokeOvenBlockEntity, IndustriaBlockEntityRenderState> {
    private final CokeOvenModel model;

    public CokeOvenBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        this.model = new CokeOvenModel(context.bakeLayer(CokeOvenModel.LAYER_LOCATION));
    }

    @Override
    public IndustriaBlockEntityRenderState createRenderState() {
        return new IndustriaBlockEntityRenderState(3);
    }

    @Override
    public void extractRenderState(
        CokeOvenBlockEntity blockEntity,
        IndustriaBlockEntityRenderState state,
        float tickProgress,
        Vec3 cameraPos,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay
    ) {
        super.extractRenderState(blockEntity, state, tickProgress, cameraPos, crumblingOverlay);
        state.updateItemRenderState(0, this, blockEntity, blockEntity.getFuelInventory().getItem(0));
        state.updateItemRenderState(1, this, blockEntity, blockEntity.getInputInventory().getItem(0));
        state.updateItemRenderState(2, this, blockEntity, blockEntity.getOutputInventory().getItem(0));
    }

    @Override
    protected void setupBlockEntityTransformations(PoseStack poses, IndustriaBlockEntityRenderState state) {
        poses.pushPose();
        if (!state.multiblockFormed)
            return;

        double centerX = state.multiblockRenderOffsetX;
        double centerZ = state.multiblockRenderOffsetZ;
        poses.translate(0.5 + centerX, 1.5, 0.5 + centerZ);
        poses.rotate(Axis.YP.rotation((float) Math.atan2(centerX, centerZ)));
        poses.rotate(Axis.ZP.rotationDegrees(180));
        poses.translate(0, 0, -0.5);
    }

    @Override
    protected void onRender(
        IndustriaBlockEntityRenderState state,
        PoseStack poses,
        SubmitNodeCollector queue,
        int light,
        int overlay
    ) {
        ModelSubmitUtils.submitModel(queue, this.model, null,
            poses, this.model.renderType(CokeOvenModel.TEXTURE_LOCATION),
            light, overlay, 0, state.breakProgress);

        poses.pushPose();
        poses.rotate(Axis.ZP.rotationDegrees(180));
        poses.scale(0.225f, 0.225f, 0.225f);
        poses.translate(0f, -4f, -0.75f);
        for (int i = 0; i < 18; i++) {
            int row = i / 6;
            int col = i % 6;
            poses.pushPose();
            poses.translate(-2.5f + col * 1f, 0f, -1.5f + row * 1f);
            poses.rotate(Axis.YP.rotationDegrees((float) Math.cos(i * Math.PI) * 10f + (float) Math.sin(i) * 10f));
            state.renderItemRenderState(0, poses, queue);
            poses.popPose();
        }

        poses.popPose();
    }
}
