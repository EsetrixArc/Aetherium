package dev.amberkoukuro.mc.atherium.neo1_21_1.spell;

import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** A spell built from parts. 4 forms x 4 elements x 4 modifiers to start; TRIGGER is still to do. */
public record SpellMatrix(Form form, Element element, Modifier modifier) {
    public enum Form { BOLT, SELF, BURST, TOUCH }

    public enum Element { BURN, FREEZE, GROW, SLOW }

    public enum Modifier { NONE, AMPLIFY, LINGER, SPLIT }

    public static final Codec<SpellMatrix> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("form").forGetter(m -> m.form.name()),
            Codec.STRING.fieldOf("element").forGetter(m -> m.element.name()),
            Codec.STRING.fieldOf("modifier").forGetter(m -> m.modifier.name())
    ).apply(i, SpellMatrix::of));
    public static final StreamCodec<ByteBuf, SpellMatrix> STREAM_CODEC =
            ByteBufCodecs.fromCodec(CODEC);

    public static SpellMatrix of(String form, String element, String modifier) {
        return new SpellMatrix(Form.valueOf(form.toUpperCase(Locale.ROOT)),
                Element.valueOf(element.toUpperCase(Locale.ROOT)),
                Modifier.valueOf(modifier.toUpperCase(Locale.ROOT)));
    }

    public float cost() {
        return 10 + (modifier == Modifier.NONE ? 0 : 6) + (form == Form.BURST ? 8 : 0);
    }

    public String describe() {
        return (form + " " + element + (modifier == Modifier.NONE ? "" : " " + modifier)).toLowerCase(Locale.ROOT);
    }

    public void cast(ServerPlayer player) {
        double radius = switch (form) {
            case BURST -> modifier == Modifier.SPLIT ? 7 : 5;
            case SELF -> 0;
            case TOUCH -> 4;
            case BOLT -> 16;
        };
        if (form == Form.SELF) {
            apply(player, player);
            return;
        }
        var targets = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e != player && (form == Form.BURST || (player.hasLineOfSight(e) && e.getBoundingBox().getCenter()
                        .subtract(player.getEyePosition()).normalize().dot(player.getLookAngle()) > 0.95)));
        int limit = form == Form.BURST ? 16 : modifier == Modifier.SPLIT ? 3 : 1;
        targets.stream().limit(limit).forEach(target -> apply(player, target));
    }

    private void apply(ServerPlayer player, LivingEntity target) {
        float power = modifier == Modifier.AMPLIFY ? 1.5F : 1;
        int duration = modifier == Modifier.LINGER ? 200 : 100;
        player.serverLevel().sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 1, target.getZ(),
                15, 0.3, 0.5, 0.3, 0);
        switch (element) {
            case BURN -> Residues.apply(target, Residue.BLAZE, player, 4 * power);
            case FREEZE -> Residues.apply(target, Residue.FREEZE, player, 3 * power);
            case GROW -> target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, duration));
            case SLOW -> target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 1));
        }
        if (target != player && element != Element.GROW) {
            target.hurt(player.damageSources().indirectMagic(player, player), 4 * power);
        }
    }
}
