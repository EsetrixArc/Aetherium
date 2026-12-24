package dev.amberkoukuro.mc.atherium.neo1_21_1.client.sword;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import net.minecraft.world.phys.Vec3;

/** The camera work of the two ultimates. */
final class SwordScenes {
    /** Heavenfall: round the caster, up after the swords, then wide to watch them land. */
    static Cutscene.Script heavenfall(Cue cue) {
        Vec3 a = cue.origin();
        Vec3 c = a;
        if (!cue.points().isEmpty()) {
            c = Vec3.ZERO;
            for (Vec3 point : cue.points()) {
                c = c.add(point.scale(1.0 / cue.points().size()));
            }
        }
        double spread = 0;
        for (Vec3 point : cue.points()) {
            spread = Math.max(spread, point.subtract(c).horizontalDistance());
        }
        // Face the middle of where they will land, or the way they were looking if that is underfoot.
        Vec3 flat = c.subtract(a).multiply(1, 0, 1);
        var script = flat.lengthSqr() < 4 ? Cutscene.Script.facing(cue.yaw()) : new Cutscene.Script(flat);
        return script
                .shot(18, a, -6, 3, 2.5, a.add(0, 1.6, 0))
                .shot(40, a, -3.4, -4.6, 1, a.add(0, 6, 0))
                .shot(60, a, -9, -1, 3, c.add(0, 27, 0))
                .shot(86, c, -(spread + 27), 9, 14, c.add(0, 18, 0))
                .shot(112, c, -(spread + 21), 1, 16, c.add(0, 6, 0))
                .shot(138, c, -(spread + 23), -7, 18, c.add(0, 3, 0))
                .shot(166, a, -8, -2, 5, c.add(0, 4, 0));
    }

    /** Myriad Return opening: a sweep round the ring as the swords plant. */
    static Cutscene.Script domain(Cue cue) {
        Vec3 a = cue.origin();
        var script = Cutscene.Script.facing(cue.yaw());
        return script
                .shot(12, a, -8, -1, 6, a.add(0, 1.5, 0))
                .shot(28, a, -1, 14, 12, a.add(0, 1, 0))
                .shot(40, a, 10, 9, 8, a.add(0, 1, 0))
                .shot(Swords.DOMAIN_INTRO, a, -5, 0, 3, a.add(script.ahead().scale(6)).add(0, 1, 0));
    }

    private SwordScenes() {}
}
