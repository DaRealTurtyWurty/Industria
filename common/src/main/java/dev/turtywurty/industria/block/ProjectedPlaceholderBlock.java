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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public class ProjectedPlaceholderBlock extends IndustriaBlock {
    public ProjectedPlaceholderBlock(Properties settings) {
        super(settings, new BlockProperties()
                .hasBlockEntityRenderer()
                .blockEntityProperties(new BlockProperties.BlockBlockEntityProperties<>(ModBlockEntityTypes.PROJECTED_PLACEHOLDER)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        if (world.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity blockEntity) {
            List<MultiblockProjectorBlockEntity.MultiblockPart> parts = blockEntity.getMultiblockParts();
            if (!parts.isEmpty())
                return parts.stream()
                        .map(MultiblockProjectorBlockEntity.MultiblockPart::getBounds)
                        .map(Shapes::create)
                        .reduce(Shapes::or)
                        .orElse(super.getShape(state, world, pos, context));
        }

        return super.getShape(state, world, pos, context);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (level.isClientSide())
            return InteractionResult.PASS;

        if (level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity blockEntity) {
            List<MultiblockProjectorBlockEntity.MultiblockPart> parts = blockEntity.getMultiblockParts().stream()
                    .filter(part -> !part.isFilled())
                    .toList();
            if (!parts.isEmpty())
                return InteractionResult.PASS;

            if (level.getBlockEntity(blockEntity.getProjectorPos()) instanceof MultiblockProjectorBlockEntity projector)
                return projector.handleInteraction(parts, player, hand, hitResult);
        }

        return InteractionResult.PASS;
    }
}
