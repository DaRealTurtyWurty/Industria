package dev.turtywurty.industria.blockentity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.block.ProjectedPlaceholderBlock;
import dev.turtywurty.industria.init.ModBlockEntityTypes;
import dev.turtywurty.industria.init.ModBlocks;
import dev.turtywurty.industria.util.*;
import dev.turtywurty.multiblocklib.MultiblockLib;
import dev.turtywurty.multiblocklib.MultiblockPlacement;
import dev.turtywurty.multiblocklib.data.MultiblockDefinition;
import dev.turtywurty.multiblocklib.match.BlockMatcherList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class MultiblockProjectorBlockEntity extends IndustriaBlockEntity {
    public static final Component TITLE = Industria.containerTitle("multiblock_projector");
    private static final Identifier DEFAULT_BLUEPRINT = Industria.id("mixer");

    private Identifier blueprintId = DEFAULT_BLUEPRINT;
    private Identifier previewControllerId = DEFAULT_BLUEPRINT;
    private boolean projecting;
    private Vec3i offset = Vec3i.ZERO;

    private final List<MultiblockPart> multiblockParts = new ArrayList<>();
    private final Set<BlockPos> currentPositions = new HashSet<>();

    public MultiblockProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.MULTIBLOCK_PROJECTOR.get(), ModBlockEntityTypes.MULTIBLOCK_PROJECTOR.get(), pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Blueprint", Identifier.CODEC, this.blueprintId);
        output.store("PreviewController", Identifier.CODEC, this.previewControllerId);
        output.putBoolean("Projecting", this.projecting);
        output.putInt("OffsetX", this.offset.getX());
        output.putInt("OffsetY", this.offset.getY());
        output.putInt("OffsetZ", this.offset.getZ());
        output.store("MultiblockParts", ExtraCodecs.listOf(MultiblockPart.CODEC), this.multiblockParts);
        output.store("CurrentPositions", ExtraCodecs.BLOCK_POS_SET_CODEC, this.currentPositions);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.blueprintId = input.read("Blueprint", Identifier.CODEC).orElse(DEFAULT_BLUEPRINT);
        this.previewControllerId = input.read("PreviewController", Identifier.CODEC).orElse(this.blueprintId);
        this.projecting = input.getBooleanOr("Projecting", false);

        this.offset = new Vec3i(input.getIntOr("OffsetX", 0), input.getIntOr("OffsetY", 0),
            input.getIntOr("OffsetZ", 0));

        this.multiblockParts.clear();
        this.multiblockParts.addAll(input.read("MultiblockParts", ExtraCodecs.listOf(MultiblockPart.CODEC))
            .orElseGet(List::of));
        if (this.multiblockParts.isEmpty()) {
            this.projecting = false;
        }

        this.currentPositions.clear();
        this.currentPositions
            .addAll(input.read("CurrentPositions", ExtraCodecs.BLOCK_POS_SET_CODEC).orElseGet(HashSet::new));
    }

    public boolean isProjecting() {
        return this.projecting;
    }

    public Identifier getBlueprintId() {
        return this.blueprintId;
    }

    public Identifier getPreviewControllerId() {
        return this.previewControllerId;
    }

    public Vec3i getOffset() {
        return this.offset;
    }

    public void applySettings(ServerPlayer player, Identifier blueprintId, Vec3i offset, boolean projecting) {
        boolean switching = !this.blueprintId.equals(blueprintId);
        boolean moving = !this.offset.equals(offset);
        if (!switching && !moving && projecting == this.projecting)
            return;

        List<MultiblockPart> parts = this.multiblockParts;
        if (switching || (projecting && parts.isEmpty())) {
            ConstructionBlueprint blueprint = player.level().getServer().reloadableRegistries().lookup()
                .lookupOrThrow(ConstructionBlueprint.REGISTRY_KEY)
                .get(ResourceKey.create(ConstructionBlueprint.REGISTRY_KEY, blueprintId))
                .map(Holder.Reference::value).orElse(ConstructionBlueprint.EMPTY);
            if (blueprint.assemblies().isEmpty()) {
                player.sendOverlayMessage(Component.translatable("gui.industria.projector.missing_blueprint",
                    blueprintId.toString()));
                return;
            }

            parts = projecting ? blueprint.assemblies().stream().map(MultiblockPart::new).toList() : List.of();
        }

        Set<BlockPos> positions = getProjectedPositions(parts, offset);
        if (moving && !positions.stream().allMatch(pos -> canUsePosition(pos)
            && (getOwnedPlaceholder(pos) != null || canPlacePlaceholder(pos)))) {
            player.sendOverlayMessage(Component.translatable("gui.industria.projector.blocked_offset"));
            return;
        }

        if (switching) {
            dropDepositedIngredients();
        }

        if (parts != this.multiblockParts) {
            this.multiblockParts.clear();
            this.multiblockParts.addAll(parts);
            MultiblockDefinition definition = MultiblockLib.DEFINITION_MANAGER.get(blueprintId);
            this.previewControllerId = definition == null ? blueprintId : definition.controllerBlockId();
        }

        this.blueprintId = blueprintId;
        this.offset = offset;
        this.projecting = projecting;
        updatePlaceholders(projecting ? positions : Set.of());
        tryFinishProjection();
        forceUpdate();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        super.preRemoveSideEffects(pos, oldState);
        dropDepositedIngredients();
        updatePlaceholders(Set.of());
    }

    private void dropDepositedIngredients() {
        for (MultiblockPart part : this.multiblockParts) {
            List<ItemStack> consumedIngredients = part.getConsumedIngredients();
            for (ItemStack itemStack : consumedIngredients) {
                if (!itemStack.isEmpty() && this.level != null) {
                    Block.popResource(this.level, this.worldPosition, itemStack);
                }
            }
        }
    }

    private Set<BlockPos> getProjectedPositions(List<MultiblockPart> parts, Vec3i offset) {
        BlockPos origin = this.worldPosition.offset(offset);
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        Set<BlockPos> positions = new HashSet<>();
        for (MultiblockPart part : parts) {
            part.project(facing);
            for (BlockPos cell : part.boxesByCell.keySet()) {
                positions.add(origin.offset(cell));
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

    public void onPlaceholderRestored(BlockPos pos) {
        if (this.currentPositions.remove(pos)) {
            setChanged();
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

    public List<MultiblockPart> getMultiblockParts() {
        return this.multiblockParts;
    }

    public BlockPos getProjectionOrigin() {
        return this.worldPosition.offset(this.offset);
    }

    public List<OrientedBox> getProjectedBoxes(MultiblockPart part) {
        part.project(getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
        return part.projectedBoxes;
    }

    public List<MultiblockPart> getMultiblockParts(BlockPos position) {
        BlockPos cell = position.subtract(getProjectionOrigin());
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        List<MultiblockPart> parts = new ArrayList<>();
        for (MultiblockPart part : this.multiblockParts) {
            part.project(facing);
            if (part.boxesByCell.containsKey(cell)) {
                parts.add(part);
            }
        }

        return parts;
    }

    public AABB getWorldBounds(MultiblockPart part) {
        part.project(getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING));
        return part.projectedBounds.move(getProjectionOrigin());
    }

    public @Nullable MultiblockPart getTargetedPart(BlockHitResult hit) {
        return hit instanceof PartHit partHit && partHit.projector == this && !partHit.part.isFilled()
            ? partHit.part
            : null;
    }

    public @Nullable PartHit clipPlaceholder(BlockPos pos, Vec3 from, Vec3 to) {
        BlockPos origin = getProjectionOrigin();
        BlockPos cell = pos.subtract(origin);
        Vec3 translation = Vec3.atLowerCornerOf(origin);
        Vec3 start = from.subtract(translation);
        Vec3 end = to.subtract(translation);
        AABB cellBounds = new AABB(cell).inflate(1e-7);
        double closest = Double.POSITIVE_INFINITY;
        PartHit result = null;
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        for (MultiblockPart part : this.multiblockParts) {
            if (part.isFilled())
                continue;

            part.project(facing);
            for (OrientedBox box : part.boxesByCell.getOrDefault(cell, List.of())) {
                OptionalDouble entry = box.clip(start, end);
                if (entry.isEmpty() || entry.getAsDouble() >= closest)
                    continue;

                double t = entry.getAsDouble();
                Vec3 point = start.lerp(end, t);
                if (cellBounds.contains(point)) {
                    closest = t;
                    Direction face = t == 0 ? Direction.getApproximateNearest(from.subtract(to)) : box.faceAt(point);
                    result = new PartHit(this, part, point.add(translation), face, pos.immutable(), t == 0);
                }
            }
        }

        return result;
    }

    public static final class PartHit extends BlockHitResult {
        private final MultiblockProjectorBlockEntity projector;
        private final MultiblockPart part;

        private PartHit(
            MultiblockProjectorBlockEntity projector,
            MultiblockPart part,
            Vec3 point,
            Direction face,
            BlockPos pos,
            boolean inside
        ) {
            super(point, face, pos, inside);
            this.projector = projector;
            this.part = part;
        }
    }

    public InteractionResult handleInteraction(Player player, InteractionHand hand, BlockHitResult hit) {
        if (this.level == null)
            return InteractionResult.PASS;

        if (!this.level.isClientSide()) {
            double reach = player.blockInteractionRange();
            HitResult target = ProjectedPlaceholderBlock.pick(player, 1, reach, player.pick(reach, 1, false));
            if (!(target instanceof PartHit picked) || !picked.getBlockPos().equals(hit.getBlockPos()))
                return InteractionResult.FAIL;

            hit = picked;
        }

        MultiblockPart part = getTargetedPart(hit);
        if (part == null)
            return InteractionResult.FAIL;

        ItemStack inHand = player.getItemInHand(hand);
        boolean clientSide = this.level.isClientSide();
        int deposited = 0;
        boolean complete = true;
        List<IndustriaIngredient> ingredients = part.getIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            IndustriaIngredient ingredient = ingredients.get(i);
            ItemStack consumed = part.consumedIngredients.get(i);
            int remaining = ingredient.stackData().count() - consumed.count();
            if (remaining <= 0)
                continue;

            if (deposited == 0 && !inHand.isEmpty() && ingredient.testForRecipeIgnoreCount(inHand)) {
                deposited = Math.min(inHand.getCount(), remaining);
                if (!clientSide) {
                    part.consumedIngredients.set(i, inHand.copyWithCount(consumed.count() + deposited));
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
            if (complete) {
                tryFinishProjection();
            }

            forceUpdate();
        }

        return InteractionResult.SUCCESS;
    }

    private void tryFinishProjection() {
        if (!this.projecting || !(this.level instanceof ServerLevel level)
            || this.multiblockParts.isEmpty()
            || !this.multiblockParts.stream().allMatch(MultiblockPart::isFilled))
            return;

        MultiblockDefinition definition = MultiblockLib.DEFINITION_MANAGER.get(this.blueprintId);
        if (definition == null)
            return;

        BlockPos controllerPos = getProjectionOrigin();
        Direction facing = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        Rotation rotation = switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };

        record Cell(BlockPos pos, BlockState target, BlockState original) {
        }

        List<Cell> cells = new ArrayList<>();
        for (BlockPos local : definition.pattern().positions()) {
            BlockPos offset = local.subtract(definition.controllerPos()).rotate(rotation);
            BlockPos pos = controllerPos.offset(offset);
            if (!canUsePosition(pos) || pos.equals(this.worldPosition))
                return;

            ProjectedPlaceholderBlockEntity placeholder = getOwnedPlaceholder(pos);
            if (placeholder == null && !canPlacePlaceholder(pos))
                return;

            BlockMatcherList matcher = definition.pattern().matcherAt(local);
            BlockState state = matcher == null ? null : matcher.exampleState().orElse(null);
            if (state == null)
                return;

            BlockState target = state.rotate(rotation);
            if (pos.equals(controllerPos) && target.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                target = target.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            }

            BlockState original = placeholder == null
                ? this.level.getBlockState(pos)
                : placeholder.getOriginalState();
            cells.add(new Cell(pos, target, original));
        }

        int placed = 0;
        for (Cell cell : cells) {
            if (!level.setBlock(cell.pos(), cell.target(), Block.UPDATE_CLIENTS))
                break;

            placed++;
        }

        if (placed == cells.size()
            && MultiblockPlacement.tryForm(level, controllerPos,
                new ItemStack(definition.triggerItem())) == InteractionResult.SUCCESS) {
            this.multiblockParts.clear();
            this.projecting = false;
            updatePlaceholders(Set.of());
            return;
        }

        for (Cell cell : cells.subList(0, placed)) {
            level.setBlockAndUpdate(cell.pos(), cell.original());
        }

        updatePlaceholders(getProjectedPositions(this.multiblockParts, this.offset));
    }

    public static class MultiblockPart {
        public static final Codec<MultiblockPart> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlueprintPartDefinition.CODEC.fieldOf("definition").forGetter(MultiblockPart::getDefinition),
            ExtraCodecs.listOf(ItemStack.OPTIONAL_CODEC).fieldOf("consumedIngredients")
                .forGetter(part -> part.consumedIngredients),
            Codec.BOOL.fieldOf("filled").forGetter(MultiblockPart::isFilled))
            .apply(instance, MultiblockPart::new));

        private final BlueprintPartDefinition definition;
        private final List<ItemStack> consumedIngredients;
        private boolean filled;
        private Direction projectedFacing;
        private List<OrientedBox> projectedBoxes = List.of();
        private AABB projectedBounds;
        private final Map<BlockPos, List<OrientedBox>> boxesByCell = new HashMap<>();

        private void project(Direction facing) {
            if (this.projectedFacing == facing)
                return;

            this.projectedBoxes = this.definition.boxes().stream().map(box -> box.project(facing)).toList();
            this.projectedBounds = this.projectedBoxes.stream().map(OrientedBox::enclosingBounds)
                .reduce(AABB::minmax).orElseGet(() -> AABB.ofSize(Vec3.ZERO, 0, 0, 0));
            this.boxesByCell.clear();
            for (OrientedBox box : this.projectedBoxes) {
                box.forEachOccupiedCell(
                    cell -> this.boxesByCell.computeIfAbsent(cell, _ -> new ArrayList<>()).add(box));
            }

            this.projectedFacing = facing;
        }

        public MultiblockPart(BlueprintPartDefinition definition) {
            this(definition, List.of(), false);
        }

        private MultiblockPart(
            BlueprintPartDefinition definition,
            List<ItemStack> consumedIngredients,
            boolean filled
        ) {
            this.definition = definition;
            this.filled = filled;
            this.consumedIngredients = new ArrayList<>(this.definition.ingredients().size());
            for (int i = 0; i < this.definition.ingredients().size(); i++) {
                ItemStack consumed = i < consumedIngredients.size() ? consumedIngredients.get(i) : ItemStack.EMPTY;
                this.consumedIngredients.add(consumed);
            }
        }

        public BlueprintPartDefinition getDefinition() {
            return this.definition;
        }

        public String getName() {
            return this.definition.id();
        }

        public boolean isFilled() {
            return filled;
        }

        public List<IndustriaIngredient> getIngredients() {
            return this.definition.ingredients();
        }

        public List<ItemStack> getConsumedIngredients() {
            return consumedIngredients;
        }

        public MultiblockPart copy() {
            return new MultiblockPart(this.definition, this.consumedIngredients, this.filled);
        }

        @Override
        public boolean equals(Object obj) {
            if (obj == null || getClass() != obj.getClass())
                return false;

            MultiblockPart that = (MultiblockPart) obj;
            return filled == that.filled
                && Objects.equals(definition, that.definition)
                && Objects.equals(consumedIngredients, that.consumedIngredients);
        }

        @Override
        public int hashCode() {
            return Objects.hash(definition, consumedIngredients, filled);
        }
    }
}
