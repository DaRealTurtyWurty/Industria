package dev.turtywurty.industria.testworld;

import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.blockentity.SteamGeneratorBlockEntity;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.init.ModItems;
import dev.turtywurty.multiblocklib.MultiblockLib;
import dev.turtywurty.multiblocklib.MultiblockPlacement;
import dev.turtywurty.multiblocklib.data.MultiblockDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public final class SteamGeneratorTestWorld {
    private SteamGeneratorTestWorld() {
    }

    public static void place(TestWorldContext context) {
        MultiblockDefinition definition = MultiblockLib.DEFINITION_MANAGER.get(Industria.id("steam_generator"));
        BlockPos controller = definition.controllerPos();
        BlockPos controllerPos = context.origin().offset(controller);
        ServerLevel level = context.overworld();

        if (!(level.getBlockEntity(controllerPos) instanceof SteamGeneratorBlockEntity existing
            && existing.isFormed())) {
            context.constructMultiblockPattern(0, 0, 0, definition);
            level.setBlockAndUpdate(controllerPos, level.getBlockState(controllerPos)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
            MultiblockPlacement.tryForm(level, controllerPos, new ItemStack(ModItems.WRENCH.get()));
        }

        SteamGeneratorBlockEntity generator = context.requireBlockEntity(
            controller.getX(), controller.getY(), controller.getZ(), SteamGeneratorBlockEntity.class);
        if (!generator.isFormed())
            throw new IllegalStateException("Could not form the test-world steam generator at " + controllerPos);

        // Recompute the boiler's existing pipe endpoint now that the inlet is formed.
        BlockPos steamPipe = context.pos(-1, 0, 1);
        context.runPipe(steamPipe, steamPipe, ModBlocks.GAS_PIPE);
        ModBlocks.GAS_PIPE.get().getNetworkManager(level).refreshConnectedBlocks(level, steamPipe);

        if (!level.getBlockState(context.pos(4, 0, 1)).is(ModBlocks.FLUID_TANK.get())) {
            context.setBlock(4, 0, 1, ModBlocks.FLUID_TANK);
        }

        BlockPos waterPipe = context.pos(3, 0, 1);
        context.runPipe(waterPipe, waterPipe, ModBlocks.FLUID_PIPE);
        ModBlocks.FLUID_PIPE.get().getNetworkManager(level).refreshConnectedBlocks(level, waterPipe);

        if (!level.getBlockState(context.pos(1, 3, 1)).is(ModBlocks.BASIC_BATTERY.get())) {
            context.setBlock(1, 3, 1, ModBlocks.BASIC_BATTERY);
        }

        BlockPos cable = context.pos(1, 2, 1);
        context.runPipe(cable, cable, ModBlocks.CABLE);
        ModBlocks.CABLE.get().getNetworkManager(level).refreshConnectedBlocks(level, cable);
    }
}
