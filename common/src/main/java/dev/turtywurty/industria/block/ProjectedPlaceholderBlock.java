package dev.turtywurty.industria.block;

import dev.turtywurty.industria.block.abstraction.IndustriaBlock;
import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.blockentity.ProjectedPlaceholderBlockEntity;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ProjectedPlaceholderBlock extends IndustriaBlock {
    public ProjectedPlaceholderBlock(Properties settings) {
        super(settings, new BlockProperties()
                .hasBlockEntityRenderer()
                .blockEntityProperties(new BlockProperties.BlockBlockEntityProperties<>(ModBlockEntityTypes.PROJECTED_PLACEHOLDER)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        if (!(world.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity blockEntity))
            return Shapes.empty();

        MultiblockProjectorBlockEntity projector = blockEntity.getProjector();
        if (projector == null)
            return Shapes.empty();

        var cell = new AABB(pos);
        return projector.getMultiblockParts(pos).stream()
                .filter(part -> !part.isFilled())
                .map(part -> projector.getWorldBounds(part).intersect(cell).move(-pos.getX(), -pos.getY(), -pos.getZ()))
                .map(Shapes::create)
                .reduce(Shapes.empty(), Shapes::or);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity blockEntity))
            return InteractionResult.PASS;

        MultiblockProjectorBlockEntity projector = blockEntity.getProjector();
        if (projector == null)
            return InteractionResult.PASS;

        if (!level.isClientSide()) {
            HitResult serverHit = player.pick(player.blockInteractionRange(), 1.0F, false);
            if (!(serverHit instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK
                    || !blockHit.getBlockPos().equals(pos))
                return InteractionResult.FAIL;

            hitResult = blockHit;
        }

        return projector.handleInteraction(player, hand, hitResult);
    }
}
