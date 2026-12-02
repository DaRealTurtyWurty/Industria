package dev.turtywurty.industria.block;

import dev.turtywurty.industria.block.abstraction.IndustriaBlock;
import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.blockentity.ProjectedPlaceholderBlockEntity;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ProjectedPlaceholderBlock extends IndustriaBlock {
    public ProjectedPlaceholderBlock(Properties settings) {
        super(settings, new BlockProperties()
            .hasBlockEntityRenderer()
            .blockEntityProperties(
                new BlockProperties.BlockBlockEntityProperties<>(ModBlockEntityTypes.PROJECTED_PLACEHOLDER)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return false;
    }

    public static HitResult pick(Entity viewer, float partialTick, double reach, HitResult vanillaHit) {
        Vec3 from = viewer.getEyePosition(partialTick);
        boolean obstructed = vanillaHit.getType() != HitResult.Type.MISS;
        double distance = obstructed ? Math.min(reach, from.distanceTo(vanillaHit.getLocation())) : reach;
        Vec3 to = from.add(viewer.getViewVector(partialTick).scale(distance));
        return BlockGetter.traverseBlocks(from, to, viewer.level(), (level, pos) -> {
            if (!(level.getBlockState(pos).getBlock() instanceof ProjectedPlaceholderBlock)
                || !(level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity placeholder))
                return null;

            MultiblockProjectorBlockEntity projector = placeholder.getProjector();
            if (projector == null)
                return null;

            MultiblockProjectorBlockEntity.PartHit hit = projector.clipPlaceholder(pos, from, to);
            if (hit != null && obstructed
                && from.distanceToSqr(hit.getLocation()) >= from.distanceToSqr(vanillaHit.getLocation()))
                return null;

            return hit;
        }, _ -> vanillaHit);
    }

    @Override
    protected InteractionResult useItemOn(
        ItemStack itemStack,
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        InteractionHand hand,
        BlockHitResult hitResult
    ) {
        if (!(level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity blockEntity))
            return InteractionResult.PASS;

        MultiblockProjectorBlockEntity projector = blockEntity.getProjector();
        if (projector == null)
            return InteractionResult.PASS;

        return projector.handleInteraction(player, hand, hitResult);
    }
}
