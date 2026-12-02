package dev.turtywurty.industria.mixin;

import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import dev.turtywurty.industria.renderer.projector.ProjectorPass;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;close()V", shift = At.Shift.AFTER))
    private void industria$drawProjectors(
        GraphicsResourceAllocator allocator,
        boolean renderOutline,
        CameraRenderState camera,
        GpuBufferSlice terrainFog,
        Vector4f fogColor,
        boolean renderSky,
        boolean consistentDepthRequired,
        CallbackInfo callbackInfo
    ) {
        ProjectorPass.draw(allocator, camera);
    }
}
