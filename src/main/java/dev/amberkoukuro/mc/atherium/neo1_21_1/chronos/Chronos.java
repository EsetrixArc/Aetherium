package dev.amberkoukuro.mc.atherium.neo1_21_1.chronos;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Stasis;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Chronos extends SpellKit {
    public static final Chronos KIT = new Chronos();

    public static final String CAST_CUE = "cast", CATCH_CUE = "catch", RESUME_CUE = "resume";
    public static final int WIND = 30, STOPPED = 160;
    public static final double RADIUS = 24;
    private final Map<UUID, Moment> moments = new HashMap<>();

    private Chronos() {
        super("chronos");
    }

    public static void use(ServerPlayer player) {
        KIT.stop(player);
    }

    public static boolean running(ServerPlayer player) {
        return KIT.moments.containsKey(player.getUUID());
    }

    private static int[] ids(Collection<Integer> ids) {
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override
    public List<ChronosAbility> abilities() {
        return List.of(ChronosAbility.values());
    }

    @Override
    protected Config.Tuning tuning() {
        return Config.CHRONOS;
    }

    private void stop(ServerPlayer player) {
        if (player.isSpectator() || moments.containsKey(player.getUUID())
                || !tryCast(player, ChronosAbility.FROZEN_WORLD)) {
            return;
        }
        Moment m = new Moment(player.position(), now(player), player.level().dimension());
        moments.put(player.getUUID(), m);
        broadcast(player, Cue.of(CAST_CUE).at(m.centre).yaw(player.getYRot()));
        sound(player, m.centre, SoundEvents.BEACON_POWER_SELECT, 2);
        later(player, WIND, owner -> sound(owner, m.centre, SoundEvents.BELL_BLOCK, 3));
        status(player);
    }

    @Override
    public void tick(ServerPlayer player) {
        Moment m = moments.get(player.getUUID());
        if (m == null) {
            return;
        }
        if (m.dimension != player.level().dimension()) {
            end(player);
            return;
        }
        long age = now(player) - m.start;
        if (age >= WIND + STOPPED) {
            resume(player, m);
        } else if (age >= WIND) {
            List<Integer> caught = m.field.tick(player);
            if (!caught.isEmpty()) {
                broadcast(player, Cue.of(CATCH_CUE).at(m.centre).entities(ids(caught)));
            }
        }
    }

    private void resume(ServerPlayer player, Moment m) {
        moments.remove(player.getUUID());
        int[] held = ids(m.field.held());
        var level = player.server.getLevel(m.dimension);
        if (level != null) {
            m.field.release(level);
        }
        broadcast(player, Cue.of(RESUME_CUE).at(m.centre).entities(held));
        sound(player, m.centre, SoundEvents.BEACON_DEACTIVATE, 3);
    }

    @Override
    public void end(ServerPlayer player) {
        Moment m = moments.get(player.getUUID());
        if (m != null) {
            resume(player, m);
        }
    }

    @Override
    public void show(ServerPlayer viewer, ServerPlayer owner) {
        Moment m = moments.get(owner.getUUID());
        if (m != null) {
            send(viewer, owner, Cue.of(CAST_CUE).at(m.centre).age(now(owner) - m.start));
            send(viewer, owner, Cue.of(CATCH_CUE).at(m.centre).entities(ids(m.field.held())));
        }
    }

    @Override
    public void reset() {
        moments.clear();
    }

    @Override
    public void refresh(ServerPlayer player) {
        status(player);
    }

    private static final class Moment {
        final Vec3 centre;
        final long start;
        final ResourceKey<Level> dimension;
        final Stasis.Field field;

        Moment(Vec3 centre, long start, ResourceKey<Level> dimension) {
            this.centre = centre;
            this.start = start;
            this.dimension = dimension;
            this.field = new Stasis.Field(centre, RADIUS);
        }
    }
}
