package dev.turtywurty.industria.renderer.projector;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;

public interface MachinePreviewRenderer<S extends BlockEntityRenderState> {
    S createPreviewState();

    void submitStructure(S state, PoseStack poses, ModelPassSink<S> sink);

    @FunctionalInterface
    interface ModelPassSink<S extends BlockEntityRenderState> {
        void submit(Model<? super S> model, PoseStack poses, RenderType renderType);
    }
}
