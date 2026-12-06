package dev.turtywurty.industria.screen;

import dev.turtywurty.industria.blockentity.ChemicalReactorBlockEntity;
import dev.turtywurty.industria.blockentity.util.fluid.SyncingFluidStorage;
import dev.turtywurty.industria.blockentity.util.gas.SyncingGasStorage;
import dev.turtywurty.industria.blockentity.util.slurry.SyncingSlurryStorage;
import dev.turtywurty.industria.menu.ChemicalReactorMenu;
import dev.turtywurty.industria.menu.ChemicalReactorMenu.Control;
import dev.turtywurty.industria.menu.ChemicalReactorMenu.Reading;
import dev.turtywurty.industria.screen.widget.EnergyWidget;
import dev.turtywurty.industria.screen.widget.FluidWidget;
import dev.turtywurty.industria.screen.widget.GasWidget;
import dev.turtywurty.industria.screen.widget.SlurryWidget;
import dev.turtywurty.industria.screen.widget.util.Orientation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

public class ChemicalReactorScreen extends AbstractContainerScreen<ChemicalReactorMenu> {
    private static final String PREFIX = "container.industria.chemical_reactor.";
    private static final Identifier PANEL = Identifier.withDefaultNamespace("popup/background");
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
    private static final int TEXT = 0xFFE4E8E6;
    private static final int GAUGE_Y = 60, GAUGE_W = 10, GAUGE_H = 20;
    private static final int[] BANK_X = {10, 122};

    private static final String[] GAUGE_LABELS = {"fluid_1", "fluid_2", "gas_1", "gas_2", "slurry"};

    private static final ChemicalReactorBlockEntity.ReactionPhase[] PHASES = ChemicalReactorBlockEntity.ReactionPhase
        .values();
    private Button power, mode, cooler, warmer;

