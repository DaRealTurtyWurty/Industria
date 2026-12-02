package dev.turtywurty.industria.renderer.projector;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.resource.RenderTargetDescriptor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.textures.FilterMode;
import dev.turtywurty.industria.util.IndustriaRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ProjectorPass {
    private record PendingPart(SubmitNodeStorage submissions, float opacity, Vec3 center) {
    }

    private static final List<PendingPart> pending = new ArrayList<>();

    public static SubmitNodeCollector collector(float opacity, Vec3 center) {
        var submissions = new SubmitNodeStorage();
        pending.add(new PendingPart(submissions, opacity, center));
        return submissions;
    }

    public static void draw(GraphicsResourceAllocator allocator, CameraRenderState camera) {
        if (pending.isEmpty())
            return;

        pending.sort(Comparator.comparingDouble(
            (PendingPart part) -> part.center().distanceToSqr(camera.pos)).reversed());

        try {
            for (PendingPart part : pending) {
                drawPart(allocator, camera, part.submissions(), part.opacity());
            }
        } finally {
            pending.clear();
        }
    }

    public static void drawPart(
        GraphicsResourceAllocator allocator,
        CameraRenderState camera,
        SubmitNodeStorage submissions,
        float opacity
    ) {
        GameRenderer gameRenderer = Minecraft.getInstance().gameRenderer;
        RenderTarget main = gameRenderer.mainRenderTarget();
        var descriptor = new RenderTargetDescriptor(
            main.width, main.height,
            new RenderTargetDescriptor.TextureProperties(null, GpuFormat.RGBA8_UNORM),
            new RenderTargetDescriptor.TextureProperties(null, GpuFormat.D32_FLOAT));

        RenderTarget target = allocator.acquire(descriptor);
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        try {
            modelView.mul(camera.viewRotationMatrix);
            target.copyColorFrom(main);
            target.copyDepthFrom(main);

            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            try (
                FeatureRenderDispatcher.PreparedFrame frame = gameRenderer.featureRenderDispatcher()
                    .prepareFrame(submissions);
                RenderPass pass = encoder.createRenderPass(
                    RenderPassDescriptor.builder(() -> "Industria projector geometry")
                        .withColorAttachment(target.getColorTextureView())
                        .withDepthAttachment(target.getDepthTextureView())
                        .build())) {
                frame.executeSolid(pass);
                frame.executeTranslucent(pass);
            }

            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(
                new Matrix4f(),
                new Vector4f(1, 1, 1, opacity),
                new Vector3f(),
                new Matrix4f());
            try (RenderPass pass = encoder.createRenderPass(
                RenderPassDescriptor.builder(() -> "Industria projector composite")
                    .withColorAttachment(main.getColorTextureView())
                    .build())) {
                pass.setPipeline(RenderSystem.getCompiledPipeline(IndustriaRenderTypes.COMPOSITE));
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("InSampler", target.getColorTextureView(),
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                pass.setUniform("DynamicTransforms", transforms);
                pass.draw(3, 1, 0, 0);
            }
        } finally {
            modelView.popMatrix();
            allocator.release(descriptor, target);
        }
    }
}
