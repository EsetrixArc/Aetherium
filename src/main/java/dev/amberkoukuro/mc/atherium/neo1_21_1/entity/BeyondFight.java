package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class BeyondFight extends GreatFight {
    private static final int FUSE = 45, ANCHOR_REST = 260, EXPOSED_FOR = 140;

    private final int[] resting = new int[3];
    private final Deque<Vec3> trail = new ArrayDeque<>();
    private final Deque<Vec3> recent = new ArrayDeque<>();
    private Vec3 echo;
    private int marksOut, rewinding;
    private float interrupted;
    private boolean rewound;

    @Override
    BossKit.Style style() {
        return BossKit.Style.BEYOND;
    }

    @Override
    boolean holdsStill() {
        return true;
    }

    @Override
    float weigh(Creature self, DamageSource source, float amount) {
        return exposed > 0 || rewinding > 0 ? amount * 2 : amount * 0.35F;
    }

    @Override
    void felt(Creature self, float amount) {
        if (rewinding > 0) {
            interrupted += amount;
        }
    }

    public Vec3 anchor(ServerLevel level, int i) {
        return spot(level, Math.PI * 2 * i / 3 - Math.PI / 2, 8).add(0, 1.3, 0);
    }

    private Vec3 eye(Creature self) {
        return self.position().add(0, self.getBbHeight() * 0.7, 0);
    }

    @Override
    void movement(Creature self, ServerLevel level) {
        marksOut = 0;
        announce(level, phase == 2 ? "message.atherium.boss.echo" : "message.atherium.boss.unravel");
    }

    @Override
    void act(Creature self, ServerLevel level) {
        for (int i = 0; i < 3; i++) {
            if (resting[i] > 0) {
                resting[i]--;
            }
        }
        hover(self, level);
        if (rewinding > 0) {
            rewind(self, level);
            return;
        }
        if (phase == 3 && !rewound && self.getHealth() < self.getMaxHealth() * 0.2F) {
            rewound = true;
            rewinding = 110;
            interrupted = 0;
            self.setAction(Creature.Action.WINDUP);
            sound(self, SoundEvents.BEACON_DEACTIVATE, 0.5F);
            announce(level, "message.atherium.boss.rewinding");
            return;
        }
        ServerPlayer target = nearest(self, level);
        if (target == null) {
            return;
        }
        recent.add(target.position());
        if (recent.size() > 10) {
            recent.removeFirst();
        }
        if (phase >= 2) {
            echoes(self, level, target);
        }
        int every = phase == 1 ? 80 : phase == 2 ? 68 : 56;
        if (age % every == 20 && exposed == 0) {
            sound(self, SoundEvents.BEACON_POWER_SELECT, 1.6F);
            for (ServerPlayer player : fighters(level)) {
                if (player.isCreative()) {
                    continue;
                }
                aftermath(self, level, player.position());
                if (phase >= 2 && player == target && recent.size() == 10) {
                    Vec3 ahead = player.position().add(player.position().subtract(recent.getFirst()).scale(2.2));
                    if (ahead.distanceToSqr(player.position()) > 4) {
                        aftermath(self, level, ahead);
                    }
                }
            }
        }
    }

    private void aftermath(Creature self, ServerLevel level, Vec3 at) {
        BossKit.KIT.circle(level, style(), at, 2.5, FUSE);
        marksOut++;
        later(FUSE, () -> {
            marksOut--;
            Vec3 from = eye(self);
            int caught = catcher(level, from, at);
            if (caught >= 0) {
                Vec3 anchor = anchor(level, caught);
                resting[caught] = ANCHOR_REST;
                exposed = EXPOSED_FOR;
                self.setAction(Creature.Action.EXPOSED);
                BossKit.KIT.beam(level, style(), from, anchor, 12);
                BossKit.KIT.beam(level, style(), anchor, from, 20);
                BossKit.KIT.burst(level, style(), anchor, 3);
                sound(self, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5F);
                announce(level, "message.atherium.boss.caught");
            } else {
                BossKit.KIT.beam(level, style(), from, at.add(0, 0.2, 0), 10);
                BossKit.KIT.burst(level, style(), at, 2.5);
                strike(self, level, at, 2.5, 12);
            }
        });
    }

    public int catcher(ServerLevel level, Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dz = to.z - from.z, length = dx * dx + dz * dz;
        for (int i = 0; i < 3; i++) {
            Vec3 anchor = anchor(level, i);
            if (resting[i] > 0 || length < 1e-4) {
                continue;
            }
            double along = ((anchor.x - from.x) * dx + (anchor.z - from.z) * dz) / length;
            if (along > 0.1 && along < 0.95 && distance(anchor, from, to) <= 1.4) {
                return i;
            }
        }
        return -1;
    }

    private void hover(Creature self, ServerLevel level) {
        if (age % 160 == 150 && marksOut == 0 && exposed == 0 && rewinding == 0) {
            Vec3 to = spot(level, self.getRandom().nextDouble() * Math.PI * 2, 3 + self.getRandom().nextDouble() * 4);
            BossKit.KIT.burst(level, style(), eye(self), 1.5);
            self.teleportTo(to.x, to.y + 2, to.z);
            sound(self, SoundEvents.ENDERMAN_TELEPORT, 0.6F);
        }
        double height = floor(level, self.getX(), self.getZ()) + (exposed > 0 ? 0.2 : 2);
        self.setPos(self.getX(), self.getY() + Math.clamp(height - self.getY(), -0.12, 0.12), self.getZ());
        ServerPlayer look = nearest(self, level);
        if (look != null) {
            float yaw = (float) Math.toDegrees(Math.atan2(self.getX() - look.getX(), look.getZ() - self.getZ()));
            self.setYRot(yaw);
            self.setYBodyRot(yaw);
        }
    }

    private void echoes(Creature self, ServerLevel level, ServerPlayer target) {
        trail.add(target.position());
        if (trail.size() > 120) {
            echo = trail.removeFirst();
        }
        if (echo != null && age % 36 == 0) {
            BossKit.KIT.beam(level, style(), echo.add(0, 1.2, 0), eye(self), 8);
            self.hurt(self.damageSources().magic(), 8);
        }
    }

    private void rewind(Creature self, ServerLevel level) {
        rewinding--;
        if (interrupted >= 30) {
            rewinding = 0;
            exposed = EXPOSED_FOR;
            self.setAction(Creature.Action.EXPOSED);
            sound(self, SoundEvents.GLASS_BREAK, 0.5F);
            announce(level, "message.atherium.boss.interrupted");
        } else if (rewinding == 0) {
            self.setAction(Creature.Action.IDLE);
            self.setHealth(self.getHealth() + self.getMaxHealth() * 0.25F);
            BossKit.KIT.burst(level, style(), eye(self), 8);
            sound(self, SoundEvents.BEACON_ACTIVATE, 0.5F);
        }
    }

    @Override
    void describe(Creature self, List<Vec3> points, List<Integer> numbers) {
        ServerLevel level = (ServerLevel) self.level();
        for (int i = 0; i < 3; i++) {
            points.add(anchor(level, i));
            numbers.add(resting[i] > 0 ? 1 : 0);
        }
        numbers.add(rewinding > 0 ? 1 : 0);
        if (echo != null && phase >= 2) {
            points.add(echo);
        }
    }
}
