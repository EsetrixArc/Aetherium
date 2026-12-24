package dev.amberkoukuro.mc.atherium.neo1_21_1.client.realm;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Body;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Canvas;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.Xform;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * What someone who holds the seam looks like: a double halo behind the shoulders, broken towers of both
 * realms circling, and after ascension a wing of light from each.
 */
final class FormArt {
    /**
     * @param grown    0 to 1 as the form is taken
     * @param wings    0 to 1 as the ascended wings unfold
     * @param own      the viewer's own body in first person: keep it out of their eyes
     * @param majesty  1 normally, more while an ultimate is cast
     * @param veiled   how solid the halo and wings are: less when they stand between the viewer and the fight
     */
    static void draw(Canvas canvas, Player player, float time, float partial, float grown, float wings, boolean own,
            float majesty, float veiled) {
        if (grown <= 0.01F) {
            return;
        }
        Body body = Body.of(player, partial);
        float open = Xform.out(grown);
        if (!own) {
            halo(canvas, body.point(0, 1.5, -0.45), body.ahead(), time, open * majesty, grown * veiled);
            if (wings > 0.01F) {
                wings(canvas, body, time, Xform.out(wings) * majesty, wings * veiled);
                halo(canvas, body.point(0, 2.35, -0.1), new Vec3(0, 1, 0), -time, 0.34F * wings * majesty,
                        wings * veiled);
            }
        }
        // An orrery of its own: three suns on one tilted path, three moons on another.
        for (int i = 0; i < 6; i++) {
            boolean gold = i % 2 == 0;
            double turn = (gold ? 0.04 : -0.033) * time + i / 2 * Math.PI * 2 / 3;
            // While an ultimate is cast they stand well off, clear of the close shots.
            double reach = (own ? 3.3 : 2.1 + wings * 0.7 + (majesty - 1) * 5) * open;
            float size = (own ? 0.34F : 0.46F) * majesty * (gold ? 1 : 0.86F);
            Vec3 at = orbit(body.origin(), turn, reach, gold, own);
            canvas.solid(gold ? RealmMeshes.SUN : RealmMeshes.MOON, Fx.stand(at, time * 0.04F + i, size, grown),
                    0xFFFFFF, 0.88F);
            canvas.sprite(at, 2.4F * size, Canvas.colour(Fx.colour(gold), 0.45F * grown));
            Vec3 last = at;
            for (int k = 1; k <= 5; k++) {
                Vec3 back = orbit(body.origin(), turn - (gold ? 0.09 : -0.09) * k, reach, gold, own);
                canvas.beam(back, last, 0.09F * (1 - k / 6F), Canvas.colour(Fx.pale(gold), grown * 0.55F * (1 - k / 6F)));
                last = back;
            }
        }
        // Motes: violet rising, gold sinking.
        for (int i = 0; i < 14; i++) {
            boolean gold = i % 2 == 0;
            float life = (time * 0.018F + i * 0.618F) % 1;
            double a = i * 2.399963, reach = 0.6 + (i * 0.37 % 1) * 1.3;
            double y = gold ? 3.2 - life * 3.2 : life * 3.2;
            Vec3 at = body.origin().add(Math.cos(a) * reach, y, Math.sin(a) * reach);
            canvas.sprite(at, 0.14F, Canvas.colour(Fx.pale(gold), grown * (float) Math.sin(life * Math.PI)));
        }
        if (player.onGround()) {
            Vec3 floor = body.origin().add(0, 0.05, 0);
            canvas.seal(Canvas.CIRCLE_INNER, floor, 2.3F * open, time * 0.03F, Fx.DEEP_GOLD, Fx.GOLD, 0.75F * grown);
            canvas.seal(Canvas.CIRCLE_OUTER, floor.add(0, 0.02, 0), 3.3F * open, -time * 0.02F, Fx.DEEP_VIOLET,
                    Fx.VIOLET, 0.6F * grown);
        }
    }

