package dev.turtywurty.industria.mechanical;

import dev.turtywurty.industria.block.GearboxBlock;
import dev.turtywurty.industria.block.MechanicalShaftBlock;
import dev.turtywurty.industria.network.mechanical.MechanicalShaftChunkPayload;
import dev.turtywurty.industria.network.mechanical.MechanicalShaftRotationPayload;
import dev.turtywurty.turtymultiloader.network.NetworkService;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class MechanicalShaftRotationSync {
    private static final double RPM_UPDATE_THRESHOLD = 0.01;
    private static final int ROTATION_SYNC_INTERVAL = 10;

    private Map<ChunkPos, Map<MechanicalNetwork, Set<BlockPos>>> shaftsByChunk = Map.of();
    private final Map<MechanicalNetwork, Set<ChunkPos>> shaftChunksByNetwork = new HashMap<>();
    private final Map<MechanicalNetwork, MechanicalShaftRotation> lastBroadcast = new HashMap<>();

    public void updateTopology(ServerLevel level, Map<BlockPos, MechanicalNetwork> networksByPos) {
        Map<ChunkPos, Map<MechanicalNetwork, Set<BlockPos>>> newShaftsByChunk = new HashMap<>();
        shaftChunksByNetwork.clear();
        networksByPos.forEach((pos, network) -> {
            Block block = level.getBlockState(pos).getBlock();
            if (block instanceof MechanicalShaftBlock || block instanceof GearboxBlock) {
                ChunkPos chunk = ChunkPos.containing(pos);
                newShaftsByChunk.computeIfAbsent(chunk, _ -> new HashMap<>())
                    .computeIfAbsent(network, _ -> new HashSet<>()).add(pos);
                shaftChunksByNetwork.computeIfAbsent(network, _ -> new HashSet<>()).add(chunk);
            }
        });

        Set<ChunkPos> affectedChunks = new HashSet<>(shaftsByChunk.keySet());
        affectedChunks.addAll(newShaftsByChunk.keySet());
        for (ChunkPos chunk : affectedChunks) {
            Map<MechanicalNetwork, Set<BlockPos>> previous = shaftsByChunk.getOrDefault(chunk, Map.of());
            Map<MechanicalNetwork, Set<BlockPos>> current = newShaftsByChunk.getOrDefault(chunk, Map.of());
            if (!previous.equals(current)) {
                List<ServerPlayer> players = level.getChunkSource().chunkMap.getPlayers(chunk, false);
                if (!players.isEmpty()) {
                    MechanicalShaftChunkPayload payload = chunkPayload(level, chunk, current);
                    players.forEach(player -> NetworkService.get().sendToPlayer(player, payload));
                }
            }
        }

        shaftsByChunk = newShaftsByChunk;
        lastBroadcast.keySet().retainAll(shaftChunksByNetwork.keySet());
        for (MechanicalNetwork network : shaftChunksByNetwork.keySet()) {
            lastBroadcast.computeIfAbsent(network, MechanicalNetwork::getRotationSnapshot);
        }
    }

    public void sendInitialChunk(ServerLevel level, ServerPlayer player, ChunkPos chunk) {
        Map<MechanicalNetwork, Set<BlockPos>> shafts = shaftsByChunk.get(chunk);
        if (shafts != null) {
            NetworkService.get().sendToPlayer(player, chunkPayload(level, chunk, shafts));
        }
    }

    public void tick(ServerLevel level) {
        if (level.players().isEmpty())
            return;

        shaftChunksByNetwork.forEach((network, chunks) -> {
            MechanicalShaftRotation rotation = network.getRotationSnapshot();
            MechanicalShaftRotation previous = lastBroadcast.get(network);
            if (!shouldBroadcast(previous, rotation))
                return;

            Set<ServerPlayer> players = new HashSet<>();
            for (ChunkPos chunk : chunks) {
                players.addAll(level.getChunkSource().chunkMap.getPlayers(chunk, false));
            }

            if (!players.isEmpty()) {
                var payload = new MechanicalShaftRotationPayload(level.dimension(), network.getId(), rotation);
                players.forEach(player -> NetworkService.get().sendToPlayer(player, payload));
            }

            lastBroadcast.put(network, rotation);
        });
    }

    private static boolean shouldBroadcast(MechanicalShaftRotation previous, MechanicalShaftRotation current) {
        return Math.signum(previous.rpm()) != Math.signum(current.rpm())
            || Math.abs(previous.rpm() - current.rpm()) >= RPM_UPDATE_THRESHOLD
            || (current.rpm() != 0.0 && current.gameTick() - previous.gameTick() >= ROTATION_SYNC_INTERVAL);
    }

    private static MechanicalShaftChunkPayload chunkPayload(
        ServerLevel level,
        ChunkPos chunk,
        Map<MechanicalNetwork, Set<BlockPos>> shafts
    ) {
        List<MechanicalShaftChunkPayload.NetworkEntry> networks = shafts.entrySet().stream().map(entry -> {
            MechanicalNetwork network = entry.getKey();
            return new MechanicalShaftChunkPayload.NetworkEntry(
                network.getId(), network.getRotationSnapshot(), List.copyOf(entry.getValue()));
        }).toList();
        return new MechanicalShaftChunkPayload(level.dimension(), chunk, networks);
    }
}
