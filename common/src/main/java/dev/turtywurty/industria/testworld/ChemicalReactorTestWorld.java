package dev.turtywurty.industria.testworld;

import dev.turtywurty.gasapi.api.Gas;
import dev.turtywurty.gasapi.api.GasVariant;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.block.GearboxBlock;
import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity;
import dev.turtywurty.industria.blockentity.WindMillBlockEntity;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.init.ModGases;
import dev.turtywurty.industria.init.ModItems;
import dev.turtywurty.industria.multiblock.TransferType;
import dev.turtywurty.industria.util.FluidAmounts;
import dev.turtywurty.multiblocklib.MultiblockLib;
import dev.turtywurty.multiblocklib.MultiblockPlacement;
import dev.turtywurty.multiblocklib.data.MultiblockDefinition;
import dev.turtywurty.turtymultiloader.transfer.resource.ResourceVariant;
import dev.turtywurty.turtymultiloader.transfer.transaction.TransferTransaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import dev.turtywurty.turtymultiloader.transfer.storage.ResourceStorage;

import static dev.turtywurty.industria.testworld.IndustriaTestWorldGenerator.placeConveyor;

public final class ChemicalReactorTestWorld {
    private ChemicalReactorTestWorld() {
    }

    public static void place(TestWorldContext context) {
        MultiblockDefinition definition = MultiblockLib.DEFINITION_MANAGER.get(Industria.id("chemical_reactor"));
        BlockPos controller = definition.controllerPos();
        TestWorldContext station = context.at(controller.getX(), controller.getY(), controller.getZ());
        BlockPos controllerPos = station.origin();
        ServerLevel level = context.overworld();
        if (!(level.getBlockEntity(controllerPos) instanceof ChemicalReactorBlockEntity existing
            && existing.isFormed())) {
            context.constructMultiblockPattern(0, 0, 0, definition);
            MultiblockPlacement.tryForm(level, controllerPos, new ItemStack(ModItems.WRENCH.get()));
            if (!(level.getBlockEntity(controllerPos) instanceof ChemicalReactorBlockEntity reactor)
                || !reactor.isFormed())
                throw new IllegalStateException("Could not form the test-world chemical reactor at " + controllerPos);
        }

        placeItemBelts(station);
        connectProcessPipes(station);
        placeAgitatorDrive(level, controllerPos);
    }

    private static void placeItemBelts(TestWorldContext station) {
        station.fill(-4, -1, 0, -3, -1, 0, Blocks.STONE_BRICKS);
        if (!station.overworld().getBlockState(station.pos(-4, 0, 0)).is(Blocks.CHEST)) {
            station.setBlock(-4, 0, 0, Blocks.CHEST);
            station.configureBlockEntity(-4, 0, 0, ChestBlockEntity.class,
                chest -> chest.setItem(0, new ItemStack(ModItems.SODIUM_HYDROXIDE.get(), 6)));
        }

        placeConveyor(station, -3, 0, 0, ModBlocks.FEEDER_CONVEYOR, Direction.EAST);
        placeConveyor(station, -2, 0, 0, ModBlocks.HATCH_CONVEYOR, Direction.EAST);
        station.setBlock(4, 0, 0, Blocks.CHEST);
        placeConveyor(station, 2, 0, 0, ModBlocks.FEEDER_CONVEYOR, Direction.EAST);
        placeConveyor(station, 3, 0, 0, ModBlocks.HATCH_CONVEYOR, Direction.EAST);
    }

    private static void connectProcessPipes(TestWorldContext station) {
        placeGasLine(station, List.of(station.pos(-2, 1, 2), station.pos(-2, 1, 0)),
            GasVariant.of(ModGases.CARBON_DIOXIDE.holder()), FluidAmounts.BUCKET);

        // Start the shared main with enough steam for the generator's ten-bucket inlet and the three reactor batches.
        placeGasLine(station, List.of(station.pos(-8, -1, 1), station.pos(-8, -1, 3),
            station.pos(-2, -1, 3), station.pos(-2, -1, 0)), GasVariant.of(ModGases.STEAM.holder()),
            16 * FluidAmounts.BUCKET);

        // Product leaves at the rear. Jacket condensate drains below the output belt.
        station.setBlock(1, -1, 3, Blocks.STONE_BRICKS);
        station.setBlock(1, 0, 3, ModBlocks.FLUID_TANK);
        station.runPipe(station.pos(1, 0, 1), station.pos(1, 0, 2));
        station.setBlock(4, -1, 0, ModBlocks.FLUID_TANK);
        station.runPipe(station.pos(2, -1, 0), station.pos(3, -1, 0));
    }

    private static void placeGasLine(
        TestWorldContext station,
        List<BlockPos> path,
        ResourceVariant<Gas> gas,
        long startingAmount
    ) {
        BlockPos inlet = path.getLast();
        boolean newConnection = !station.overworld().getBlockState(inlet).is(ModBlocks.GAS_PIPE.get());
        station.runPipe(path, ModBlocks.GAS_PIPE);
        if (!newConnection)
            return;

        ResourceStorage<ResourceVariant<Gas>> storage = TransferType.GAS.lookup(station.overworld(), inlet, null);
        if (storage == null)
            throw new IllegalStateException("Missing test-world gas line at " + inlet);

        long needed = Math.max(0, startingAmount - storage.amount(0));
        try (TransferTransaction transaction = TransferTransaction.openRoot()) {
            if (storage.insert(gas, needed, transaction) != needed)
                throw new IllegalStateException("Could not charge the test-world gas line at " + inlet);

            transaction.commit();
        }
    }

    private static void placeAgitatorDrive(ServerLevel level, BlockPos controllerPos) {
        // Raise the windmill above the ground so its sails can turn freely.
        Direction front = level.getBlockState(controllerPos).getValue(BlockStateProperties.HORIZONTAL_FACING);
        BlockPos shaft = controllerPos.relative(front);
        BlockPos gearbox = shaft;
        if (!level.getBlockState(gearbox).is(ModBlocks.GEARBOX.get())) {
            level.setBlockAndUpdate(shaft, ModBlocks.MECHANICAL_SHAFT.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, front.getAxis()));
            gearbox = shaft.relative(front);
        }

        level.setBlockAndUpdate(gearbox.below(), Blocks.STONE_BRICKS.defaultBlockState());
        level.setBlockAndUpdate(gearbox, ModBlocks.GEARBOX.get().defaultBlockState()
            .setValue(GearboxBlock.INPUT, Direction.UP).setValue(GearboxBlock.OUTPUT, front.getOpposite()));
        level.setBlockAndUpdate(gearbox.above(), ModBlocks.MECHANICAL_SHAFT.get().defaultBlockState()
            .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        level.setBlockAndUpdate(gearbox.above(2), ModBlocks.GEARBOX.get().defaultBlockState()
            .setValue(GearboxBlock.INPUT, front).setValue(GearboxBlock.OUTPUT, Direction.DOWN));
        BlockPos hub = gearbox.above(2).relative(front);
        if (level.getBlockState(hub).is(ModBlocks.WIND_MILL.get()))
            return;

        level.setBlockAndUpdate(hub, ModBlocks.WIND_MILL.get().defaultBlockState()
            .setValue(BlockStateProperties.HORIZONTAL_FACING, front));
        if (level.getBlockEntity(hub) instanceof WindMillBlockEntity mill) {
            for (int sail = 0; sail < 4; sail++) {
                mill.installSail(new ItemStack(ModItems.WIND_MILL_SAIL.get()));
            }
        }
    }
}
