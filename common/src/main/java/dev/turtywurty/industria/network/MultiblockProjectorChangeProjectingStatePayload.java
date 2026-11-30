package dev.turtywurty.industria.network;

import dev.turtywurty.industria.Industria;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MultiblockProjectorChangeProjectingStatePayload(
    BlockPos projectorPos,
    boolean projecting
) implements CustomPacketPayload {
    public static final Type<MultiblockProjectorChangeProjectingStatePayload> TYPE = new Type<>(
        Industria.id("multiblock_projector_change_projecting_state"));

    public static final StreamCodec<ByteBuf, MultiblockProjectorChangeProjectingStatePayload> CODEC = StreamCodec
        .composite(
            BlockPos.STREAM_CODEC, MultiblockProjectorChangeProjectingStatePayload::projectorPos,
            ByteBufCodecs.BOOL, MultiblockProjectorChangeProjectingStatePayload::projecting,
            MultiblockProjectorChangeProjectingStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
