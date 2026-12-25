package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Ability;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public record Gift(Relic relic, boolean isMiracle) implements Ability {
    static final List<Gift> ALL = Arrays.stream(Relic.values())
            .flatMap(r -> Stream.of(new Gift(r, true), new Gift(r, false)))
            .toList();

    @Override
    public String id() {
        return relic.id() + (isMiracle ? "_miracle" : "_defiance");
    }

    @Override
    public float mana() {
        return isMiracle ? relic.mana : 0;
    }

    @Override
    public int cooldown() {
        return isMiracle ? relic.miracleRest : relic.defianceRest;
    }
}
