package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class BossKit extends SpellKit {
    public static final BossKit KIT = new BossKit();
    public static final int CIRCLE = 0, LINE = 1, SQUARE = 2;
    public static final String WARN = "warn", WAVE = "wave", BEAM = "beam", BURST = "burst", STATE = "state",
            END = "end", ARRIVE = "arrive", DEATH = "death";
    public static final String METEOR = "meteor", GATHER = "gather", BREATH = "breath", FIELD = "field",
            PULL = "pull", SKY = "sky",
            HEART = "heart";
    public static final String SINGULARITY = "singularity", RIFT = "rift", TENDRIL = "tendril", LASH = "lash",
            LINK = "link", STARS = "stars", VOIDS = "voids", HORIZON = "horizon", MARK = "mark",
            SKYBEAM = "skybeam", IMPLODE = "implode", SHATTER = "shatter", ECLIPSE = "eclipse",
            FRAGMENT = "fragment", HUSH = "hush";
    private BossKit() {
        super("boss");
    }

    void near(ServerLevel level, Vec3 at, Cue.Builder cue) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.position().distanceToSqr(at) < 96 * 96) {
                send(viewer, viewer, cue);
            }
        }
    }

    void warn(ServerLevel level, Style style, int shape, Vec3 a, Vec3 b, double size, int ticks) {
        near(level, a, Cue.of(WARN).at(a).points(a, b).value(style.ordinal())
                .entities(shape, (int) (size * 100)).duration(ticks));
    }

    void circle(ServerLevel level, Style style, Vec3 at, double radius, int ticks) {
        warn(level, style, CIRCLE, at, at, radius, ticks);
    }

    void line(ServerLevel level, Style style, Vec3 from, Vec3 to, double half, int ticks) {
        warn(level, style, LINE, from, to, half, ticks);
    }

    void wave(ServerLevel level, Style style, Vec3 at, double speed, double reach) {
        near(level, at, Cue.of(WAVE).at(at).value(style.ordinal())
                .entities((int) (speed * 1000), (int) (reach * 100)).duration((int) (reach / speed)));
    }

    void beam(ServerLevel level, Style style, Vec3 from, Vec3 to, int ticks) {
        near(level, to, Cue.of(BEAM).at(from).points(from, to).value(style.ordinal()).duration(ticks));
    }

    void burst(ServerLevel level, Style style, Vec3 at, double radius) {
        near(level, at, Cue.of(BURST).at(at).value(style.ordinal()).entities((int) (radius * 100)));
    }

    void meteor(ServerLevel level, Vec3 at, int ticks) {
        near(level, at, Cue.of(METEOR).at(at).duration(ticks));
    }

    void gather(ServerLevel level, Entity head, int ticks) {
        near(level, head.position(), Cue.of(GATHER).at(head.position()).entities(head.getId()).duration(ticks));
    }

    void breath(ServerLevel level, Vec3 mouth, Vec3 a, Vec3 b, int ticks) {
        near(level, a, Cue.of(BREATH).at(mouth).points(mouth, a, b).duration(ticks));
    }

    void field(ServerLevel level, Vec3 a, Vec3 b, double half, int ticks) {
        near(level, a, Cue.of(FIELD).at(a).points(a, b).value((int) (half * 100)).duration(ticks));
    }

    void pull(ServerLevel level, Vec3 centre, Entity head, int ticks) {
        near(level, centre, Cue.of(PULL).at(centre).entities(head.getId()).duration(ticks));
    }

    void heart(ServerLevel level, Entity head, int ticks) {
        near(level, head.position(), Cue.of(HEART).at(head.position()).entities(head.getId()).duration(ticks));
    }

    void singularity(ServerLevel level, Vec3 at, int ticks) {
        near(level, at, Cue.of(SINGULARITY).at(at).duration(ticks));
    }

    void rift(ServerLevel level, Vec3 a, Vec3 b, int ticks, int fire) {
        near(level, a, Cue.of(RIFT).at(a).points(a, b).value(fire).duration(ticks));
    }

    void tendril(ServerLevel level, Vec3 base, int ticks) {
        near(level, base, Cue.of(TENDRIL).at(base).duration(ticks));
    }

    void lash(ServerLevel level, Vec3 centre, double from) {
        near(level, centre, Cue.of(LASH).at(centre).value((int) (from * 1000))
                .duration(LeviathanFight.LASH_WARN + LeviathanFight.LASH_TICKS + 10));
    }

    void link(ServerLevel level, Entity light, Entity head, int ticks) {
        near(level, light.position(), Cue.of(LINK).at(light.position()).entities(light.getId(), head.getId())
                .duration(ticks));
    }

    void stars(ServerLevel level, Vec3 centre, int count, double base, int freeze, int ticks) {
        near(level, centre, Cue.of(STARS).at(centre).entities(count, (int) (base * 1000), freeze).duration(ticks));
    }

    void voids(ServerLevel level, Vec3 centre, List<Vec3> squares, double half, int ticks) {
        near(level, centre, Cue.of(VOIDS).at(centre).points(List.copyOf(squares)).value((int) (half * 100))
                .duration(ticks));
    }

    void horizon(ServerLevel level, Entity core, Vec3 centre, double floor, double outer, int ticks) {
        near(level, centre, Cue.of(HORIZON).at(new Vec3(centre.x, floor, centre.z)).entities(core.getId(),
                (int) (outer * 100)).duration(ticks));
    }

    void mark(ServerLevel level, Entity marked, int ticks) {
        near(level, marked.position(), Cue.of(MARK).at(marked.position()).entities(marked.getId()).duration(ticks));
    }

    void skybeam(ServerLevel level, Vec3 at, double radius, int ticks) {
        near(level, at, Cue.of(SKYBEAM).at(at).value((int) (radius * 100)).duration(ticks));
    }

    void implode(ServerLevel level, Entity core, Vec3 under, int ticks) {
        near(level, under, Cue.of(IMPLODE).at(under).entities(core.getId()).duration(ticks));
    }

    void shatter(ServerLevel level, Entity head, int ticks) {
        near(level, head.position(), Cue.of(SHATTER).at(head.position()).entities(head.getId()).duration(ticks));
    }

    void eclipse(ServerLevel level, Vec3 centre, Entity core, int ticks) {
        near(level, centre, Cue.of(ECLIPSE).at(centre).entities(core.getId()).duration(ticks));
    }

    void fragment(ServerLevel level, Entity piece, int ticks) {
        near(level, piece.position(), Cue.of(FRAGMENT).at(piece.position()).entities(piece.getId()).duration(ticks));
    }

    void hush(ServerLevel level, Vec3 centre) {
        near(level, centre, Cue.of(HUSH).at(centre));
    }

    void sky(ServerLevel level, Vec3 centre, int ticks) {
        near(level, centre, Cue.of(SKY).at(centre).duration(ticks));
    }

    public enum Style {
        SLEEPER(0x3CF0D8, 0x06454C), BEYOND(0xC4ACFF, 0x2C1A66), ARCHITECT(0xFFF4DC, 0x6A6478),
        MOTHER(0xFF5C7C, 0x4A0818), STAG(0xFFE45A, 0x3A3468), CARAVAN(0xF2E6C8, 0x4A3A26),
        DEVOURER(0x80CCFF, 0x0C2A5C), LEVIATHAN(0x9FD8FF, 0x2A1262);

        public final int bright, deep;

        Style(int bright, int deep) {
            this.bright = bright;
            this.deep = deep;
        }
    }
}
