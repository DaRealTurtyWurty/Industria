package dev.turtywurty.industria.block;

import dev.turtywurty.industria.block.abstraction.IndustriaBlock;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.mechanical.MechanicalNode;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.Set;

public class ChemicalReactorBlock extends IndustriaBlock implements MechanicalNode {
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    public ChemicalReactorBlock(Properties settings) {
        super(settings, new BlockProperties()
            .hasHorizontalFacing()
            .addStateProperty(FORMED, false)
            .hasBlockEntityRenderer()
            .blockEntityProperties(
                new BlockProperties.BlockBlockEntityProperties<>(ModBlockEntityTypes.CHEMICAL_REACTOR)
                    .shouldTick()
                    .rightClickToOpenGui()
                    .dropContentsOnBreak()));
    }

    @Override
    public Set<Direction> getMechanicalPorts(BlockState state) {
        return state.getValue(FORMED) ? Set.of(state.getValue(BlockStateProperties.HORIZONTAL_FACING)) : Set.of();
    }
}
