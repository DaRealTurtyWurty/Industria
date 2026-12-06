package dev.turtywurty.industria.menu;

import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.init.ModMenuTypes;
import dev.turtywurty.industria.menu.base.IndustriaScreenHandler;
import dev.turtywurty.industria.menu.slot.OutputSlot;
import dev.turtywurty.industria.network.BlockPosPayload;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;

import java.util.Objects;

public class ChemicalReactorMenu extends IndustriaScreenHandler<ChemicalReactorBlockEntity, BlockPosPayload> {
    public enum Reading {
        PHASE,
        PROGRESS,
        TEMPERATURE,
        TARGET,
        RPM,
        ENABLED,
        MANUAL
    }

    public enum Control {
        POWER,
        TEMPERATURE_MODE,
        COOLER,
        WARMER
    }

    private static final Reading[] READINGS = Reading.values();
    private static final Control[] CONTROLS = Control.values();

    public ChemicalReactorMenu(int id, Inventory inventory, BlockPosPayload payload) {
        super(ModMenuTypes.CHEMICAL_REACTOR.get(), READINGS.length, id, inventory, payload,
            ChemicalReactorBlockEntity.class);
    }

    public ChemicalReactorMenu(int id, Inventory inventory, ChemicalReactorBlockEntity reactor) {
        super(ModMenuTypes.CHEMICAL_REACTOR.get(), id, inventory, reactor, reactor.getWrappedContainerStorage(),
            new ContainerData() {
                @Override
                public int get(int index) {
                    return reactor.getMenuReading(READINGS[index]);
                }

                @Override
                public void set(int index, int value) {
                }

                @Override
                public int getCount() {
                    return READINGS.length;
                }
            });
    }

    @Override
    protected int getInventorySize() {
        return this.blockEntity.getStorageHolder().inputInventory().getContainerSize()
            + this.blockEntity.getStorageHolder().outputInventory().getContainerSize();
    }

    @Override
    protected void addBlockEntitySlots(Inventory inventory) {
        SimpleContainer inputs = Objects.requireNonNull(this.wrappedContainerStorage.getInventory(Direction.UP));
        SimpleContainer outputs = Objects.requireNonNull(this.wrappedContainerStorage.getInventory(Direction.DOWN));
        for (int i = 0; i < inputs.getContainerSize(); i++) {
            addSlot(new Slot(inputs, i, 10 + 18 * i, 38));
        }

        for (int i = 0; i < outputs.getContainerSize(); i++) {
            addSlot(new OutputSlot(outputs, i, 127 + 18 * i, 38));
        }
    }

    @Override
    protected int getPlayerInventoryX() {
        return 26;
    }

    @Override
    protected int getPlayerInventoryY() {
        return 141;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.context, player, ModBlocks.CHEMICAL_REACTOR.get());
    }

    public int reading(Reading reading) {
        return this.propertyDelegate.get(reading.ordinal());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return id >= 0 && id < CONTROLS.length && stillValid(player) && this.blockEntity.applyControl(CONTROLS[id]);
    }
}
