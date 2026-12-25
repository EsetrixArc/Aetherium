package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Cutscene;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

final class RealmScenes {
    private static final double LIFT = 11;

    private RealmScenes() {
    }

    static Cutscene.Script ascend(Cue cue) {
        Vec3 a = cue.origin();
        var script = Cutscene.Script.facing(cue.yaw());
        return script.title(Realms.ASCENSION_BURST, Component.translatable("ability.atherium.dual_ascension"), 0xFFE6B0)
                .shot(9, a, 3.4, 2.2, 0.4, a.add(0, 1.8, 0)).lens(52).tilt(-4)
                .shot(Realms.ASCENSION_BURST, a, 4.6, -1.4, 0.9, a.add(0, 2, 0)).lens(56)
                .shot(Realms.ASCENSION_BURST + 8, a, 10, -2, 3.5, a.add(0, 2.2, 0)).lens(86)
                .shot(Realms.ASCENSION_CAST - 6, a, -6.5, 1.5, 2.8, a.add(script.ahead().scale(4)).add(0, 1.6, 0)).lens(70);
    }

    static Cutscene.Script collapse(Cue cue) {
        Vec3 c = cue.origin(), p = cue.point(0);
        Vec3 flat = c.subtract(p).multiply(1, 0, 1);
        var script = flat.lengthSqr() < 4 ? Cutscene.Script.facing(cue.yaw()) : new Cutscene.Script(flat);
        Vec3 aloft = p.add(0, LIFT, 0);
        int shut = CollapseVisual.SHUT, crush = Realms.COLLAPSE_CRUSH, impact = Realms.COLLAPSE_IMPACT;
        return script.title(16, Component.translatable("ability.atherium.realm_collapse"), 0xFFD27A)
                .shot(16, p, 4.5, 3, 0.8, p.add(0, 3.5, 0)).lens(55)
                .shot(32, p, 6, -3, 5, aloft).lens(62).tilt(3)
                .cut(34, p, -26, 8, LIFT + 4, c.add(0, 8, 0)).lens(76)
                .shot(54, p, -38, 5, LIFT + 9, c.add(0, 12, 0)).lens(68)
                .cut(56, c, -92, 0, 36, c.add(0, 14, 0)).lens(82)
                .shot(shut - 6, c, -70, 0, 24, c.add(0, 13, 0)).lens(72)
                .shot(shut + 7, c, -66, 0, 22, c.add(0, 13, 0)).lens(68)
                .cut(shut + 8, c, -21, 0, 3.5, c.add(0, 9, 0)).lens(90).tilt(-6)
                .shot(122, c, -16, 0, 2.4, c.add(0, 13, 0)).lens(82).tilt(-3)
                .shot(146, c, -9, 4, 1.8, c.add(0, 25, 0)).lens(68)
                .shot(crush + 2, c, -8, 4, 1.8, c.add(0, 25, 0)).lens(58)
                .cut(crush + 3, c, -84, 24, 30, c.add(0, 9, 0)).lens(76)
                .shot(impact - 2, c, -62, 16, 22, c.add(0, 6, 0)).lens(70)
                .shot(impact + 8, c, -68, 18, 24, c.add(0, 8, 0)).lens(92)
                .shot(impact + 40, c, -80, -28, 34, c.add(0, 8, 0)).lens(74)
                .cut(Realms.COLLAPSE_LENGTH - 40, p, -16, -4, LIFT + 8, c.add(0, 5, 0)).lens(66)
                .shot(Realms.COLLAPSE_LENGTH - 8, p, -7, 0, LIFT + 3.5, c.add(0, 3, 0)).lens(70);
    }

    static Cutscene.Script zeroHour(Cue cue) {
        Vec3 p = cue.origin(), w = cue.point(0);
        var script = new Cutscene.Script(w);
        Vec3 clock = p.add(w.scale(ZeroHourVisual.CLOCK_AHEAD)).add(0, ZeroHourVisual.CLOCK_HIGH, 0);
        int sweep = ZeroHourVisual.SWEEP, swept = ZeroHourVisual.SWEPT, cut = Realms.ZERO_CUT;
        return script.title(cut + 14, Component.translatable("ability.atherium.zero_hour"), 0xD8C0FF)
                .shot(14, p, 2.4, 0.9, 1.55, p.add(0, 1.45, 0)).lens(42)
                .shot(28, p, 1.8, 0.55, 1.7, p.add(0, 1.55, 0)).lens(36)
                .cut(30, p, -14, 0, 16, p.add(w.scale(14))).lens(76)
                .shot(46, p, -22, 0, 30, p.add(w.scale(18))).lens(68)
                .cut(48, p, -7, 2.4, 2.6, clock).lens(52).tilt(-3)
                .shot(68, p, -11, 1.8, 4.5, clock.add(0, -7, 0)).lens(58)
                .cut(70, p, -20, -18, 18, p.add(w.scale(16))).lens(74)
                .shot(sweep, p, -16, -7, 28, p.add(w.scale(19))).lens(70)
                .shot(swept, p, -10, 0, 40, p.add(w.scale(23))).lens(66)
                .cut(swept + 1, p, -9, -1.4, 2.6, clock.add(0, -5, 0)).lens(48).tilt(4)
                .shot(cut + 4, p, -11, -1, 3, clock.add(0, -6, 0)).lens(52).tilt(4)
                .shot(cut + 36, p, -22, 12, 15, p.add(w.scale(24)).add(0, 7, 0)).lens(84)
                .cut(Realms.ZERO_LENGTH - 36, p, -10, 3, 5, p.add(w.scale(16)).add(0, 2, 0)).lens(62)
                .shot(Realms.ZERO_LENGTH - 8, p, -6, 1, 3.2, p.add(w.scale(16)).add(0, 2, 0)).lens(68);
    }
}
