package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public record Arena(BlockPos centre, Direction back) {
    public static final double WARD_INNER = 10, WARD_OUTER = 11;
    public static final int WARD_HEIGHT = 12;
    public static final int TREE_Z = 29;
    public static final int THRONE_Y = 5, THRONE_Z = 34;
    public static final Grave[] COURT = {
            new Grave("aldric", "Sir Aldric", "the Shield", -4, -8), new Grave("maud", "Maud Vey", "the Arrow", 4, -8),
            new Grave("tomas", "Old Tomas", "the Axe", -8, -4), new Grave("ysolde", "Lady Ysolde", "the Candle", 8, -4),
            new Grave("perrin", "Perrin", "the Bell", -8, 4), new Grave("hawise", "Hawise", "the Quill", 8, 4),
            new Grave("odo", "Brother Odo", "the Keys", -4, 8), new Grave("wren", "Little Wren", "the Cup", 4, 8)};

    public Vec3 grave(int index) {
        return at(COURT[index].x(), 0, COURT[index].z());
    }

    public Vec3 at(double x, double y, double z) {
        Direction right = back.getClockWise();
        return new Vec3(centre.getX() + 0.5 + right.getStepX() * x + back.getStepX() * z, centre.getY() + y,
                centre.getZ() + 0.5 + right.getStepZ() * x + back.getStepZ() * z);
    }

    public Vec3 local(Vec3 world) {
        Direction right = back.getClockWise();
        double dx = world.x - centre.getX() - 0.5, dz = world.z - centre.getZ() - 0.5;
        return new Vec3(dx * right.getStepX() + dz * right.getStepZ(), world.y - centre.getY(),
                dx * back.getStepX() + dz * back.getStepZ());
    }

    public double radius(Vec3 world) {
        Vec3 p = local(world);
        return Math.hypot(p.x, p.z);
    }

    public boolean warns(Vec3 world) {
        Vec3 p = local(world);
        return Math.abs(p.x) <= 5 && p.z >= 12 && p.z <= 22 && p.y >= -1 && p.y <= 14 && !inTrunk(world);
    }

    public boolean inTrunk(Vec3 world) {
        Vec3 p = local(world);
        return Math.hypot(p.x, p.z - TREE_Z) <= 8.2 && p.y >= 3 && p.y <= 15;
    }

    public void push(Entity entity) {
        Vec3 now = local(entity.position());
        if (now.y < -3 || now.y > 20) {
            return;
        }
        double r = Math.hypot(now.x, now.z);
        boolean inside = radius(new Vec3(entity.xo, entity.yo, entity.zo)) <= WARD_INNER + 0.7;
        if (r < 0.01 || inside && r < WARD_INNER - 0.7 || !inside && r > WARD_INNER + 2.5) {
            return;
        }
        Vec3 out = at(now.x / r, now.y, now.z / r).subtract(at(0, now.y, 0));
        double limit = inside ? WARD_INNER + 0.2 : WARD_INNER + 1.4;
        if (inside ? r > limit : r < limit) {
            entity.setPos(at(now.x / r * limit, now.y, now.z / r * limit));
        }
        Vec3 velocity = entity.getDeltaMovement();
        double towards = velocity.dot(out) * (inside ? 1 : -1);
        if (towards > 0) {
            velocity = velocity.subtract(out.scale(velocity.dot(out)));
        }
        entity.setDeltaMovement(velocity.add(out.scale(inside ? -0.06 : 0.09)));
        entity.hurtMarked = !(entity instanceof Player);
    }

    public record Grave(String id, String name, String role, int x, int z) {
    }
}
