package dev.turtywurty.industria.block;

import dev.turtywurty.industria.block.abstraction.IndustriaBlock;
import dev.turtywurty.industria.client.ClientScreenHooks;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class SteamGeneratorBlock extends IndustriaBlock {
    public SteamGeneratorBlock(Properties properties) {
        super(properties, new BlockProperties()
            .hasHorizontalFacing()
            .hasBlockEntityRenderer()
            .blockEntityProperties(new BlockProperties.BlockBlockEntityProperties<>(ModBlockEntityTypes.STEAM_GENERATOR)
                .shouldTick()));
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
            ClientScreenHooks.openSteamGenerator(level, pos);
        }

        return InteractionResult.SUCCESS;
    }
}
