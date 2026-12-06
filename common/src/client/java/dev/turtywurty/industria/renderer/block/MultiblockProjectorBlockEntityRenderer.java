package dev.turtywurty.industria.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.mixin.ModelPartAccessor;
import dev.turtywurty.industria.renderer.projector.MachinePreviewRenderer;
import dev.turtywurty.industria.renderer.projector.ProjectorPass;
import dev.turtywurty.industria.state.IndustriaBlockEntityRenderState;
import dev.turtywurty.industria.util.IndustriaIngredient;
import dev.turtywurty.industria.util.OrientedBox;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.joml.Vector3f;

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

        BlockPos origin = blockEntity.getProjectionOrigin();
        state.previewType = BuiltInRegistries.BLOCK_ENTITY_TYPE.getValue(blockEntity.getPreviewControllerId());
        state.offset = Vec3.atLowerCornerOf(origin.subtract(state.blockPos));

        var spriteRandom = RandomSource.create(0);
        var itemState = new ItemStackRenderState();
        long iconFrame = level.getGameTime() / 20;
        for (MultiblockProjectorBlockEntity.MultiblockPart part : blockEntity.getMultiblockParts()) {
            List<OrientedBox> boxes = blockEntity.getProjectedBoxes(part);
            if (boxes.isEmpty())
                continue;

            AABB bounds = blockEntity.getWorldBounds(part).move(-origin.getX(), -origin.getY(), -origin.getZ());

            int color = CommonColors.WHITE;

            List<IngredientProgress> progress = new ArrayList<>(part.getIngredients().size());
            List<Float> progressPercentages = new ArrayList<>(part.getIngredients().size());
            for (int i = 0; i < part.getIngredients().size(); i++) {
                IndustriaIngredient ingredient = part.getIngredients().get(i);
                int required = ingredient.stackData().count();
                int deposited = part.getConsumedIngredients().get(i).getCount();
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
                progressPercentages.add(deposited == 0 ? 0 : (float) deposited / required);
            }

            float progressPercent = progressPercentages.isEmpty()
                ? 1.0f
                : progressPercentages.stream().reduce(0f, Float::sum) / progressPercentages.size();

            state.parts.add(new ProjectedPart(
                List.copyOf(part.getDefinition().parts()),
                boxes,
                bounds,
                color,
                progress,
                part.isFilled(),
                progressPercent));
        }
    }

    @Override
    protected void setupBlockEntityTransformations(PoseStack matrices, MultiblockProjectorState state) {
        matrices.pushPose();
        matrices.translate(state.offset.x, state.offset.y, state.offset.z);
    }

    @Override
    public AABB getRenderBoundingBox(MultiblockProjectorBlockEntity projector) {
        var bounds = new AABB(projector.getBlockPos());
        if (projector.isProjecting()) {
            for (MultiblockProjectorBlockEntity.MultiblockPart part : projector.getMultiblockParts()) {
                bounds = bounds.minmax(projector.getWorldBounds(part));
            }
        }

        return bounds;
    }

    @Override
    public boolean shouldRender(MultiblockProjectorBlockEntity projector, Vec3 cameraPos) {
        double distance = getViewDistance();
        return getRenderBoundingBox(projector).distanceToSqr(cameraPos) < distance * distance;
    }

    @Override
    protected void onRender(
        MultiblockProjectorState state,
        PoseStack matrices,
        SubmitNodeCollector queue,
        int light,
        int overlay
    ) {
        if (state.parts.isEmpty())
            return;

        var lookup = new BlockEntityRenderState();
        lookup.blockEntityType = state.previewType;
        BlockEntityRenderer<?, ?> renderer = state.previewType == null
            ? null
            : context.blockEntityRenderDispatcher().getRenderer(lookup);
        if (!(renderer instanceof MachinePreviewRenderer<?> preview)) {
            for (ProjectedPart part : state.parts) {
                int color = part.isFilled() ? 0xFFA6F19B : part.color();
                queue.submitCustomGeometry(matrices, RenderTypes.lines(),
                    (pose, vertices) -> part.boxes().forEach(box -> drawBox(pose, vertices, box, color)));
            }

            return;
        }

        Direction facing = state.blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        float yaw = (float) Math.atan2(facing.getStepX(), facing.getStepZ());

        matrices.pushPose();
        matrices.translate(0.5, 1.5, 0.5);
        matrices.rotate(Axis.YP.rotation(yaw));
        matrices.scale(-1, -1, 1);
        Vec3 origin = Vec3.atLowerCornerOf(state.blockPos).add(state.offset);
        for (ProjectedPart part : state.parts) {
            Map<String, Integer> colors = new HashMap<>();
            for (String name : part.modelPartNames()) {
                colors.put(name, part.color());
            }

            SubmitNodeCollector destination = part.isFilled()
                ? queue
                : ProjectorPass.collector(part.opacity(), origin.add(part.bounds().getCenter()));
            submitPreview(preview, matrices, destination, colors, light, overlay);
        }

        matrices.popPose();
    }

    private static void drawBox(PoseStack.Pose pose, VertexConsumer vertices, OrientedBox box, int color) {
        Vec3[] corners = new Vec3[8];
        for (int i = 0; i < corners.length; i++) {
            corners[i] = box.corner(i);
        }

        // Each bit in the corner index selects a side along one of the box's axes.

        for (int i = 0; i < corners.length; i++) {
            for (int axis = 1; axis <= 4; axis <<= 1) {
                if ((i & axis) != 0)
                    continue;

                Vec3 start = corners[i];
                Vec3 end = corners[i | axis];
                Vector3f normal = end.subtract(start).normalize().toVector3f();
                vertices.addVertex(pose, start.toVector3f()).setColor(color).setNormal(pose, normal).setLineWidth(2);
                vertices.addVertex(pose, end.toVector3f()).setColor(color).setNormal(pose, normal).setLineWidth(2);
            }
        }
    }

    private static <S extends BlockEntityRenderState> void submitPreview(
        MachinePreviewRenderer<S> preview,
        PoseStack poses,
        SubmitNodeCollector queue,
        Map<String, Integer> partColors,
        int light,
        int overlay
    ) {
        S idle = preview.createPreviewState();

        preview.submitStructure(idle, poses,
            (model, passPoses, renderType) -> queue.submitCustomGeometry(passPoses, renderType, (pose, vertices) -> {
                var drawPoses = new PoseStack();
                drawPoses.last().set(pose);
                model.setupAnim(idle);
                drawSelected("", model.root(), drawPoses, vertices, partColors, light, overlay);
            }));
    }

    private static void drawSelected(
        String name,
        ModelPart part,
        PoseStack poses,
        VertexConsumer vertices,
        Map<String, Integer> partColors,
        int light,
        int overlay
    ) {
        if (!part.visible)
            return;

        Integer color = partColors.get(name);
        if (color != null) {
            part.render(poses, vertices, light, overlay, color);
            return;
        }

        poses.pushPose();
        part.translateAndRotate(poses);
        Map<String, ModelPart> children = ((ModelPartAccessor) (Object) part).industria$getChildren();
        for (Map.Entry<String, ModelPart> child : children.entrySet()) {
            drawSelected(child.getKey(), child.getValue(), poses, vertices, partColors, light, overlay);
        }

        poses.popPose();
    }

    @Override
    public void submit(
        MultiblockProjectorState state,
        PoseStack matrices,
        SubmitNodeCollector queue,
        CameraRenderState camera
    ) {
        super.submit(state, matrices, queue, camera);
        matrices.pushPose();
        matrices.translate(state.offset.x, state.offset.y, state.offset.z);
        for (ProjectedPart part : state.parts) {
            if (!part.isFilled() && !part.progress().isEmpty()) {
                submitBillboard(part, matrices, queue, camera);
            }
        }

        matrices.popPose();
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

    private record ProjectedPart(
        List<String> modelPartNames,
        List<OrientedBox> boxes,
        AABB bounds,
        int color,
        List<IngredientProgress> progress,
        boolean isFilled,
        float progressPercent
    ) {
        public float opacity() {
            return isFilled ? 1.0f : 0.4f + 0.6f * Math.clamp(progressPercent, 0.0f, 1.0f);
        }
    }

    private record IngredientProgress(@Nullable TextureAtlasSprite icon, FormattedCharSequence count, int color) {
    }

    public static class MultiblockProjectorState extends IndustriaBlockEntityRenderState {
        private final List<ProjectedPart> parts = new ArrayList<>();
        private @Nullable BlockEntityType<?> previewType;
        private Vec3 offset = Vec3.ZERO;

        public MultiblockProjectorState() {
            super(0);
        }
    }
}
