package dev.turtywurty.industria.network.mechanical;

import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.mechanical.MechanicalShaftRotation;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record MechanicalShaftRotationPayload(ResourceKey<Level> level, long networkId, MechanicalShaftRotation rotation)
    implements CustomPacketPayload {
    public static final Type<MechanicalShaftRotationPayload> ID = new Type<>(Industria.id("mechanical_shaft_rotation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MechanicalShaftRotationPayload> CODEC = StreamCodec
        .composite(
            ResourceKey.streamCodec(Registries.DIMENSION), MechanicalShaftRotationPayload::level,
            ByteBufCodecs.VAR_LONG, MechanicalShaftRotationPayload::networkId,
            MechanicalShaftRotation.STREAM_CODEC, MechanicalShaftRotationPayload::rotation,
            MechanicalShaftRotationPayload::new);

    @Override
    public Type<MechanicalShaftRotationPayload> type() {
        return ID;
    }
}
