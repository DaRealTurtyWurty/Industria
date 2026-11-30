package dev.turtywurty.industria.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.turtywurty.industria.block.ProjectedPlaceholderBlock;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @ModifyReturnValue(method = "raycastHitResult", at = @At("RETURN"))
    private HitResult industria$pickProjectedPart(HitResult vanillaHit, float partialTick, Entity camera) {
        return ProjectedPlaceholderBlock.pick(camera, partialTick,
            ((LocalPlayer) (Object) this).blockInteractionRange(), vanillaHit);
    }
}