    public ChemicalReactorScreen(ChemicalReactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 212, 224);
        this.inventoryLabelX = 26;
        this.inventoryLabelY = 129;
    }

    @Override
    protected void init() {
        super.init();
        ChemicalReactorBlockEntity.StorageHolder tanks = this.menu.getBlockEntity().getStorageHolder();
        addTankBank(BANK_X[0], tanks.inputFluidStorage1(), tanks.inputFluidStorage2(), tanks.inputGasStorage1(),
            tanks.inputGasStorage2(), tanks.inputSlurryStorage());
        addTankBank(BANK_X[1], tanks.outputFluidStorage1(), tanks.outputFluidStorage2(), tanks.outputGasStorage1(),
            tanks.outputGasStorage2(), tanks.outputSlurryStorage());
        addGasGauge(BANK_X[0] + 70, tanks.steamInputGasStorage());
        addFluidGauge(BANK_X[1] + 70, tanks.condensateOutputFluidStorage());
        addRenderableOnly(new EnergyWidget.Builder(tanks.energyStorage())
            .bounds(this.leftPos + 10, this.topPos + 121, 192, 4).orientation(Orientation.HORIZONTAL).build());
        this.power = control(10, 56, Control.POWER, Component.empty());
        this.mode = control(70, 80, Control.TEMPERATURE_MODE, Component.empty());
        this.cooler = control(154, 22, Control.COOLER, Component.literal("−"));
        this.warmer = control(180, 22, Control.WARMER, Component.literal("+"));
        updateControls();
    }

    private void addTankBank(
        int x,
        SyncingFluidStorage fluid1,
        SyncingFluidStorage fluid2,
        SyncingGasStorage gas1,
        SyncingGasStorage gas2,
        SyncingSlurryStorage slurry
    ) {
        addFluidGauge(x, fluid1);
        addFluidGauge(x + 14, fluid2);
        addGasGauge(x + 28, gas1);
        addGasGauge(x + 42, gas2);
        addRenderableOnly(new SlurryWidget.Builder(slurry)
            .bounds(this.leftPos + x + 56, this.topPos + GAUGE_Y, GAUGE_W, GAUGE_H)
            .posSupplier(this.menu.getBlockEntity()::getBlockPos).build());
    }

    private void addFluidGauge(int x, SyncingFluidStorage tank) {
        addRenderableOnly(new FluidWidget.Builder(tank)
            .bounds(this.leftPos + x, this.topPos + GAUGE_Y, GAUGE_W, GAUGE_H)
            .posSupplier(this.menu.getBlockEntity()::getBlockPos).build());
    }

    private void addGasGauge(int x, SyncingGasStorage tank) {
        addRenderableOnly(new GasWidget.Builder(tank)
            .bounds(this.leftPos + x, this.topPos + GAUGE_Y, GAUGE_W, GAUGE_H)
            .posSupplier(this.menu.getBlockEntity()::getBlockPos).build());
    }

    private Button control(int x, int width, Control action, Component label) {
        return addRenderableWidget(Button.builder(label, _ -> {
            if (this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, action.ordinal());
            }
        }).bounds(this.leftPos + x, this.topPos + 101, width, 16).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateControls();
    }

    private void updateControls() {
        boolean manual = this.menu.reading(Reading.MANUAL) != 0;
        this.power.setMessage(
            Component.translatable(PREFIX + (this.menu.reading(Reading.ENABLED) != 0 ? "pause" : "resume")));
        this.mode.setMessage(Component.translatable(PREFIX + (manual ? "manual" : "automatic")));
        this.cooler.active = manual;
        this.warmer.active = manual;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int x = this.leftPos, y = this.topPos;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, x, y, this.imageWidth, this.imageHeight);
        for (Slot slot : this.menu.slots) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        for (int bank : BANK_X) {
            for (int i = 0; i < 6; i++) {
                int left = x + bank + 14 * i;
                graphics.fill(left - 1, y + GAUGE_Y - 1, left + GAUGE_W + 1, y + GAUGE_Y + GAUGE_H + 1, 0xFF73787B);
                graphics.fill(left, y + GAUGE_Y, left + GAUGE_W, y + GAUGE_Y + GAUGE_H, 0xFF313637);
                if (mouseX >= left && mouseX < left + GAUGE_W && mouseY >= y + GAUGE_Y
                    && mouseY < y + GAUGE_Y + GAUGE_H) {
                    String role = i < GAUGE_LABELS.length
                        ? GAUGE_LABELS[i]
                        : bank == BANK_X[0] ? "steam" : "condensate";
                    graphics.setTooltipForNextFrame(this.font, Component.translatable(PREFIX + role), mouseX, mouseY);
                }
            }
        }

        graphics.fill(x + 72, y + 47, x + 114, y + 51, 0xFF505859);
        graphics.fill(x + 72, y + 47, x + 72 + 42 * this.menu.reading(Reading.PROGRESS) / 100, y + 51, 0xFF4C987D);
        graphics.fill(x + 10, y + 121, x + 202, y + 125, 0xFF505859);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(this.font, this.title, this.titleLabelX, this.titleLabelY, TEXT, false);
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, TEXT, false);
        String phase = this.menu.getBlockEntity().isFormed()
            ? PHASES[this.menu.reading(Reading.PHASE)].name().toLowerCase(Locale.ROOT)
            : "unformed";
        Component status = Component.translatable(PREFIX + phase);
        graphics.text(this.font, status, 202 - this.font.width(status), this.titleLabelY, TEXT, false);
        graphics.text(this.font, Component.translatable(PREFIX + "inputs"), 10, 25, TEXT, false);
        graphics.text(this.font, Component.translatable(PREFIX + "outputs"), 122, 25, TEXT, false);
        graphics.centeredText(this.font, this.menu.reading(Reading.PROGRESS) + "%", 93, 35, TEXT);
        graphics.text(this.font, Component.translatable(PREFIX + "temperature", this.menu.reading(Reading.TEMPERATURE),
            this.menu.reading(Reading.TARGET)), 10, 87, TEXT, false);
        Component speed = Component.translatable(PREFIX + "rpm", this.menu.reading(Reading.RPM));
        graphics.text(this.font, speed, 202 - this.font.width(speed), 87, TEXT, false);
    }
}
