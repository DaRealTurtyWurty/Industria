package dev.turtywurty.industria.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.*;

import java.lang.Math;
import java.util.OptionalDouble;
import java.util.function.Consumer;

public record OrientedBox(Vec3 center, Vec3 halfExtents, Quaterniondc rotation) {
    public static final Codec<OrientedBox> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Vec3.CODEC.fieldOf("center").forGetter(OrientedBox::center),
        Vec3.CODEC.fieldOf("half_extents").forGetter(OrientedBox::halfExtents),
        ExtraCodecs.QUATERNIONDC_CODEC.fieldOf("rotation").forGetter(OrientedBox::rotation))
        .apply(instance, OrientedBox::new));

    public OrientedBox {
        if (!center.isFinite() || !halfExtents.isFinite()
            || halfExtents.x < 0 || halfExtents.y < 0 || halfExtents.z < 0)
            throw new IllegalArgumentException("Expected a finite center and finite, nonnegative half-extents");

        double lengthSquared = rotation.lengthSquared();
        if (!Double.isFinite(lengthSquared) || lengthSquared == 0)
            throw new IllegalArgumentException("Expected a finite, nonzero rotation");

        rotation = new Quaterniond(rotation).normalize();
    }

    public Quaterniondc rotation() {
        return new Quaterniond(this.rotation);
    }

    public OrientedBox project(Direction facing) {
        Quaterniond yaw = new Quaterniond().rotationY(Math.atan2(facing.getStepX(), facing.getStepZ()));
        Vector3d projected = yaw.transform(new Vector3d(center.x, center.y, center.z));
        return new OrientedBox(new Vec3(projected.x + 0.5, projected.y, projected.z + 0.5),
            halfExtents, yaw.mul(rotation));
    }

    public AABB enclosingBounds() {
        var min = new Vector3d();
        var max = new Vector3d();
        new Matrix4d().translation(center.x, center.y, center.z).rotate(rotation)
            .transformAab(-halfExtents.x, -halfExtents.y, -halfExtents.z,
                halfExtents.x, halfExtents.y, halfExtents.z, min, max);
        return new AABB(min.x, min.y, min.z, max.x, max.y, max.z);
    }

    public void forEachOccupiedCell(Consumer<BlockPos> consumer) {
        var x = new Vector3d(1, 0, 0);
        var y = new Vector3d(0, 1, 0);
        var z = new Vector3d(0, 0, 1);
        Vector3d boxX = rotation.transform(new Vector3d(x));
        Vector3d boxY = rotation.transform(new Vector3d(y));
        Vector3d boxZ = rotation.transform(new Vector3d(z));
        var boxCenter = new Vector3d(center.x, center.y, center.z);
        var boxHalf = new Vector3d(halfExtents.x, halfExtents.y, halfExtents.z);
        var cellHalf = new Vector3d(0.5 - 1e-6);
        var cellCenter = new Vector3d();
        for (BlockPos cell : BlockPos.betweenClosed(enclosingBounds())) {
            cellCenter.set(cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5);
            if (Intersectiond.testObOb(cellCenter, x, y, z, cellHalf, boxCenter, boxX, boxY, boxZ, boxHalf)) {
                consumer.accept(cell.immutable());
            }
        }
    }

    public Vec3 corner(int index) {
        Vector3d corner = rotation.transform(new Vector3d(
            (index & 1) == 0 ? -halfExtents.x : halfExtents.x,
            (index & 2) == 0 ? -halfExtents.y : halfExtents.y,
            (index & 4) == 0 ? -halfExtents.z : halfExtents.z));
        return center.add(corner.x, corner.y, corner.z);
    }

    public Direction faceAt(Vec3 point) {
        Vector3d local = rotation
            .transformInverse(new Vector3d(point.x - center.x, point.y - center.y, point.z - center.z));
        double dx = Math.abs(halfExtents.x - Math.abs(local.x));
        double dy = Math.abs(halfExtents.y - Math.abs(local.y));
        double dz = Math.abs(halfExtents.z - Math.abs(local.z));
        var normal = new Vector3d();
        if (dx <= dy && dx <= dz) {
            normal.x = Math.copySign(1, local.x);
        } else if (dy <= dz) {
            normal.y = Math.copySign(1, local.y);
        } else {
            normal.z = Math.copySign(1, local.z);
        }

        rotation.transform(normal);
        return Direction.getApproximateNearest(normal.x, normal.y, normal.z);
    }

    public OptionalDouble clip(Vec3 start, Vec3 end) {
        if (!start.isFinite() || !end.isFinite())
            return OptionalDouble.empty();

        var origin = new Vector3d(start.x - center.x, start.y - center.y, start.z - center.z);
        var delta = new Vector3d(end.x - start.x, end.y - start.y, end.z - start.z);
        rotation.transformInverse(origin);
        rotation.transformInverse(delta);

        double enter = 0;
        double leave = 1;
        var extents = new Vector3d(halfExtents.x, halfExtents.y, halfExtents.z);
        for (int axis = 0; axis < 3; axis++) {
            double position = origin.get(axis);
            double step = delta.get(axis);
            double extent = extents.get(axis);
            if (step == 0) {
                if (Math.abs(position) > extent)
                    return OptionalDouble.empty();

                continue;
            }

            double first = (-extent - position) / step;
            double second = (extent - position) / step;
            enter = Math.max(enter, Math.min(first, second));
            leave = Math.min(leave, Math.max(first, second));
            if (enter > leave)
                return OptionalDouble.empty();
        }

        return OptionalDouble.of(enter);
    }
}
