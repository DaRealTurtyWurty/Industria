package dev.turtywurty.industria.screen;

import dev.turtywurty.industria.blockentity.SteamGeneratorBlockEntity;
import dev.turtywurty.industria.screen.widget.EnergyWidget;
import dev.turtywurty.industria.screen.widget.FluidWidget;
import dev.turtywurty.industria.screen.widget.GasWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SteamGeneratorScreen extends Screen {
    private static final Component STEAM = Component.translatableWithFallback(
        "container.industria.steam_boiler.steam", "Steam");
    private static final Component WATER = Component.translatableWithFallback(
        "container.industria.steam_boiler.water", "Water");
    private static final Component ENERGY = Component.translatableWithFallback(
        "container.industria.steam_generator.energy", "Energy");

    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 108;
    private static final int GAUGE_WIDTH = 20;
    private static final int GAUGE_HEIGHT = 60;
    private static final int GAUGE_Y = 34;
    private static final int STEAM_X = 28;
    private static final int WATER_X = 78;
    private static final int ENERGY_X = 128;

    private final SteamGeneratorBlockEntity generator;
    private int leftPos;
    private int topPos;

    public SteamGeneratorScreen(SteamGeneratorBlockEntity generator) {
        super(SteamGeneratorBlockEntity.TITLE);
        this.generator = generator;
    }

    @Override
    protected void init() {
        this.leftPos = (this.width - PANEL_WIDTH) / 2;
        this.topPos = (this.height - PANEL_HEIGHT) / 2;
        int gaugeY = this.topPos + GAUGE_Y;

        addRenderableOnly(new GasWidget.Builder(this.generator.getGasStorage())
            .bounds(this.leftPos + STEAM_X, gaugeY, GAUGE_WIDTH, GAUGE_HEIGHT)
            .posSupplier(this.generator::getBlockPos)
            .build());
        addRenderableOnly(new FluidWidget.Builder(this.generator.getFluidStorage())
            .bounds(this.leftPos + WATER_X, gaugeY, GAUGE_WIDTH, GAUGE_HEIGHT)
            .posSupplier(this.generator::getBlockPos)
            .build());
        addRenderableOnly(new EnergyWidget.Builder(this.generator.getEnergyStorage())
            .bounds(this.leftPos + ENERGY_X, gaugeY, GAUGE_WIDTH, GAUGE_HEIGHT)
            .build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics, mouseX, mouseY, delta);
        int right = this.leftPos + PANEL_WIDTH;
        int bottom = this.topPos + PANEL_HEIGHT;
        graphics.fill(this.leftPos, this.topPos, right, bottom, 0xFF323232);
        graphics.fill(this.leftPos + 1, this.topPos + 1, right - 1, bottom - 1, 0xFFC6C6C6);
        drawGaugeBackground(graphics, STEAM_X, STEAM);
        drawGaugeBackground(graphics, WATER_X, WATER);
        drawGaugeBackground(graphics, ENERGY_X, ENERGY);
        drawCenteredLabel(graphics, this.title, this.leftPos + PANEL_WIDTH / 2, this.topPos + 8);
    }

    @Override
    public void tick() {
        if (this.generator.isRemoved()) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void drawGaugeBackground(GuiGraphicsExtractor graphics, int offsetX, Component label) {
        int x = this.leftPos + offsetX;
        int y = this.topPos + GAUGE_Y;
        graphics.fill(x - 1, y - 1, x + GAUGE_WIDTH + 1, y + GAUGE_HEIGHT + 1, 0xFF626262);
        graphics.fill(x, y, x + GAUGE_WIDTH, y + GAUGE_HEIGHT, 0xFF313131);
        drawCenteredLabel(graphics, label, x + GAUGE_WIDTH / 2, y - 12);
    }

    private void drawCenteredLabel(GuiGraphicsExtractor graphics, Component label, int centerX, int y) {
        graphics.text(this.font, label, centerX - this.font.width(label) / 2, y, 0xFF404040, false);
    }
}
