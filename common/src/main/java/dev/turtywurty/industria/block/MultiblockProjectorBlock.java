package dev.turtywurty.industria.block;

import dev.turtywurty.industria.block.abstraction.IndustriaBlock;
import dev.turtywurty.industria.client.ClientScreenHooks;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class MultiblockProjectorBlock extends IndustriaBlock {
    public MultiblockProjectorBlock(Properties properties) {
        super(properties, new BlockProperties()
            .hasBlockEntityRenderer()
            .hasHorizontalFacing()
            .blockEntityProperties(
                new BlockProperties.BlockBlockEntityProperties<>(ModBlockEntityTypes.MULTIBLOCK_PROJECTOR)));
    }

    @Override
    protected InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        Player player,
        BlockHitResult hit
    ) {
        if (level.isClientSide()) {
            ClientScreenHooks.openMultiblockProjector(level, pos);
        }

        return InteractionResult.SUCCESS;
    }
}
