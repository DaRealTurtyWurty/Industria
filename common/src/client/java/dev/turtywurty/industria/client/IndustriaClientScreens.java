package dev.turtywurty.industria.client;

import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.blockentity.SolarPanelBlockEntity;
import dev.turtywurty.industria.blockentity.SteamGeneratorBlockEntity;
import dev.turtywurty.industria.blockentity.WindTurbineBlockEntity;
import dev.turtywurty.industria.screen.MultiblockProjectorScreen;
import dev.turtywurty.industria.screen.SolarPanelScreen;
import dev.turtywurty.industria.screen.SteamGeneratorScreen;
import dev.turtywurty.industria.screen.WindTurbineScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import java.util.List;

public final class IndustriaClientScreens {
    private IndustriaClientScreens() {
    }

    public static void openSolarPanel(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SolarPanelBlockEntity blockEntity) {
            Minecraft.getInstance().gui.setScreen(new SolarPanelScreen(blockEntity));
        }
    }

    public static void openWindTurbine(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof WindTurbineBlockEntity blockEntity) {
            Minecraft.getInstance().gui.setScreen(new WindTurbineScreen(blockEntity));
        }
    }

    public static void openSteamGenerator(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof SteamGeneratorBlockEntity blockEntity) {
            Minecraft.getInstance().gui.setScreen(new SteamGeneratorScreen(blockEntity));
        }
    }

    public static void openMultiblockProjector(Level level, BlockPos pos, List<Identifier> blueprints) {
        if (level.getBlockEntity(pos) instanceof MultiblockProjectorBlockEntity blockEntity) {
            Minecraft.getInstance().gui.setScreen(new MultiblockProjectorScreen(blockEntity, blueprints));
        }
    }
}