    /** A point on a tilted circle round the caster: the suns lean one way and the moons the other. */
    private static Vec3 orbit(Vec3 feet, double turn, double reach, boolean gold, boolean own) {
        double high = (own ? 0.35 : 1.0) + Math.cos(turn) * reach * (gold ? 0.3 : -0.3);
        return feet.add(Math.cos(turn) * reach, Math.max(0.25, high), Math.sin(turn) * reach);
    }

    /** Two rings turning against each other, with rays between them. */
    static void halo(Canvas canvas, Vec3 centre, Vec3 axis, float time, float size, float alpha) {
        canvas.hoop(centre, axis, 1.3F * size, 0.13F * size, time * 0.02F, Fx.DEEP_GOLD, Fx.GOLD, alpha);
        canvas.hoop(centre, axis, 0.95F * size, 0.1F * size, -time * 0.03F, Fx.DEEP_VIOLET, Fx.VIOLET, alpha);
        Vec3 n = axis.normalize();
        Vec3 u = n.cross(Math.abs(n.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).normalize(), v = n.cross(u);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16 + time * 0.012;
            Vec3 way = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            float far = (i % 4 == 0 ? 2.15F : i % 2 == 0 ? 1.8F : 1.55F) * size;
            canvas.beam(centre.add(way.scale(1.36 * size)), centre.add(way.scale(far)), 0.14F * size,
                    Canvas.colour(Fx.PALE_GOLD, alpha * 0.85F));
        }
        canvas.sprite(centre, 2.4F * size, Canvas.colour(Fx.GOLD, alpha * 0.2F));
    }

    /** Feathers of light, gold from the right shoulder and violet from the left. */
    private static void wings(Canvas canvas, Body body, float time, float size, float alpha) {
        for (int s : new int[] {-1, 1}) {
            boolean gold = s > 0;
            Vec3 root = body.point(s * 0.18, 1.35, -0.32);
            for (int i = 0; i < 6; i++) {
                double a = 0.42 + i * 0.34 + Math.sin(time * 0.09 - i * 0.35) * 0.09 * (1 + i * 0.2);
                float length = (4.6F - i * 0.5F) * size;
                Vec3 way = body.dir(s * Math.sin(a), Math.cos(a), -0.32 - i * 0.03).normalize();
                Vec3 across = way.cross(body.ahead()).normalize().scale((0.34 - i * 0.02) * size);
                Vec3 from = root.add(way.scale(0.25)), shoulder = from.add(way.scale(length * 0.35)),
                        tip = from.add(way.scale(length)).add(0, -length * 0.08, 0);
                int bright = Canvas.colour(Fx.pale(gold), alpha * 0.55F), mid = Canvas.colour(Fx.colour(gold),
                        alpha * 0.4F), none = Canvas.colour(Fx.colour(gold), 0);
                for (Vec3 half : new Vec3[] {across, across.scale(-1)}) {
                    canvas.quad(from, from, shoulder.add(half), shoulder, bright, bright, none, mid);
                    canvas.quad(shoulder, shoulder.add(half), tip, tip, mid, none, none, none);
                    canvas.veil(from, from, shoulder.add(half), shoulder, Canvas.colour(Fx.deep(gold), alpha * 0.75F),
                            Canvas.colour(Fx.deep(gold), alpha * 0.75F), Canvas.colour(Fx.deep(gold), 0),
                            Canvas.colour(Fx.deep(gold), alpha * 0.6F));
                    canvas.veil(shoulder, shoulder.add(half), tip, tip, Canvas.colour(Fx.deep(gold), alpha * 0.6F),
                            Canvas.colour(Fx.deep(gold), 0), Canvas.colour(Fx.deep(gold), 0),
                            Canvas.colour(Fx.deep(gold), 0));
                }
                canvas.beam(from, tip, 0.1F * size, Canvas.colour(Fx.WHITE, alpha * 0.55F));
            }
            canvas.sprite(root, 1.1F * size, Canvas.colour(Fx.pale(gold), alpha * 0.5F));
        }
    }

    private FormArt() {}
}
