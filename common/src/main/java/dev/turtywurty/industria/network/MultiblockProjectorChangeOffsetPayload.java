package dev.turtywurty.industria.network;

import dev.turtywurty.industria.Industria;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record MultiblockProjectorChangeOffsetPayload(
        BlockPos projectorPos,
        int offsetX,
        int offsetY,
        int offsetZ
) implements CustomPacketPayload {
    public static final Type<MultiblockProjectorChangeOffsetPayload> TYPE = new Type<>(Industria.id("multiblock_projector_change_offset"));

    public static final StreamCodec<ByteBuf, MultiblockProjectorChangeOffsetPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MultiblockProjectorChangeOffsetPayload::projectorPos,
            ByteBufCodecs.INT, MultiblockProjectorChangeOffsetPayload::offsetX,
            ByteBufCodecs.INT, MultiblockProjectorChangeOffsetPayload::offsetY,
            ByteBufCodecs.INT, MultiblockProjectorChangeOffsetPayload::offsetZ,
            MultiblockProjectorChangeOffsetPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
