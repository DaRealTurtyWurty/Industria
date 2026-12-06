package dev.turtywurty.industria.screen;

import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.network.UpdateMultiblockProjectorPayload;
import dev.turtywurty.industria.screen.widget.ToggleButton;
import dev.turtywurty.turtymultiloader.network.NetworkService;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class MultiblockProjectorScreen extends Screen {
    private static final int WIDTH = 190;
    private static final int HEIGHT = 166;

    private final MultiblockProjectorBlockEntity blockEntity;
    private final List<Identifier> blueprints;
    private Identifier syncedBlueprint;
    private boolean syncedProjecting;
    private Vec3i syncedOffset;
    private CycleButton<Identifier> blueprintButton;
    private ToggleButton toggleButton;
    private EditBox offsetXField, offsetYField, offsetZField;
    private Button applyButton;

    public MultiblockProjectorScreen(MultiblockProjectorBlockEntity blockEntity, List<Identifier> blueprints) {
        super(MultiblockProjectorBlockEntity.TITLE);
        this.blockEntity = blockEntity;
        this.blueprints = blueprints;
        this.syncedBlueprint = blockEntity.getBlueprintId();
        this.syncedProjecting = blockEntity.isProjecting();
        this.syncedOffset = blockEntity.getOffset();
    }

    @Override
    protected void init() {
        super.init();

        int left = (this.width - WIDTH) / 2;
        int top = (this.height - HEIGHT) / 2;

        if (this.blueprints.isEmpty()) {
            addRenderableWidget(Button.builder(Component.translatable("gui.industria.projector.no_blueprints"), _ -> {
            })
                .bounds(left + 10, top + 10, WIDTH - 20, 20).build()).active = false;
        } else {
            Identifier selected = this.blueprintButton == null ? this.syncedBlueprint : this.blueprintButton.getValue();
            this.blueprintButton = addRenderableWidget(CycleButton.<Identifier>builder(
                id -> Component.translatableWithFallback(id.toLanguageKey("block"), id.toString()),
                this.blueprints.contains(selected) ? selected : this.blueprints.getFirst())
                .withValues(this.blueprints)
                .withTooltip(id -> Tooltip.create(Component.literal(id.toString())))
                .create(left + 10, top + 10, WIDTH - 20, 20,
                    Component.translatable("gui.industria.projector.blueprint"),
                    (_, _) -> updateApplyButton()));
        }

        this.toggleButton = addRenderableWidget(new ToggleButton.Builder(left + 10, top + 40)
            .toggledByDefault(this.toggleButton == null ? this.syncedProjecting : this.toggleButton.isToggled())
            .onPress((_, _) -> updateApplyButton())
            .build());

        this.offsetXField = createOffsetField(left + 10, top + 70, this.offsetXField, this.syncedOffset.getX());
        this.offsetYField = createOffsetField(left + 70, top + 70, this.offsetYField, this.syncedOffset.getY());
        this.offsetZField = createOffsetField(left + 130, top + 70, this.offsetZField, this.syncedOffset.getZ());

        this.applyButton = addRenderableWidget(Button.builder(Component.translatableWithFallback("gui.apply", "Apply"),
            _ -> applyChanges())
            .bounds(left + (WIDTH - 80) / 2, top + 100, 80, 20)
            .build());
        updateApplyButton();
    }

    private EditBox createOffsetField(int x, int y, @Nullable EditBox previous, int initialValue) {
        var field = new EditBox(this.font, x, y, 50, 20, Component.empty());
        field.setMaxLength(11);
        field.setValue(previous == null ? Integer.toString(initialValue) : previous.getValue());
        field.setResponder(_ -> updateApplyButton());
        return addRenderableWidget(field);
    }

    private @Nullable Vec3i readOffset() {
        try {
            int x = Integer.parseInt(this.offsetXField.getValue());
            int y = Integer.parseInt(this.offsetYField.getValue());
            int z = Integer.parseInt(this.offsetZField.getValue());
            return new Vec3i(x, y, z);
        } catch (NumberFormatException _) {
            return null;
        }
    }

    private void updateApplyButton() {
        Vec3i offset = readOffset();
        this.toggleButton.active = !this.blueprints.isEmpty() || this.syncedProjecting;
        this.applyButton.active = offset != null && (!offset.equals(this.syncedOffset)
            || this.toggleButton.isToggled() != this.syncedProjecting
            || (this.blueprintButton != null && !this.blueprintButton.getValue().equals(this.syncedBlueprint)));
    }

    private void applyChanges() {
        Vec3i offset = readOffset();
        if (offset == null)
            return;

        boolean projecting = this.toggleButton.isToggled();
        Optional<Identifier> blueprint = Optional.ofNullable(this.blueprintButton).map(CycleButton::getValue)
            .filter(id -> !id.equals(this.syncedBlueprint));
        NetworkService.get().sendToServer(new UpdateMultiblockProjectorPayload(this.blockEntity.getBlockPos(),
            blueprint,
            offset.equals(this.syncedOffset) ? Optional.empty() : Optional.of(offset),
            projecting == this.syncedProjecting ? Optional.empty() : Optional.of(projecting)));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.blockEntity.isRemoved()) {
            onClose();
            return;
        }

        Identifier blueprint = this.blockEntity.getBlueprintId();
        boolean projecting = this.blockEntity.isProjecting();
        Vec3i offset = this.blockEntity.getOffset();
        if (blueprint.equals(this.syncedBlueprint) && projecting == this.syncedProjecting
            && offset.equals(this.syncedOffset))
            return;

        if (this.blueprintButton != null && this.blueprintButton.getValue().equals(this.syncedBlueprint)
            && this.blueprints.contains(blueprint)) {
            this.blueprintButton.setValue(blueprint);
        }

        if (this.toggleButton.isToggled() == this.syncedProjecting) {
            this.toggleButton.setToggled(projecting);
        }

        if (!offset.equals(this.syncedOffset) && this.syncedOffset.equals(readOffset())) {
            this.offsetXField.setValue(Integer.toString(offset.getX()));
            this.offsetYField.setValue(Integer.toString(offset.getY()));
            this.offsetZField.setValue(Integer.toString(offset.getZ()));
        }

        this.syncedBlueprint = blueprint;
        this.syncedProjecting = projecting;
        this.syncedOffset = offset;
        updateApplyButton();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
