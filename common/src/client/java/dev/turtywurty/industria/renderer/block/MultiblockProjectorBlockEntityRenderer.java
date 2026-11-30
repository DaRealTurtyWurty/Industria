package dev.turtywurty.industria.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.blockentity.ProjectedPlaceholderBlockEntity;
import dev.turtywurty.industria.state.IndustriaBlockEntityRenderState;
import dev.turtywurty.industria.util.IndustriaIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.CommonColors;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.HolderSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class MultiblockProjectorBlockEntityRenderer extends
    IndustriaBlockEntityRenderer<MultiblockProjectorBlockEntity, MultiblockProjectorBlockEntityRenderer.MultiblockProjectorState> {
    private static final float BILLBOARD_SCALE = 0.0125F;
    private static final float ROW_HEIGHT = 16.0F;
    private static final float ICON_SIZE = 14.0F;
    private static final float TEXT_OFFSET = ICON_SIZE + 3.0F;
    private static final float PADDING = 3.0F;

    public MultiblockProjectorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public MultiblockProjectorState createRenderState() {
        return new MultiblockProjectorState();
    }

    @Override
    public void extractRenderState(
        MultiblockProjectorBlockEntity blockEntity,
        MultiblockProjectorState state,
        float tickProgress,
        Vec3 cameraPos,
        ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay
    ) {
        super.extractRenderState(blockEntity, state, tickProgress, cameraPos, crumblingOverlay);
        state.parts.clear();
        Level level = blockEntity.getLevel();
        if (!blockEntity.isProjecting() || level == null)
            return;

        MultiblockProjectorBlockEntity.MultiblockPart targetedPart = null;
        if (Minecraft.getInstance().hitResult instanceof BlockHitResult hit
            && level.getBlockEntity(hit.getBlockPos()) instanceof ProjectedPlaceholderBlockEntity placeholder
            && placeholder.getProjector() == blockEntity) {
            targetedPart = blockEntity.getTargetedPart(hit);
        }

        var random = new Random(state.blockPos.asLong());
        var spriteRandom = RandomSource.create(0);
        var itemState = new ItemStackRenderState();
        long iconFrame = level.getGameTime() / 20;
        for (MultiblockProjectorBlockEntity.MultiblockPart part : blockEntity.getMultiblockParts()) {
            AABB bounds = part.getBounds().move(blockEntity.getOffsetX(), blockEntity.getOffsetY(),
                blockEntity.getOffsetZ());
            int color = ARGB.color(255, random.nextInt(255), random.nextInt(255), random.nextInt(255));
            if (part.isFilled()) {
                color = 0xFF00FF00;
            } else if (part == targetedPart) {
                color = ARGB.scaleRGB(color, 1.5f);
            }

            List<IngredientProgress> progress = new ArrayList<>(part.getIngredients().size());
            for (int i = 0; i < part.getIngredients().size(); i++) {
                IndustriaIngredient ingredient = part.getIngredients().get(i);
                int required = ingredient.stackData().count();
                int deposited = part.getConsumedIngredients().get(i);
                FormattedCharSequence count = Component.literal(deposited + "/" + required).getVisualOrderText();
                int countColor = deposited >= required ? 0xFFA6F19B : CommonColors.WHITE;

                TextureAtlasSprite icon = null;
                HolderSet<Item> items = ingredient.entries();
                if (items.size() > 0) {
                    var stack = new ItemStack(items.get(Math.floorMod(iconFrame, items.size())), 1,
                        ingredient.stackData().components());
                    getItemModelManager().updateForTopItem(itemState, stack, ItemDisplayContext.GUI, level, null, 0);
                    spriteRandom.setSeed(0);
                    Material.Baked material = itemState.pickParticleMaterial(spriteRandom);
                    if (material != null) {
                        icon = material.sprite();
                    }
                }

                progress.add(new IngredientProgress(icon, count, countColor));
            }

            state.parts.add(new ProjectedPart(bounds, color, progress));
        }
    }

    @Override
    protected void onRender(
        MultiblockProjectorState state,
        PoseStack matrices,
        SubmitNodeCollector queue,
        int light,
        int overlay
    ) {
        for (ProjectedPart part : state.parts) {
            Gizmos.cuboid(part.bounds().move(state.blockPos), GizmoStyle.stroke(part.color()));
        }
    }

    @Override
    public void submit(
        MultiblockProjectorState state,
        PoseStack matrices,
        SubmitNodeCollector queue,
        CameraRenderState camera
    ) {
        super.submit(state, matrices, queue, camera);
        for (ProjectedPart part : state.parts) {
            if (!part.progress().isEmpty()) {
                submitBillboard(part, matrices, queue, camera);
            }
        }
    }

    private void submitBillboard(
        ProjectedPart part,
        PoseStack matrices,
        SubmitNodeCollector queue,
        CameraRenderState camera
    ) {
        Font font = this.context.font();
        int countWidth = 0;
        for (IngredientProgress row : part.progress()) {
            countWidth = Math.max(countWidth, font.width(row.count()));
        }

        float width = PADDING * 2 + TEXT_OFFSET + countWidth;
        float height = PADDING * 2 + ROW_HEIGHT * part.progress().size();
        float contentX = -width / 2 + PADDING;
        Vec3 center = part.bounds().getCenter();
        matrices.pushPose();
        matrices.translate(center.x, part.bounds().maxY + 0.08, center.z);
        matrices.rotate(camera.orientation);
        matrices.scale(BILLBOARD_SCALE, BILLBOARD_SCALE, BILLBOARD_SCALE);

        matrices.pushPose();
        matrices.translate(0, 0, -1);
        matrices.scale(1, -1, 1);
        queue.submitTextBackground(matrices, -width / 2, -height, width / 2, 0, 0xD0181D26,
            Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT);
        matrices.popPose();

        for (int i = 0; i < part.progress().size(); i++) {
            IngredientProgress row = part.progress().get(i);
            float rowCenter = height - PADDING - ROW_HEIGHT * (i + 0.5F);
            if (row.icon() != null) {
                submitIcon(row.icon(), matrices, queue, contentX, rowCenter - ICON_SIZE / 2);
            }

            matrices.pushPose();
            matrices.scale(1, -1, 1);
            queue.submitText(matrices, contentX + TEXT_OFFSET, -rowCenter - font.lineHeight / 2.0F,
                row.count(), false, Font.DisplayMode.NORMAL, LightCoordsUtil.FULL_BRIGHT, row.color(), 0, 0);
            matrices.popPose();
        }

        matrices.popPose();
    }

    private static void submitIcon(
        TextureAtlasSprite sprite,
        PoseStack matrices,
        SubmitNodeCollector queue,
        float left,
        float bottom
    ) {
        float right = left + ICON_SIZE;
        float top = bottom + ICON_SIZE;
        queue.submitCustomGeometry(matrices, RenderTypes.entityCutout(sprite.atlasLocation()), (pose, vertices) -> {
            addIconVertex(vertices, pose, left, bottom, sprite.getU0(), sprite.getV1());
            addIconVertex(vertices, pose, right, bottom, sprite.getU1(), sprite.getV1());
            addIconVertex(vertices, pose, right, top, sprite.getU1(), sprite.getV0());
            addIconVertex(vertices, pose, left, top, sprite.getU0(), sprite.getV0());
        });
    }

    private static void addIconVertex(
        VertexConsumer vertices,
        PoseStack.Pose pose,
        float x,
        float y,
        float u,
        float v
    ) {
        vertices.addVertex(pose, x, y, 0)
            .setColor(CommonColors.WHITE)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightCoordsUtil.FULL_BRIGHT)
            .setNormal(pose, 0, 0, 1);
    }

    private record ProjectedPart(AABB bounds, int color, List<IngredientProgress> progress) {
    }

    private record IngredientProgress(@Nullable TextureAtlasSprite icon, FormattedCharSequence count, int color) {
    }

    public static class MultiblockProjectorState extends IndustriaBlockEntityRenderState {
        private final List<ProjectedPart> parts = new ArrayList<>();

        public MultiblockProjectorState() {
            super(0);
        }
    }
}
