package dev.turtywurty.industria.blockentity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.util.ExtraCodecs;
import dev.turtywurty.industria.util.IndustriaIngredient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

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
                new MultiblockPart("default",
                        new AABB(0.25, 0.35, 0.2, 0.9, 0.5, 0.45),
                        new IndustriaIngredient(2, Items.IRON_INGOT)),
                new MultiblockPart("default2",
                        new AABB(0.25, 0.35, 0.55, 0.9, 0.5, 0.8),
                        new IndustriaIngredient(1, Items.REDSTONE))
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

        Vec3i defaultOffset = getDefaultOffset(getBlockState());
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
        if (this.projecting == projecting)
            return;

        this.projecting = projecting;
        updatePlaceholders(this.projecting ? getProjectedPositions(this.offsetX, this.offsetY, this.offsetZ) : Set.of());
        forceUpdate();
    }

    public int getOffsetX() {
        return this.offsetX;
    }

    public void setOffset(int offsetX, int offsetY, int offsetZ) {
        if ((this.offsetX == offsetX && this.offsetY == offsetY && this.offsetZ == offsetZ)
                || !validateOffset(offsetX, offsetY, offsetZ))
            return;

        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        if (this.projecting) {
            updatePlaceholders(getProjectedPositions(offsetX, offsetY, offsetZ));
        }

        forceUpdate();
    }

    // TODO: Come back to this and also validate that its not beyond some maximum limit
    private boolean validateOffset(int offsetX, int offsetY, int offsetZ) {
        return this.level != null && !this.level.isClientSide()
                && getProjectedPositions(offsetX, offsetY, offsetZ).stream().allMatch(pos -> canUsePosition(pos)
                && (getOwnedPlaceholder(pos) != null || canPlacePlaceholder(pos)));
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        super.preRemoveSideEffects(pos, oldState);
        updatePlaceholders(Set.of());
    }

    private Set<BlockPos> getProjectedPositions(int offsetX, int offsetY, int offsetZ) {
        Set<BlockPos> positions = new HashSet<>();
        for (MultiblockPart part : this.multiblockParts) {
            AABB bounds = part.getBounds().move(this.worldPosition).move(offsetX, offsetY, offsetZ);
            for (BlockPos pos : BlockPos.betweenClosed(bounds)) {
                if (bounds.intersects(new AABB(pos))) {
                    positions.add(pos.immutable());
                }
            }
        }

        return positions;
    }

    private void updatePlaceholders(Set<BlockPos> positions) {
        if (this.level == null || this.level.isClientSide())
            return;

        this.currentPositions.removeIf(pos -> {
            if (positions.contains(pos) || !this.level.isLoaded(pos))
                return false;

            ProjectedPlaceholderBlockEntity placeholder = getOwnedPlaceholder(pos);
            return placeholder == null || this.level.setBlockAndUpdate(pos, placeholder.getOriginalState());
        });

        for (BlockPos pos : positions) {
            if (!canUsePosition(pos))
                continue;

            if (getOwnedPlaceholder(pos) != null) {
                this.currentPositions.add(pos);
                continue;
            }

            if (canPlacePlaceholder(pos)) {
                BlockState original = this.level.getBlockState(pos);
                if (this.level.setBlockAndUpdate(pos, ModBlocks.PROJECTED_PLACEHOLDER.get().defaultBlockState())
                        && this.level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity placeholder) {
                    placeholder.initialize(this.worldPosition, original);
                    this.currentPositions.add(pos);
                    continue;
                }
            }

            this.currentPositions.remove(pos);
        }
    }

    private boolean canUsePosition(BlockPos pos) {
        return this.level != null
                && this.level.isInWorldBounds(pos)
                && this.level.getWorldBorder().isWithinBounds(pos)
                && this.level.isLoaded(pos);
    }

    private boolean canPlacePlaceholder(BlockPos pos) {
        if (this.level == null)
            return false;

        BlockState state = this.level.getBlockState(pos);
        return state.canBeReplaced() && !state.hasBlockEntity();
    }

    private ProjectedPlaceholderBlockEntity getOwnedPlaceholder(BlockPos pos) {
        if (this.level != null
                && this.level.getBlockState(pos).is(ModBlocks.PROJECTED_PLACEHOLDER.get())
                && this.level.getBlockEntity(pos) instanceof ProjectedPlaceholderBlockEntity placeholder
                && Objects.equals(this.worldPosition, placeholder.getProjectorPos()))
            return placeholder;

        return null;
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

    public List<MultiblockPart> getMultiblockParts(BlockPos position) {
        var positionBounds = new AABB(position);

        List<MultiblockPart> parts = new ArrayList<>();
        for (MultiblockPart part : this.multiblockParts) {
            AABB bounds = getWorldBounds(part);
            if (bounds.intersects(positionBounds)) {
                parts.add(part);
            }
        }

        return parts;
    }

    public AABB getWorldBounds(MultiblockPart part) {
        return part.getBounds().move(this.worldPosition).move(this.offsetX, this.offsetY, this.offsetZ);
    }

    public @Nullable MultiblockPart getTargetedPart(BlockHitResult hit) {
        if (hit.getType() != HitResult.Type.BLOCK)
            return null;

        for (MultiblockPart part : getMultiblockParts(hit.getBlockPos())) {
            if (!part.isFilled() && getWorldBounds(part).inflate(1.0E-6).contains(hit.getLocation()))
                return part;
        }

        return null;
    }

    public InteractionResult handleInteraction(Player player, InteractionHand hand, BlockHitResult hit) {
        if (this.level == null)
            return InteractionResult.PASS;

        MultiblockPart part = getTargetedPart(hit);
        if (part == null)
            return InteractionResult.PASS;

        ItemStack inHand = player.getItemInHand(hand);
        boolean clientSide = this.level.isClientSide();
        int deposited = 0;
        boolean complete = true;
        List<IndustriaIngredient> ingredients = part.getIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            IndustriaIngredient ingredient = ingredients.get(i);
            int consumed = part.consumedIngredients.get(i);
            int remaining = ingredient.stackData().count() - consumed;
            if (remaining <= 0)
                continue;

            if (deposited == 0 && !inHand.isEmpty() && ingredient.testForRecipeIgnoreCount(inHand)) {
                deposited = Math.min(inHand.getCount(), remaining);
                if (!clientSide) {
                    part.consumedIngredients.set(i, consumed + deposited);
                }

                remaining -= deposited;
            }

            complete &= remaining == 0;
        }

        if (deposited == 0 && !complete)
            return InteractionResult.PASS;

        if (!clientSide) {
            if (deposited > 0 && !player.isCreative()) {
                inHand.shrink(deposited);
            }

            part.filled = complete;
            forceUpdate();
        }

        return InteractionResult.SUCCESS;
    }

    public static class MultiblockPart {
        public static final Codec<MultiblockPart> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(MultiblockPart::getName),
                ExtraCodecs.AABB_CODEC.fieldOf("bounds").forGetter(MultiblockPart::getBounds),
                Codec.BOOL.fieldOf("filled").forGetter(MultiblockPart::isFilled),
                ExtraCodecs.listOf(IndustriaIngredient.CODEC).fieldOf("ingredients").forGetter(MultiblockPart::getIngredients),
                ExtraCodecs.listOf(Codec.INT).fieldOf("consumedIngredients").forGetter(part -> part.consumedIngredients)
        ).apply(instance, MultiblockPart::new));

        private final String name;
        private final List<IndustriaIngredient> ingredients;
        private final List<Integer> consumedIngredients;
        private AABB bounds;
        private boolean filled;

        public MultiblockPart(String name, AABB bounds, IndustriaIngredient... ingredients) {
            this(name, bounds, false, List.of(ingredients), List.of());
        }

        private MultiblockPart(String name, AABB bounds, boolean filled, Collection<IndustriaIngredient> ingredients, List<Integer> consumedIngredients) {
            this.name = name;
            this.bounds = bounds;
            this.filled = filled;
            this.ingredients = List.copyOf(ingredients);
            this.consumedIngredients = new ArrayList<>(this.ingredients.size());
            for (int i = 0; i < this.ingredients.size(); i++) {
                int consumed = i < consumedIngredients.size() ? consumedIngredients.get(i) : 0;
                this.consumedIngredients.add(consumed);
            }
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

        public List<IndustriaIngredient> getIngredients() {
            return ingredients;
        }

        public List<Integer> getConsumedIngredients() {
            return consumedIngredients;
        }

        public MultiblockPart copy() {
            return new MultiblockPart(this.name, this.bounds, this.filled, this.ingredients, this.consumedIngredients);
        }

        @Override
        public boolean equals(Object obj) {
            if (obj == null || getClass() != obj.getClass())
                return false;

            MultiblockPart that = (MultiblockPart) obj;
            return filled == that.filled
                    && Objects.equals(name, that.name)
                    && Objects.equals(bounds, that.bounds)
                    && Objects.equals(ingredients, that.ingredients)
                    && Objects.equals(consumedIngredients, that.consumedIngredients);
        }

        @Override
        public int hashCode() {
            return Objects.hash(name, bounds, filled, ingredients, consumedIngredients);
        }
    }
}
