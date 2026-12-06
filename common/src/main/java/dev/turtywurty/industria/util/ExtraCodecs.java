package dev.turtywurty.industria.util;

import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

import java.util.*;

public class ExtraCodecs {
    public static final Codec<Set<BlockPos>> BLOCK_POS_SET_CODEC = setOf(BlockPos.CODEC);
    public static final Codec<AABB> AABB_CODEC = listOf(Codec.DOUBLE)
        .xmap(
            list -> new AABB(
                list.get(0),
                list.get(1),
                list.get(2),
                list.get(3),
                list.get(4),
                list.get(5)),
            box -> List.of(
                box.minX,
                box.minY,
                box.minZ,
                box.maxX,
                box.maxY,
                box.maxZ));

    public static final Codec<Quaterniondc> QUATERNIONDC_CODEC = listOf(Codec.DOUBLE)
        .comapFlatMap(components -> {
            if (components.size() != 4)
                return DataResult
                    .error(() -> "Expected 4 quaternion components [x, y, z, w], got " + components.size());

            var rotation = new Quaterniond(components.get(0), components.get(1), components.get(2), components.get(3));
            double lengthSquared = rotation.lengthSquared();
            if (!Double.isFinite(lengthSquared) || lengthSquared == 0)
                return DataResult.error(() -> "Expected a finite, nonzero rotation");

            return DataResult.success(rotation);
        }, rotation -> List.of(rotation.x(), rotation.y(), rotation.z(), rotation.w()));

    public static final Codec<BlockPos> BLOCK_POS_STRING_CODEC = Codec.STRING.comapFlatMap(
        str -> {
            String[] parts = str.split(" ");
            if (parts.length != 3)
                return DataResult.error(() -> "Invalid BlockPos format: " + str);

            try {
                int x = Integer.parseInt(parts[0]);
                int y = Integer.parseInt(parts[1]);
                int z = Integer.parseInt(parts[2]);
                return DataResult.success(new BlockPos(x, y, z));
            } catch (NumberFormatException e) {
                return DataResult.error(() -> "Invalid BlockPos format: " + str);
            }
        },
        blockPos -> blockPos.getX() + " " + blockPos.getY() + " " + blockPos.getZ());
    public static final Codec<Map<BlockPos, UUID>> BLOCK_POS_TO_UUID_CODEC = Codec.unboundedMap(
        BLOCK_POS_STRING_CODEC, UUIDUtil.CODEC);
    public static final Codec<Character> CHAR_CODEC = Codec.STRING.xmap(s -> s.charAt(0), String::valueOf);
    public static final Codec<Block> BLOCK_CODEC = Codec.STRING.xmap(
        id -> BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)),
        block -> BuiltInRegistries.BLOCK.getKey(block).toString());
    public static final Codec<Vector3d> VECTOR_3D_CODEC = Codec.DOUBLE.listOf().xmap(
        list -> new Vector3d(list.get(0), list.get(1), list.get(2)),
        vec -> List.of(vec.x, vec.y, vec.z));
    public static final MapCodec<OptionalDouble> OPTIONAL_DOUBLE_CODEC = Codec.DOUBLE.optionalFieldOf("value").xmap(
        optional -> OptionalDouble.of(optional.orElse(Double.NaN)),
        value -> value.isPresent() ? Optional.of(value.getAsDouble()) : Optional.empty());

    public static <T> Codec<Set<T>> setOf(Codec<T> codec) {
        return Codec.list(codec).xmap(Sets::newHashSet, Lists::newArrayList);
    }

    public static <T> Codec<Set<T>> setOf(MapCodec<T> codec) {
        return setOf(codec.codec());
    }

    public static <T> Codec<List<T>> listOf(MapCodec<T> codec) {
        return Codec.list(codec.codec());
    }

    public static <T> Codec<List<T>> listOf(Codec<T> codec) {
        return Codec.list(codec);
    }
}
