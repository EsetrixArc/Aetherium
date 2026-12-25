package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public record Cue(ResourceLocation kit, String name, int caster, Vec3 origin, List<Vec3> points, int[] entities,
                  int value, int age, int duration, float yaw, boolean camera) implements CustomPacketPayload {
    public static final Type<Cue> TYPE = new Type<>(Atherium.id("spell_cue"));
    public static final StreamCodec<FriendlyByteBuf, Cue> CODEC = StreamCodec.of((b, c) -> {
        b.writeResourceLocation(c.kit);
        b.writeUtf(c.name);
        b.writeVarInt(c.caster);
        b.writeVec3(c.origin);
        b.writeCollection(c.points, FriendlyByteBuf::writeVec3);
        b.writeVarIntArray(c.entities);
        b.writeVarInt(c.value);
        b.writeVarInt(c.age);
        b.writeVarInt(c.duration);
        b.writeFloat(c.yaw);
        b.writeBoolean(c.camera);
    }, b -> new Cue(b.readResourceLocation(), b.readUtf(), b.readVarInt(), b.readVec3(),
            b.readList(FriendlyByteBuf::readVec3), b.readVarIntArray(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
            b.readFloat(), b.readBoolean()));

    public static Builder of(String name) {
        return new Builder(name);
    }

    @Override
    public Type<Cue> type() {
        return TYPE;
    }

    public Vec3 point(int i) {
        return i < points.size() ? points.get(i) : origin;
    }

    public int entity(int i) {
        return i < entities.length ? entities[i] : -1;
    }

    public static final class Builder {
        private final String name;
        private Vec3 origin = Vec3.ZERO;
        private List<Vec3> points = List.of();
        private int[] entities = {};
        private int value, age, duration;
        private float yaw;

        private Builder(String name) {
            this.name = name;
        }

        public Builder at(Vec3 origin) {
            this.origin = origin;
            return this;
        }

        public Builder points(List<Vec3> points) {
            this.points = points;
            return this;
        }

        public Builder points(Vec3... points) {
            return points(List.of(points));
        }

        public Builder entities(int... ids) {
            this.entities = ids;
            return this;
        }

        public Builder value(int value) {
            this.value = value;
            return this;
        }

        public Builder age(long ticks) {
            this.age = (int) ticks;
            return this;
        }

        public Builder duration(int ticks) {
            this.duration = ticks;
            return this;
        }

        public Builder yaw(float yaw) {
            this.yaw = yaw;
            return this;
        }

        Cue build(ResourceLocation kit, int caster, boolean camera) {
            return new Cue(kit, name, caster, origin, points, entities, value, age, duration, yaw, camera);
        }
    }
}
