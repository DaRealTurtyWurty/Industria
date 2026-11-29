package dev.turtywurty.industria.blockentity;

import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class ProjectedPlaceholderBlockEntity extends IndustriaBlockEntity {
    private BlockPos projectorPos;
    private BlockState originalState;

    public ProjectedPlaceholderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PROJECTED_PLACEHOLDER.get(), ModBlockEntityTypes.PROJECTED_PLACEHOLDER.get(), pos, state);
    }

    public List<MultiblockProjectorBlockEntity.MultiblockPart> getMultiblockParts() {
        if (this.level != null && !this.level.isClientSide()) {
            if (this.projectorPos != null
                    && this.level.getBlockEntity(this.projectorPos) instanceof MultiblockProjectorBlockEntity projector)
                return projector.getMultiblockParts(this.worldPosition);

            this.level.setBlockAndUpdate(this.worldPosition, this.originalState);
            return List.of();
        }

        return List.of();
    }

    public BlockPos getProjectorPos() {
        return this.projectorPos;
    }

    public void setProjectorPos(BlockPos projectorPos) {
        this.projectorPos = projectorPos;
    }

    public BlockState getOriginalState() {
        return this.originalState;
    }

    public void setOriginalState(BlockState originalState) {
        this.originalState = originalState;
    }
}
