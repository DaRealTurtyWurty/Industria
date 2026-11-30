package dev.turtywurty.industria.blockentity;

import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.MinecraftServer;

public class ProjectedPlaceholderBlockEntity extends IndustriaBlockEntity {
    private static final Map<ServerLevel, Map<ChunkPos, Set<BlockPos>>> WAITING_FOR_OWNER_CHUNK = new WeakHashMap<>();

    private BlockPos projectorPos;
    private BlockState originalState = Blocks.AIR.defaultBlockState();

    public ProjectedPlaceholderBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PROJECTED_PLACEHOLDER.get(), ModBlockEntityTypes.PROJECTED_PLACEHOLDER.get(), pos, state);
    }

    public @Nullable MultiblockProjectorBlockEntity getProjector() {
        if (this.level != null && this.projectorPos != null && this.level.hasChunkAt(this.projectorPos)
            && this.level.getBlockEntity(this.projectorPos) instanceof MultiblockProjectorBlockEntity projector
            && projector.isProjecting())
            return projector;

        return null;
    }

    public @Nullable BlockPos getProjectorPos() {
        return this.projectorPos;
    }

    public void initialize(BlockPos projectorPos, BlockState originalState) {
        this.projectorPos = projectorPos;
        this.originalState = originalState;
        forceUpdate();
    }

    public BlockState getOriginalState() {
        return this.originalState;
    }

    public static void onChunkLoad(ServerLevel level, LevelChunk chunk) {
        MinecraftServer server = level.getServer();
        server.schedule(server.wrapRunnable(() -> checkLoadedChunk(level, chunk)));
    }

    private static void checkLoadedChunk(ServerLevel level, LevelChunk chunk) {
        ChunkPos chunkPos = chunk.getPos();
        if (level.getChunkSource().getChunkNow(chunkPos.x(), chunkPos.z()) != chunk)
            return;

        Map<ChunkPos, Set<BlockPos>> waiting = WAITING_FOR_OWNER_CHUNK.computeIfAbsent(level, _ -> new HashMap<>());
        Set<BlockPos> waitingPositions = waiting.remove(chunkPos);
        if (waitingPositions != null) {
            for (BlockPos pos : waitingPositions) {
                ChunkPos placeholderChunkPos = ChunkPos.containing(pos);
                LevelChunk placeholderChunk = level.getChunkSource().getChunkNow(placeholderChunkPos.x(),
                    placeholderChunkPos.z());
                if (placeholderChunk != null
                    && placeholderChunk.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity placeholder
                    && placeholder.projectorPos != null && chunkPos.contains(placeholder.projectorPos)) {
                    placeholder.restoreIfOwnerMissing(level, chunk);
                }
            }
        }

        for (BlockPos pos : chunk.getBlockEntitiesPos()) {
            if (!chunk.getBlockState(pos).is(ModBlocks.PROJECTED_PLACEHOLDER.get())
                || !(chunk.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity placeholder)
                || placeholder.projectorPos == null)
                continue;

            ChunkPos ownerPos = ChunkPos.containing(placeholder.projectorPos);
            LevelChunk ownerChunk = level.getChunkSource().getChunkNow(ownerPos.x(), ownerPos.z());
            if (ownerChunk == null) {
                waiting.computeIfAbsent(ownerPos, _ -> new HashSet<>()).add(pos);
            } else {
                placeholder.restoreIfOwnerMissing(level, ownerChunk);
            }
        }
    }

    public static void onChunkUnload(ServerLevel level, LevelChunk chunk) {
        Map<ChunkPos, Set<BlockPos>> waiting = WAITING_FOR_OWNER_CHUNK.get(level);
        if (waiting != null) {
            waiting.values().removeIf(positions -> {
                positions.removeIf(chunk.getPos()::contains);
                return positions.isEmpty();
            });
        }
    }

    private void restoreIfOwnerMissing(ServerLevel level, LevelChunk ownerChunk) {
        if (!ownerChunk.getBlockState(this.projectorPos).is(ModBlocks.MULTIBLOCK_PROJECTOR.get())) {
            level.setBlockAndUpdate(this.worldPosition, this.originalState);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("ProjectorPos", BlockPos.CODEC, this.projectorPos);
        output.store("OriginalState", BlockState.CODEC, this.originalState);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.projectorPos = input.read("ProjectorPos", BlockPos.CODEC).orElse(null);
        this.originalState = input.read("OriginalState", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
    }
}
