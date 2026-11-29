package dev.turtywurty.industria.blockentity;

import dev.turtywurty.gasapi.api.Gas;
import dev.turtywurty.gasapi.api.GasVariant;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.blockentity.util.SyncableStorage;
import dev.turtywurty.industria.blockentity.util.energy.EnergySpreader;
import dev.turtywurty.industria.blockentity.util.energy.SyncingEnergyStorage;
import dev.turtywurty.industria.blockentity.util.energy.WrappedEnergyStorage;
import dev.turtywurty.industria.blockentity.util.fluid.OutputFluidStorage;
import dev.turtywurty.industria.blockentity.util.fluid.SyncingFluidStorage;
import dev.turtywurty.industria.blockentity.util.fluid.WrappedFluidStorage;
import dev.turtywurty.industria.blockentity.util.gas.InputGasStorage;
import dev.turtywurty.industria.blockentity.util.gas.SyncingGasStorage;
import dev.turtywurty.industria.blockentity.util.gas.WrappedGasStorage;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.init.ModGases;
import dev.turtywurty.industria.multiblock.TransferType;
import dev.turtywurty.industria.util.FluidAmounts;
import dev.turtywurty.industria.util.ViewUtils;
import dev.turtywurty.multiblocklib.port.PortRegistrar;
import dev.turtywurty.turtymultiloader.transfer.resource.ResourceTypes;
import dev.turtywurty.turtymultiloader.transfer.resource.ResourceVariant;
import dev.turtywurty.turtymultiloader.transfer.resource.UnitResource;
import dev.turtywurty.turtymultiloader.transfer.storage.ResourceStorage;
import dev.turtywurty.turtymultiloader.transfer.storage.SimpleEnergyStorage;
import dev.turtywurty.turtymultiloader.transfer.transaction.TransferTransaction;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.Objects;

public class SteamGeneratorBlockEntity extends IndustriaMultiblockControllerBlockEntity implements EnergySpreader {
    public static final Component TITLE = Component.translatableWithFallback(
        "container." + Industria.MOD_ID + ".steam_generator", "Steam Generator");
    
    private static final long MAX_PROCESSING_BATCH = FluidAmounts.INGOT;
    private static final BlockPos STEAM_INLET = new BlockPos(-1, 0, 0);
    private static final BlockPos WATER_OUTLET = new BlockPos(1, 0, 0);
    private static final BlockPos ENERGY_OUTLET = new BlockPos(0, 1, 0);
    
    private final WrappedGasStorage<SyncingGasStorage> wrappedGasStorage = new WrappedGasStorage<>();
    private final WrappedFluidStorage<SyncingFluidStorage> wrappedFluidStorage = new WrappedFluidStorage<>();
    private final WrappedEnergyStorage wrappedEnergyStorage = new WrappedEnergyStorage();
    
