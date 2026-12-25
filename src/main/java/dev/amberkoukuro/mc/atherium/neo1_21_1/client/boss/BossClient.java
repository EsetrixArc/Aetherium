package dev.amberkoukuro.mc.atherium.neo1_21_1.client.boss;

import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.ClientKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.BossKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import net.minecraft.util.Mth;

public final class BossClient extends ClientKit {
    public static final BossClient KIT = new BossClient();

    private BossClient() {
        super(BossKit.KIT);
    }

    static BossKit.Style style(int ordinal) {
        BossKit.Style[] all = BossKit.Style.values();
        return all[Mth.clamp(ordinal, 0, all.length - 1)];
    }

    @Override
    public void cue(Cue cue) {
        switch (cue.name()) {
            case BossKit.WARN -> effects.add(new Telegraph(cue));
            case BossKit.WAVE -> effects.add(new Blows.Wave(cue));
            case BossKit.BEAM -> effects.add(new Blows.Beam(cue));
            case BossKit.BURST -> effects.add(new Blows.Burst(cue));
            case BossKit.STATE -> {
                Arena arena = effects.get("arena", cue.entity(0));
                if (arena == null) {
                    arena = new Arena(cue);
                    effects.put("arena", cue.entity(0), arena);
                }
                arena.hear(cue);
            }
            case BossKit.END -> {
                Arena arena = effects.get("arena", cue.entity(0));
                if (arena != null) {
                    arena.end();
                }
            }
            case BossKit.METEOR -> effects.add(LeviathanFx.meteor(cue));
            case BossKit.GATHER -> effects.add(LeviathanFx.gather(cue));
            case BossKit.BREATH -> effects.add(LeviathanFx.breath(cue));
            case BossKit.FIELD -> effects.add(LeviathanFx.field(cue));
            case BossKit.PULL -> effects.add(LeviathanFx.pull(cue));
            case BossKit.SKY -> effects.add(LeviathanFx.sky(cue));
            case BossKit.HEART -> effects.add(LeviathanFx.heart(cue));
            case BossKit.SINGULARITY -> effects.add(LeviathanLateFx.singularity(cue));
            case BossKit.RIFT -> effects.add(LeviathanLateFx.rift(cue));
            case BossKit.TENDRIL -> effects.add(LeviathanLateFx.tendril(cue));
            case BossKit.LASH -> effects.add(LeviathanLateFx.lash(cue));
            case BossKit.LINK -> effects.add(LeviathanLateFx.link(cue));
            case BossKit.STARS -> effects.add(LeviathanLateFx.stars(cue));
            case BossKit.VOIDS -> effects.add(LeviathanLateFx.voids(cue));
            case BossKit.HORIZON -> effects.add(LeviathanLateFx.horizon(cue));
            case BossKit.MARK -> effects.add(LeviathanLateFx.mark(cue));
            case BossKit.SKYBEAM -> effects.add(LeviathanLateFx.skybeam(cue));
            case BossKit.IMPLODE -> effects.add(LeviathanLateFx.implode(cue));
            case BossKit.SHATTER -> effects.add(LeviathanLateFx.shatter(cue));
            case BossKit.ECLIPSE -> effects.add(LeviathanLateFx.eclipse(cue));
            case BossKit.FRAGMENT -> effects.add(LeviathanLateFx.fragment(cue));
            case BossKit.HUSH -> LeviathanLateFx.hush();
            case BossKit.ARRIVE -> Scenes.arrive(this, cue);
            case BossKit.DEATH -> Scenes.death(this, cue);
            default -> {
            }
        }
    }
}
