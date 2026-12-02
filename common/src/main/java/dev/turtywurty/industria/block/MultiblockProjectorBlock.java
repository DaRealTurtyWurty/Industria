package dev.turtywurty.industria.block;

import dev.turtywurty.industria.block.abstraction.IndustriaBlock;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.network.OpenMultiblockProjectorPayload;
import dev.turtywurty.industria.util.ConstructionBlueprint;
import dev.turtywurty.turtymultiloader.network.NetworkService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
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
        if (player instanceof ServerPlayer serverPlayer) {
            NetworkService.get().sendToPlayer(serverPlayer, new OpenMultiblockProjectorPayload(pos,
                ConstructionBlueprint.availableIds(serverPlayer.level().getServer())));
        }

        return InteractionResult.SUCCESS;
    }
}
