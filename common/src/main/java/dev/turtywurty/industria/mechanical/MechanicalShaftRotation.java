package dev.turtywurty.industria.mechanical;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record MechanicalShaftRotation(double angleRadians, double rpm, long gameTick) {
    public static final StreamCodec<ByteBuf, MechanicalShaftRotation> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.DOUBLE, MechanicalShaftRotation::angleRadians,
        ByteBufCodecs.DOUBLE, MechanicalShaftRotation::rpm,
        ByteBufCodecs.VAR_LONG, MechanicalShaftRotation::gameTick,
        MechanicalShaftRotation::new);

    public float angleAt(long clientGameTick, float partialTick) {
        double elapsedTicks = Math.max(0.0, clientGameTick - gameTick + partialTick);
        double radiansPerTick = rpm * MechanicalSimulation.RADIANS_PER_RPM * MechanicalSimulation.SECONDS_PER_TICK;
        return (float) Math.IEEEremainder(angleRadians + elapsedTicks * radiansPerTick, Math.TAU);
    }
}
