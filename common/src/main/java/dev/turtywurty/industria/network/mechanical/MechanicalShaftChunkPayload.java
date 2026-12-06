package dev.turtywurty.industria.network.mechanical;

import dev.turtywurty.industria.Industria;
import dev.turtywurty.industria.mechanical.MechanicalShaftRotation;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.List;

public record MechanicalShaftChunkPayload(ResourceKey<Level> level, ChunkPos chunk, List<NetworkEntry> networks)
    implements CustomPacketPayload {
    public static final Type<MechanicalShaftChunkPayload> ID = new Type<>(Industria.id("mechanical_shaft_chunk"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MechanicalShaftChunkPayload> CODEC = StreamCodec.composite(
        ResourceKey.streamCodec(Registries.DIMENSION), MechanicalShaftChunkPayload::level,
        ChunkPos.STREAM_CODEC, MechanicalShaftChunkPayload::chunk,
        NetworkEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), MechanicalShaftChunkPayload::networks,
        MechanicalShaftChunkPayload::new);

    @Override
    public Type<MechanicalShaftChunkPayload> type() {
        return ID;
    }

    public record NetworkEntry(long networkId, MechanicalShaftRotation rotation, List<BlockPos> positions) {
        private static final StreamCodec<ByteBuf, NetworkEntry> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, NetworkEntry::networkId,
            MechanicalShaftRotation.STREAM_CODEC, NetworkEntry::rotation,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), NetworkEntry::positions,
            NetworkEntry::new);
    }
}
