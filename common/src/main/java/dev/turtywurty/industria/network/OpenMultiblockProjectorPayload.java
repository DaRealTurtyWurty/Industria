package dev.turtywurty.industria.network;

import dev.turtywurty.industria.Industria;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import java.util.List;

public record OpenMultiblockProjectorPayload(BlockPos pos, List<Identifier> blueprints) implements CustomPacketPayload {
    public static final Type<OpenMultiblockProjectorPayload> TYPE = new Type<>(
        Industria.id("open_multiblock_projector"));
    public static final StreamCodec<ByteBuf, OpenMultiblockProjectorPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, OpenMultiblockProjectorPayload::pos,
        Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), OpenMultiblockProjectorPayload::blueprints,
        OpenMultiblockProjectorPayload::new);

    @Override
    public Type<OpenMultiblockProjectorPayload> type() {
        return TYPE;
    }
}