    public SteamGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.STEAM_GENERATOR.get(), ModBlockEntityTypes.STEAM_GENERATOR.get(), pos, state);
        this.wrappedGasStorage.addStorage(new InputGasStorage(this, FluidAmounts.BUCKET * 10, variant -> variant.value() == ModGases.STEAM.get()));
        this.wrappedFluidStorage.addStorage(new OutputFluidStorage(this, FluidAmounts.BUCKET * 10));
        this.wrappedEnergyStorage.addStorage(new SyncingEnergyStorage(this, 10_000, 0, 1_000));
    }
    
    @Override
    public void onTick() {
        if(this.level == null || this.level.isClientSide())
            return;
        
        SyncingGasStorage gasStorage = this.wrappedGasStorage.getStorage(null);
        if(gasStorage.getResource().isBlank() || gasStorage.amount() <= 0)
            return;
        
        SyncingFluidStorage fluidStorage = this.wrappedFluidStorage.getStorage(null);
        if(fluidStorage.amount() >= fluidStorage.getCapacity() || 
            (!fluidStorage.getResource().isBlank() 
                && !Objects.equals(fluidStorage.getResource().value(), Fluids.WATER)))
            return;
        
        SimpleEnergyStorage energyStorage = (SimpleEnergyStorage) this.wrappedEnergyStorage.getStorage(null);
        if(energyStorage.amount() >= energyStorage.getCapacity())
            return;
        
        long toInsert = MAX_PROCESSING_BATCH;
        try(TransferTransaction transaction = TransferTransaction.openRoot()) {
            toInsert = Math.min(toInsert, gasStorage.extractInternal(GasVariant.of(ModGases.STEAM.holder()), toInsert, transaction));
            toInsert = Math.min(toInsert, fluidStorage.insertInternal(ResourceTypes.FLUID.of(Fluids.WATER.builtInRegistryHolder()), toInsert, transaction));
            toInsert = Math.min(toInsert, energyStorage.insertInternal(toInsert, transaction));
        }
        
        if(toInsert <= 0)
            return;
        
        try(TransferTransaction transaction = TransferTransaction.openRoot()) {
            gasStorage.extractInternal(GasVariant.of(ModGases.STEAM.holder()), toInsert, transaction);
            fluidStorage.insertInternal(ResourceTypes.FLUID.of(Fluids.WATER.builtInRegistryHolder()), toInsert, transaction);
            energyStorage.insertInternal(toInsert, transaction);
            transaction.commit();
        }
    }
    
    @Override
    public void endTick() {
        spread(this.level, this.worldPosition, (SimpleEnergyStorage) this.wrappedEnergyStorage.getStorage(null));
        super.endTick();
    }
    
    @Override
    protected void saveAdditional(ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        ViewUtils.putChild(valueOutput, "GasStorage", this.wrappedGasStorage);
        ViewUtils.putChild(valueOutput, "FluidStorage", this.wrappedFluidStorage);
        ViewUtils.putChild(valueOutput, "EnergyStorage", this.wrappedEnergyStorage);
    }
    
    @Override
    protected void loadAdditional(ValueInput valueInput) {
        super.loadAdditional(valueInput);
        ViewUtils.readChild(valueInput, "GasStorage", this.wrappedGasStorage);
        ViewUtils.readChild(valueInput, "FluidStorage", this.wrappedFluidStorage);
        ViewUtils.readChild(valueInput, "EnergyStorage", this.wrappedEnergyStorage);
    }
    
    @Override
    public List<SyncableStorage> getSyncableStorages() {
        SyncingGasStorage inputGasStorage = this.wrappedGasStorage.getStorage(null);
        SyncingFluidStorage outputFluidStorage = this.wrappedFluidStorage.getStorage(null);
        SyncingEnergyStorage energyStorage = (SyncingEnergyStorage) this.wrappedEnergyStorage.getStorage(null);
        return List.of(inputGasStorage, outputFluidStorage, energyStorage);
    }
    
    public ResourceStorage<ResourceVariant<UnitResource>> getEnergyProvider(Direction direction) {
        return this.wrappedEnergyStorage.getStorage(direction);
    }
    
    public ResourceStorage<ResourceVariant<Gas>> getGasProvider(Direction direction) {
        return this.wrappedGasStorage.getStorage(direction);
    }
    
    public ResourceStorage<ResourceVariant<Fluid>> getFluidProvider(Direction direction) {
        return this.wrappedFluidStorage.getStorage(direction);
    }
    
    @Override
    protected void definePorts(PortRegistrar portRegistrar) {
        super.definePorts(portRegistrar);
        portRegistrar.input(TransferType.GAS, () -> this.wrappedGasStorage.getStorage(null))
            .atSides(STEAM_INLET, Direction.WEST);
        portRegistrar.output(TransferType.FLUID, () -> this.wrappedFluidStorage.getStorage(null))
            .atSides(WATER_OUTLET, Direction.EAST);
        portRegistrar.output(TransferType.ENERGY, () -> this.wrappedEnergyStorage.getStorage(null))
            .atSides(ENERGY_OUTLET, Direction.UP);
    }

    public SyncingGasStorage getGasStorage() {
        return this.wrappedGasStorage.getStorage(null);
    }

    public SyncingFluidStorage getFluidStorage() {
        return this.wrappedFluidStorage.getStorage(null);
    }

    public SimpleEnergyStorage getEnergyStorage() {
        return (SimpleEnergyStorage) this.wrappedEnergyStorage.getStorage(null);
    }
}
