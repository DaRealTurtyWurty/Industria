package dev.turtywurty.industria.network;

import dev.turtywurty.industria.Industria;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.Optional;

public record UpdateMultiblockProjectorPayload(
    BlockPos pos,
    Optional<Identifier> blueprint,
    Optional<Vec3i> offset,
    Optional<Boolean> projecting
) implements CustomPacketPayload {
    public static final Type<UpdateMultiblockProjectorPayload> TYPE = new Type<>(
        Industria.id("update_multiblock_projector"));
    public static final StreamCodec<ByteBuf, UpdateMultiblockProjectorPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, UpdateMultiblockProjectorPayload::pos,
        ByteBufCodecs.optional(Identifier.STREAM_CODEC), UpdateMultiblockProjectorPayload::blueprint,
        ByteBufCodecs.optional(Vec3i.STREAM_CODEC), UpdateMultiblockProjectorPayload::offset,
        ByteBufCodecs.optional(ByteBufCodecs.BOOL), UpdateMultiblockProjectorPayload::projecting,
        UpdateMultiblockProjectorPayload::new);

    @Override
    public Type<UpdateMultiblockProjectorPayload> type() {
        return TYPE;
    }
}
