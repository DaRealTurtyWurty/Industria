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
    private final List<MultiblockPart> multiblockParts;

    private final Set<BlockPos> currentPositions = new HashSet<>();

    public MultiblockProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.MULTIBLOCK_PROJECTOR.get(), ModBlockEntityTypes.MULTIBLOCK_PROJECTOR.get(), pos, state);
        this.multiblockParts = new ArrayList<>(createDefaultParts(state));
    }

    private static List<MultiblockPart> createDefaultParts(BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        return List.of(
            // Base frame. The two original samples share the front-center cell.
            testPart(facing, "default", new AABB(0.25, 0.35, 0.20, 0.90, 0.50, 0.45),
                new IndustriaIngredient(2, Items.IRON_INGOT)),
            testPart(facing, "default2", new AABB(0.25, 0.35, 0.55, 0.90, 0.50, 0.80),
                new IndustriaIngredient(1, Items.REDSTONE)),
            testPart(facing, "front_left_foot", new AABB(-0.94, 0.06, 0.08, -0.29, 0.32, 0.77),
                new IndustriaIngredient(4, Items.COBBLESTONE)),
            testPart(facing, "front_right_foot", new AABB(1.29, 0.06, 0.08, 1.94, 0.32, 0.77),
                new IndustriaIngredient(4, Items.COBBLESTONE)),
            testPart(facing, "left_rail", new AABB(-0.84, 0.35, 0.39, -0.60, 0.58, 2.62),
                new IndustriaIngredient(6, Items.IRON_NUGGET)),
            testPart(facing, "foundation", new AABB(-0.38, 0.08, 0.88, 1.38, 0.26, 2.05),
                new IndustriaIngredient(24, Items.STONE)),
            testPart(facing, "right_rail", new AABB(1.60, 0.35, 0.39, 1.84, 0.58, 2.62),
                new IndustriaIngredient(6, Items.COPPER_INGOT)),
            testPart(facing, "rear_left_foot", new AABB(-0.88, 0.06, 2.23, -0.26, 0.34, 2.90),
                new IndustriaIngredient(4, Items.STONE_BRICKS)),
            testPart(facing, "rear_brace", new AABB(-0.44, 0.39, 2.72, 1.44, 0.56, 2.89),
                new IndustriaIngredient(8, Items.OAK_PLANKS, Items.SPRUCE_PLANKS, Items.BIRCH_PLANKS)),
            testPart(facing, "rear_right_foot", new AABB(1.26, 0.06, 2.23, 1.88, 0.34, 2.90),
                new IndustriaIngredient(4, Items.STONE_BRICKS)),

            // Machinery and controls, with an open center.
            testPart(facing, "intake", new AABB(-0.90, 0.66, 0.20, -0.20, 1.60, 0.77),
                new IndustriaIngredient(1, Items.HOPPER), new IndustriaIngredient(3, Items.COPPER_INGOT)),
            testPart(facing, "control_panel", new AABB(-0.12, 0.82, 0.06, 1.12, 1.61, 0.28),
                new IndustriaIngredient(1, Items.LEVER), new IndustriaIngredient(4, Items.REDSTONE),
                new IndustriaIngredient(2, Items.IRON_INGOT)),
            testPart(facing, "output", new AABB(1.29, 0.72, 0.26, 1.88, 1.37, 0.93),
                new IndustriaIngredient(1, Items.DROPPER), new IndustriaIngredient(2, Items.IRON_INGOT)),
            testPart(facing, "left_casing", new AABB(-0.96, 0.63, 1.02, -0.82, 2.01, 2.05),
                new IndustriaIngredient(5, Items.COPPER_INGOT, Items.IRON_INGOT)),
            testPart(facing, "right_casing", new AABB(1.82, 0.63, 1.02, 1.96, 2.01, 2.05),
                new IndustriaIngredient(5, Items.COPPER_INGOT, Items.IRON_INGOT)),
            testPart(facing, "reservoir", new AABB(-0.85, 0.63, 2.12, -0.10, 2.33, 2.83),
                new IndustriaIngredient(1, Items.BUCKET), new IndustriaIngredient(4, Items.GLASS)),
            testPart(facing, "power_bus", new AABB(-0.03, 0.72, 2.48, 1.31, 0.91, 2.73),
                new IndustriaIngredient(12, Items.REDSTONE), new IndustriaIngredient(3, Items.GOLD_INGOT)),
            testPart(facing, "drive", new AABB(1.16, 1.03, 2.09, 1.86, 2.42, 2.76),
                new IndustriaIngredient(2, Items.PISTON), new IndustriaIngredient(4, Items.IRON_NUGGET)),

            // Top covers, indicators, and wiring.
            testPart(facing, "left_vent", new AABB(-0.88, 1.72, 0.13, -0.20, 1.91, 0.96),
                new IndustriaIngredient(3, Items.IRON_BARS)),
            testPart(facing, "status_lamp", new AABB(0.36, 1.90, 0.30, 0.64, 2.64, 0.58),
                new IndustriaIngredient(1, Items.REDSTONE_LAMP)),
            testPart(facing, "right_vent", new AABB(1.20, 1.55, 0.24, 1.86, 1.74, 0.94),
                new IndustriaIngredient(3, Items.IRON_BARS)),
            testPart(facing, "left_cover", new AABB(-0.97, 2.11, 0.93, -0.05, 2.24, 2.06),
                new IndustriaIngredient(4, Items.SMOOTH_STONE_SLAB, Items.STONE_BRICK_SLAB)),
            testPart(facing, "inspection_window", new AABB(0.02, 2.25, 0.84, 0.98, 2.34, 2.01),
                new IndustriaIngredient(4, Items.GLASS_PANE), new IndustriaIngredient(2, Items.COPPER_INGOT)),
            testPart(facing, "right_cover", new AABB(1.05, 2.03, 0.89, 1.97, 2.18, 2.08),
                new IndustriaIngredient(4, Items.SMOOTH_STONE_SLAB, Items.STONE_BRICK_SLAB)),
            testPart(facing, "signal_relay", new AABB(-0.69, 2.39, 2.27, -0.29, 2.72, 2.73),
                new IndustriaIngredient(2, Items.REPEATER), new IndustriaIngredient(1, Items.COMPARATOR)),
            testPart(facing, "wiring_bundle", new AABB(-0.34, 1.93, 2.84, 1.67, 2.07, 2.96),
                new IndustriaIngredient(70, Items.REDSTONE)),
            testPart(facing, "light_strip", new AABB(1.16, 2.49, 2.20, 1.82, 2.58, 2.79),
                new IndustriaIngredient(4, Items.GLOWSTONE_DUST), new IndustriaIngredient(3, Items.GLASS_PANE)));
    }

    private static MultiblockPart testPart(
        Direction facing,
        String name,
        AABB bounds,
        IndustriaIngredient... ingredients
    ) {
        Direction across = facing.getCounterClockWise();
        double minX = 0.5 + across.getStepX() * (bounds.minX - 0.5) + facing.getStepX() * (bounds.minZ + 0.5);
        double minZ = 0.5 + across.getStepZ() * (bounds.minX - 0.5) + facing.getStepZ() * (bounds.minZ + 0.5);
        double maxX = 0.5 + across.getStepX() * (bounds.maxX - 0.5) + facing.getStepX() * (bounds.maxZ + 0.5);
        double maxZ = 0.5 + across.getStepZ() * (bounds.maxX - 0.5) + facing.getStepZ() * (bounds.maxZ + 0.5);
        return new MultiblockPart(name, new AABB(minX, bounds.minY, minZ, maxX, bounds.maxY, maxZ), ingredients);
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

        this.offsetX = input.getIntOr("OffsetX", 0);
        this.offsetY = input.getIntOr("OffsetY", 0);
        this.offsetZ = input.getIntOr("OffsetZ", 0);

        this.multiblockParts.clear();
        this.multiblockParts.addAll(input.read("MultiblockParts", ExtraCodecs.listOf(MultiblockPart.CODEC))
            .orElseGet(() -> createDefaultParts(getBlockState())));

        this.currentPositions.clear();
        this.currentPositions
            .addAll(input.read("CurrentPositions", ExtraCodecs.BLOCK_POS_SET_CODEC).orElseGet(HashSet::new));
    }

    public boolean isProjecting() {
        return this.projecting;
    }

    public void setProjecting(boolean projecting) {
        if (this.projecting == projecting)
            return;

        this.projecting = projecting;
        updatePlaceholders(
            this.projecting ? getProjectedPositions(this.offsetX, this.offsetY, this.offsetZ) : Set.of());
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
            ExtraCodecs.listOf(IndustriaIngredient.CODEC).fieldOf("ingredients")
                .forGetter(MultiblockPart::getIngredients),
            ExtraCodecs.listOf(Codec.INT).fieldOf("consumedIngredients").forGetter(part -> part.consumedIngredients))
            .apply(instance, MultiblockPart::new));

        private final String name;
        private final List<IndustriaIngredient> ingredients;
        private final List<Integer> consumedIngredients;
        private final AABB bounds;
        private boolean filled;

        public MultiblockPart(String name, AABB bounds, IndustriaIngredient... ingredients) {
            this(name, bounds, false, List.of(ingredients), List.of());
        }

        private MultiblockPart(
            String name,
            AABB bounds,
            boolean filled,
            Collection<IndustriaIngredient> ingredients,
            List<Integer> consumedIngredients
        ) {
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
