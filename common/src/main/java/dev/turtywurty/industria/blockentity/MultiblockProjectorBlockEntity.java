package dev.turtywurty.industria.blockentity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.util.ExtraCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class MultiblockProjectorBlockEntity extends IndustriaBlockEntity {
    public static final Component TITLE = Industria.containerTitle("multiblock_projector");

    private boolean projecting;
    private int offsetX, offsetY, offsetZ;
    private final List<MultiblockPart> multiblockParts = new ArrayList<>(createDefaultParts());

    private final Set<BlockPos> currentPositions = new HashSet<>();

    public MultiblockProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.MULTIBLOCK_PROJECTOR.get(), ModBlockEntityTypes.MULTIBLOCK_PROJECTOR.get(), pos, state);

        Vec3i defaultOffset = getDefaultOffset(state);
        for (MultiblockPart part : this.multiblockParts) {
            part.bounds = part.bounds.move(defaultOffset.getX(), defaultOffset.getY(), defaultOffset.getZ());
        }
    }

    private static Vec3i getDefaultOffset(BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return switch (facing) {
            case NORTH -> new Vec3i(0, 0, -1);
            case SOUTH -> new Vec3i(0, 0, 1);
            case WEST -> new Vec3i(-1, 0, 0);
            case EAST -> new Vec3i(1, 0, 0);
            default -> Vec3i.ZERO;
        };
    }

    private static List<MultiblockPart> createDefaultParts() {
        return List.of(
                new MultiblockPart("default", new AABB(0.25, 0.35, 0.2, 0.9, 0.5, 0.45)),
                new MultiblockPart("default2", new AABB(0.25, 0.35, 0.55, 0.9, 0.5, 0.8))
        );
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("Projecting", this.projecting);
        output.putInt("OffsetX", this.offsetX);
        output.putInt("OffsetY", this.offsetY);
        output.putInt("OffsetZ", this.offsetZ);
        output.store("MultiblockParts", ExtraCodecs.listOf(MultiblockPart.CODEC), this.multiblockParts);
        output.store("CurrentPositions", ExtraCodecs.BLOCK_POS_SET_CODEC, this.currentPositions);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.projecting = input.getBooleanOr("Projecting", false);

        Vec3i defaultOffset = getDefaultOffset(this.getBlockState());
        this.offsetX = input.getIntOr("OffsetX", defaultOffset.getX());
        this.offsetY = input.getIntOr("OffsetY", defaultOffset.getY());
        this.offsetZ = input.getIntOr("OffsetZ", defaultOffset.getZ());

        this.multiblockParts.clear();
        this.multiblockParts.addAll(input.read("MultiblockParts", ExtraCodecs.listOf(MultiblockPart.CODEC))
                .orElseGet(MultiblockProjectorBlockEntity::createDefaultParts));

        this.currentPositions.clear();
        this.currentPositions.addAll(input.read("CurrentPositions", ExtraCodecs.BLOCK_POS_SET_CODEC).orElseGet(HashSet::new));
    }

    public boolean isProjecting() {
        return this.projecting;
    }

    public void setProjecting(boolean projecting) {
        boolean previous = this.projecting;
        this.projecting = projecting;
        if (previous != projecting) {
            forceUpdate();
        }
    }

    public int getOffsetX() {
        return this.offsetX;
    }

    public void setOffset(int offsetX, int offsetY, int offsetZ) {
        if (!validateOffset(offsetX, offsetY, offsetZ))
            return;

        int previousX = this.offsetX;
        int previousY = this.offsetY;
        int previousZ = this.offsetZ;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        if (previousX != offsetX || previousY != offsetY || previousZ != offsetZ) {
            Map<BlockPos, BlockState> positions = new HashMap<>();
            for (MultiblockPart part : this.multiblockParts) {
                AABB bounds = part.getBounds().move(this.worldPosition).move(offsetX, offsetY, offsetZ);
                for (BlockPos pos : BlockPos.betweenClosed(bounds)) {
                    positions.put(pos, this.level.getBlockState(pos));
                }
            }

            for (BlockPos pos : new HashSet<>(this.currentPositions)) {
                BlockState state = this.level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity placeholder
                        ? placeholder.getOriginalState()
                        : ModBlocks.PROJECTED_PLACEHOLDER.get().defaultBlockState();

                if (!positions.containsKey(pos)) {
                    this.level.setBlockAndUpdate(pos, state);
                    this.currentPositions.remove(pos);
                } else if (!currentPositions.contains(pos)) {
                    this.level.setBlockAndUpdate(pos, ModBlocks.PROJECTED_PLACEHOLDER.get().defaultBlockState());
                    if (this.level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity placeholder) {
                        placeholder.setProjectorPos(this.worldPosition);
                        placeholder.setOriginalState(positions.get(pos));
                    }
                    this.currentPositions.add(pos);
                }
            }

            forceUpdate();
        }
    }

    // TODO: Come back to this and also validate that its not beyond some maximum limit
    private boolean validateOffset(int offsetX, int offsetY, int offsetZ) {
        if (this.level == null || this.level.isClientSide())
            return false;

        for (MultiblockPart part : this.multiblockParts) {
            AABB bounds = part.getBounds().move(this.worldPosition).move(offsetX, offsetY, offsetZ);
            for (BlockPos pos : BlockPos.betweenClosed(bounds)) {
                if (!this.level.getBlockState(pos).canBeReplaced())
                    return false;
            }
        }

        return true;
    }

    public int getOffsetY() {
        return this.offsetY;
    }

    public int getOffsetZ() {
        return this.offsetZ;
    }

    public List<MultiblockPart> getMultiblockParts() {
        return this.multiblockParts;
    }

    public void fillPart(String partName) {
        if (this.level == null || this.level.isClientSide())
            return;

        for (MultiblockPart part : this.multiblockParts) {
            if (part.getName().equals(partName)) {
                part.filled = true;
                forceUpdate();
                break;
            }
        }
    }

    public List<MultiblockPart> getMultiblockParts(BlockPos position) {
        var positionBounds = new AABB(position);

        List<MultiblockPart> parts = new ArrayList<>();
        for (MultiblockPart part : this.multiblockParts) {
            AABB bounds = part.getBounds().move(this.worldPosition).move(this.offsetX, this.offsetY, this.offsetZ);
            if (bounds.intersects(positionBounds)) {
                parts.add(part);
            }
        }

        return parts;
    }

    public InteractionResult handleInteraction(List<MultiblockPart> parts, Player player, InteractionHand hand, BlockHitResult vanillaHit) {
        if (this.level == null || this.level.isClientSide())
            return InteractionResult.PASS;

        Vec3 start = player.getEyePosition();
        Vec3 end = vanillaHit.getLocation();

        TargetedPart targetedPart = findTargetedPart(parts, this.offsetX, this.offsetY, this.offsetZ, this.worldPosition, start, end);
        if (targetedPart.part() != null) {
            fillPart(targetedPart.part().getName());
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    public static class MultiblockPart {
        public static final Codec<MultiblockPart> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(MultiblockPart::getName),
                ExtraCodecs.AABB_CODEC.fieldOf("bounds").forGetter(MultiblockPart::getBounds),
                Codec.BOOL.fieldOf("filled").forGetter(MultiblockPart::isFilled)
        ).apply(instance, MultiblockPart::new));

        private final String name;
        private AABB bounds;
        private boolean filled;

        public MultiblockPart(String name, AABB bounds) {
            this(name, bounds, false);
        }

        private MultiblockPart(String name, AABB bounds, boolean filled) {
            this.name = name;
            this.bounds = bounds;
            this.filled = filled;
        }

        public String getName() {
            return name;
        }

        public AABB getBounds() {
            return bounds;
        }

        public boolean isFilled() {
            return filled;
        }

        public MultiblockPart copy() {
            return new MultiblockPart(this.name, this.bounds, this.filled);
        }

        @Override
        public boolean equals(Object obj) {
            if (obj == null || getClass() != obj.getClass())
                return false;

            MultiblockPart that = (MultiblockPart) obj;
            return filled == that.filled
                    && Objects.equals(name, that.name)
                    && Objects.equals(bounds, that.bounds);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, bounds, filled);
        }
    }


    public static TargetedPart findTargetedPart(List<MultiblockPart> parts, int offsetX, int offsetY, int offsetZ, BlockPos pos, Vec3 start, Vec3 end) {
        MultiblockPart targetedPart = null;
        double closestDistance = Double.MAX_VALUE;
        Vec3 hit = null;
        for (MultiblockPart part : parts) {
            AABB bounds = part.getBounds().move(pos).move(offsetX, offsetY, offsetZ);
            Optional<Vec3> hitOpt = bounds.clip(start, end);
            if (hitOpt.isPresent()) {
                double distance = start.distanceToSqr(hitOpt.get());
                if (distance < closestDistance) {
                    closestDistance = distance;
                    targetedPart = part;
                    hit = hitOpt.get();
                }
            }
        }

        return new TargetedPart(targetedPart, hit);
    }

    public record TargetedPart(MultiblockPart part, Vec3 hit) {
    }
}
