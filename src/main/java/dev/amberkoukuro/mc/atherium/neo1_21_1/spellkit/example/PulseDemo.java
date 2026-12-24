package dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.example;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModSounds;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Cue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The smallest complete spell, to copy when starting a new one: a short cutscene, a circle, and a burst
 * that hurts enemies standing in it. Cast with {@code /atherium spellkit demo}. Its look is
 * {@code client.spellkit.example.PulseDemoClient}. It has no item, and nothing in the game gives it.
 */
public final class PulseDemo extends SpellKit {
    public static final PulseDemo KIT = new PulseDemo();
    public static final int HIT = 30, LENGTH = 50;
    public static final float RADIUS = 7, DAMAGE = 8;

    private enum Skill implements Ability {
        PULSE;

        @Override
        public String id() {
            return "pulse";
        }

        @Override
        public float mana() {
            return 10;
        }

        @Override
        public int cooldown() {
            return 100;
        }
    }

    private PulseDemo() {
        super("demo");
    }

    @Override
    public List<Ability> abilities() {
        return List.of(Skill.PULSE);
    }

    public void cast(ServerPlayer player) {
        // Refused while cooling down or short of mana; otherwise paid for.
        if (!tryCast(player, Skill.PULSE)) {
            return;
        }
        Vec3 at = player.position();
        film(player, 24, LENGTH, Cue.of("pulse").at(at).yaw(player.getYRot()));
        sound(player, at, ModSounds.ARRAY_CAST.get(), 1);
        later(player, HIT, owner -> {
            for (LivingEntity enemy : Targeting.enemies(owner, at, RADIUS)) {
                hurt(owner, enemy, DAMAGE, false);
            }
            sound(owner, at, ModSounds.HEAVENFALL_IMPACT.get(), 1);
        });
    }
}
