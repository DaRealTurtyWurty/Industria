package dev.turtywurty.industria.screen;

import dev.turtywurty.industria.blockentity.MultiblockProjectorBlockEntity;
import dev.turtywurty.industria.network.MultiblockProjectorChangeOffsetPayload;
import dev.turtywurty.industria.network.MultiblockProjectorChangeProjectingStatePayload;
import dev.turtywurty.industria.screen.widget.ToggleButton;
import dev.turtywurty.turtymultiloader.network.NetworkService;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public class MultiblockProjectorScreen extends Screen {
    private static final int WIDTH = 190;
    private static final int HEIGHT = 166;

    private final MultiblockProjectorBlockEntity blockEntity;
    private boolean submittedProjecting;
    private Vec3i submittedOffset;
    private ToggleButton toggleButton;
    private EditBox offsetXField, offsetYField, offsetZField;
    private Button applyButton;

    public MultiblockProjectorScreen(MultiblockProjectorBlockEntity blockEntity) {
        super(MultiblockProjectorBlockEntity.TITLE);
        this.blockEntity = blockEntity;
        this.submittedProjecting = blockEntity.isProjecting();
        this.submittedOffset = new Vec3i(blockEntity.getOffsetX(), blockEntity.getOffsetY(), blockEntity.getOffsetZ());
    }

    @Override
    protected void init() {
        super.init();

        int left = (this.width - WIDTH) / 2;
        int top = (this.height - HEIGHT) / 2;

        this.toggleButton = addRenderableWidget(new ToggleButton.Builder(left + 10, top + 10)
                .toggledByDefault(this.toggleButton == null ? this.submittedProjecting : this.toggleButton.isToggled())
                .onPress((_, _) -> updateApplyButton())
                .build());

        this.offsetXField = createOffsetField(left + 10, top + 40, this.offsetXField, this.submittedOffset.getX());
        this.offsetYField = createOffsetField(left + 70, top + 40, this.offsetYField, this.submittedOffset.getY());
        this.offsetZField = createOffsetField(left + 130, top + 40, this.offsetZField, this.submittedOffset.getZ());

        this.applyButton = addRenderableWidget(Button.builder(Component.translatableWithFallback("gui.apply", "Apply"),
                        _ -> applyChanges())
                .bounds(left + (WIDTH - 80) / 2, top + 70, 80, 20)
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
        this.applyButton.active = offset != null && (!offset.equals(this.submittedOffset)
                || this.toggleButton.isToggled() != this.submittedProjecting);
    }

    private void applyChanges() {
        Vec3i offset = readOffset();
        if (offset == null)
            return;

        BlockPos pos = this.blockEntity.getBlockPos();
        boolean projecting = this.toggleButton.isToggled();
        if (!offset.equals(this.submittedOffset)) {
            NetworkService.get().sendToServer(new MultiblockProjectorChangeOffsetPayload(
                    pos, offset.getX(), offset.getY(), offset.getZ()));
            this.submittedOffset = offset;
        }

        if (projecting != this.submittedProjecting) {
            NetworkService.get().sendToServer(new MultiblockProjectorChangeProjectingStatePayload(pos, projecting));
            this.submittedProjecting = projecting;
        }

        updateApplyButton();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
