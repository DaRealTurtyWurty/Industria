package dev.turtywurty.industria.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity;
import dev.turtywurty.industria.model.ChemicalReactorModel;
import dev.turtywurty.industria.state.IndustriaBlockEntityRenderState;
import dev.turtywurty.industria.util.ModelSubmitUtils;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

public class ChemicalReactorBlockEntityRenderer
    extends IndustriaBlockEntityRenderer<ChemicalReactorBlockEntity, IndustriaBlockEntityRenderState> {
    private final ChemicalReactorModel formed;
    private final ChemicalReactorModel controller;

    public ChemicalReactorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        this.formed = new ChemicalReactorModel(context.bakeLayer(ChemicalReactorModel.FORMED));
        this.controller = new ChemicalReactorModel(context.bakeLayer(ChemicalReactorModel.CONTROLLER));
    }

    @Override
    protected void renderUnformedBlock(
        IndustriaBlockEntityRenderState state,
        PoseStack poses,
        SubmitNodeCollector queue,
        int light,
        int overlay
    ) {
        ModelSubmitUtils.submitModel(queue, this.controller, state, poses,
            this.controller.renderType(ChemicalReactorModel.TEXTURE), light, overlay, 0, state.breakProgress);
    }

    @Override
    protected void onRender(
        IndustriaBlockEntityRenderState state,
        PoseStack poses,
        SubmitNodeCollector queue,
        int light,
        int overlay
    ) {
        ModelSubmitUtils.submitModel(queue, this.formed, state, poses,
            this.formed.renderType(ChemicalReactorModel.TEXTURE), light, overlay, 0, state.breakProgress);
    }
}
