package dev.amberkoukuro.mc.atherium.neo1_21_1.deck;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.Entropy;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Stasis;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.*;
import java.util.Comparator;
import java.util.Map;

@EventBusSubscriber(modid = Atherium.MODID)
public final class FoolsDeck extends FormKit<FoolsDeck.State> {
    public static final FoolsDeck KIT = new FoolsDeck();

    public static final String CARD_CUE = "card", FLICK_CUE = "flick", READING_CUE = "reading", SHUFFLE_CUE = "shuffle",
            COIN_CUE = "coin", FOOL_CUE = "fool", WORLD_CUE = "world", WREATH_CUE = "wreath", JUMP_CUE = "jump",
            STOP_CUE = "stop";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("deck"),
            SHARED = SpellDamage.type("deck_shared");
    public static final int JUMP = OWN, PICK = OWN + 2;
    public static final int HAND = 3, MOST_FATE = 10, KEPT = 1200, PLAY_DELAY = 6, SHUFFLE_DELAY = 9,
            CUTSCENE = 60, WORLD_GAP = 8;
    public static final int REVERSED = 32, WORLD = 64;

    private FoolsDeck() {
        super("deck");
    }

    private static Step step(DeckMove move, int next) {
        return new Step(move, next);
    }

    public static List<Card> hand(ServerPlayer player) {
        State s = KIT.form(player);
        return s == null ? List.of() : List.copyOf(s.hand);
    }

    public static int fate(ServerPlayer player) {
        State s = KIT.form(player);
        return s == null ? 0 : s.fate;
    }

    public static void deal(ServerPlayer player, Card card) {
        State s = KIT.form(player);
        if (s != null) {
            KIT.bring(player, s, card);
        }
    }

    private static void shuffle(List<Card> cards, RandomSource random) {
        for (int i = cards.size() - 1; i > 0; i--) {
            Collections.swap(cards, i, random.nextInt(i + 1));
        }
    }

    private static Card take(ServerPlayer player, State s) {
        if (s.draw.isEmpty()) {
            shuffle(s.discard, player.getRandom());
            s.draw.addAll(s.discard);
            s.discard.clear();
        }
        return s.draw.poll();
    }

    private static void fill(ServerPlayer player, State s) {
        while (s.hand.size() < HAND) {
            Card card = take(player, s);
            if (card == null) {
                return;
            }
            s.hand.add(card);
        }
    }

    private static void gain(State s, int fate) {
        s.fate = Math.clamp(s.fate + fate, 0, MOST_FATE);
    }

    private static void hold(List<UUID> list, List<LivingEntity> who) {
        list.clear();
        who.forEach(e -> list.add(e.getUUID()));
    }

    private static List<LivingEntity> living(ServerPlayer player, List<UUID> ids) {
        List<LivingEntity> found = new ArrayList<>();
        for (UUID id : ids) {
            if (player.serverLevel().getEntity(id) instanceof LivingEntity e && e.isAlive()) {
                found.add(e);
            }
        }
        return found;
    }

    private static void bleed(ServerPlayer player, float fraction) {
        if (!player.isCreative()) {
            player.setHealth(Math.max(1, player.getHealth() - player.getMaxHealth() * fraction));
        }
    }

    private static void bless(ServerPlayer player, float more, int ticks) {
        player.getPersistentData().putLong("atherium:blessedUntil", player.level().getGameTime() + ticks);
        player.getPersistentData().putFloat("atherium:blessing", more);
    }

    public static void surged(ServerPlayer player) {
        State s = KIT.form(player);
        if (s == null || !s.taken) {
            return;
        }
        int foes = Targeting.enemies(player, player.position().add(0, 1, 0), 12).size();
        Card card = player.getHealth() < player.getMaxHealth() * 0.4F ? Card.STAR
                : Mana.get(player).mana() < 30 ? Card.TEMPERANCE
                : foes >= 3 ? Card.TOWER : foes > 0 ? Card.DEATH : Card.HERMIT;
        KIT.bring(player, s, card);
    }

    @SubscribeEvent
    static void weigh(LivingIncomingDamageEvent event) {
        var by = event.getSource().getEntity();
        long now = event.getEntity().level().getGameTime();
        if (by != null && by.getPersistentData().getLong("atherium:blessedUntil") > now) {
            event.setAmount(event.getAmount() * (1 + by.getPersistentData().getFloat("atherium:blessing")));
        }
        if (event.getEntity().getPersistentData().getLong("atherium:frailUntil") > now) {
            event.setAmount(event.getAmount() * 1.1F);
        }
    }

    @SubscribeEvent
    static void remember(LivingDamageEvent.Post event) {
        LivingEntity hurt = event.getEntity();
        float amount = event.getNewDamage();
        if (amount <= 0 || hurt.level().isClientSide) {
            return;
        }
        if (hurt instanceof ServerPlayer player) {
            State s = KIT.form(player);
            if (s != null && event.getSource().getEntity() instanceof LivingEntity by && by != player) {
                s.wounds.add(Map.entry(by.getUUID(), amount));
                while (s.wounds.size() > 3) {
                    s.wounds.removeFirst();
                }
            }
        }
        if (event.getSource().is(SHARED)) {
            return;
        }
        long now = hurt.level().getGameTime();
        KIT.forms.forEach((id, s) -> {
            Bond bond = s.bond;
            if (bond == null || now >= bond.until || !hurt.getUUID().equals(bond.a) && !hurt.getUUID().equals(bond.b)) {
                return;
            }
            var server = hurt.getServer();
            ServerPlayer owner = server.getPlayerList().getPlayer(id);
            if (owner == null || owner.level() != hurt.level()) {
                return;
            }
            UUID other = hurt.getUUID().equals(bond.a) ? bond.b : bond.a;
            KIT.later(owner, 1, o -> {
                if (o.serverLevel().getEntity(other) instanceof LivingEntity partner && partner.isAlive()) {
                    SpellDamage.hurt(o, partner, SHARED, amount * bond.share, false);
                }
                if (bond.costly) {
                    o.hurt(o.damageSources().magic(), amount * 0.1F);
                }
            });
        });
    }

    @SubscribeEvent
    static void distracted(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player) {
            State s = KIT.form(player);
            if (s != null && (now(player) < s.moonUntil && s.mooned.contains(event.getEntity().getUUID())
                    || now(player) < s.hiddenUntil)) {
                event.setCanceled(true);
            }
        }
    }

    @Override
    public List<DeckAbility> abilities() {
        return List.of(DeckAbility.values());
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    @Override
    protected Config.Tuning tuning() {
        return Config.DECK;
    }

    @Override
    protected State newForm() {
        return new State();
    }

    @Override
    public boolean isItem(ItemStack stack) {
        return stack.is(ModItems.stack("fools_deck").getItem());
    }

    @Override
    public Step next(int state, Press press) {
        boolean tap = press == Press.TAP;
        return switch (state) {
            case 1 -> tap ? step(DeckMove.FLICK, 0) : step(DeckMove.REVERSED, 0);
            case 2 -> tap ? step(DeckMove.CUT, 0) : step(DeckMove.SHUFFLE, 2);
            default -> tap ? step(DeckMove.PLAY, 1) : step(DeckMove.SHUFFLE, 2);
        };
    }

    private void fresh(ServerPlayer player, State s) {
        List<Card> all = new ArrayList<>(List.of(Card.values()));
        shuffle(all, player.getRandom());
        s.draw.clear();
        s.draw.addAll(all);
        s.discard.clear();
        s.hand.clear();
        fill(player, s);
    }

    private void bring(ServerPlayer player, State s, Card card) {
        if (!s.hand.remove(card)) {
            if (!s.draw.remove(card)) {
                s.discard.remove(card);
            }
        }
        s.hand.addFirst(card);
        while (s.hand.size() > HAND) {
            s.draw.addFirst(s.hand.removeLast());
        }
        hud(player, s);
    }

    @Override
    protected boolean costsUpkeep(State s) {
        return s.worldAt < 0;
    }

    @Override
    protected void taken(ServerPlayer player, State s) {
        if (s.closedAt < 0 || now(player) - s.closedAt > KEPT) {
            fresh(player, s);
        }
        s.pending = null;
    }

    @Override
    protected boolean pressed(ServerPlayer player, State s, Press press) {
        return s.need > 0 || s.handsTied && now(player) < s.hiddenUntil;
    }

    @Override
    protected void buttonDown(ServerPlayer player, State s) {
        s.pending = null;
    }

    @Override
    protected boolean pay(ServerPlayer player, State s, Move move) {
        if (s.worldAt >= 0 && move != DeckMove.FLICK) {
            return false;
        }
        if (move == DeckMove.SHUFFLE && now(player) < s.noShuffle) {
            player.displayClientMessage(Component.translatable("message.atherium.deck.no_shuffle"), true);
            return false;
        }
        if (move == DeckMove.PLAY || move == DeckMove.SHUFFLE) {
            return true;
        }
        return charge(player, s, (DeckMove) move);
    }

    private boolean charge(ServerPlayer player, State s, DeckMove move) {
        float mana = move.mana();
        if (move == DeckMove.PLAY || move == DeckMove.REVERSED) {
            if (now(player) < s.journey) {
                return true;
            }
            if (s.costly > 0) {
                mana *= 2;
            }
        }
        return spend(player, mana);
    }

    @Override
    protected void perform(ServerPlayer player, State s, Move move) {
        switch ((DeckMove) move) {
            case PLAY -> {
                s.pending = DeckMove.PLAY;
                s.pendingAt = now(player) + PLAY_DELAY;
            }
            case SHUFFLE -> {
                s.pending = DeckMove.SHUFFLE;
                s.pendingAt = now(player) + SHUFFLE_DELAY;
            }
            case REVERSED -> play(player, s, true);
            case FLICK -> flick(player);
            case CUT -> {
                if (!s.hand.isEmpty()) {
                    s.hand.add(s.hand.removeFirst());
                    sound(player, player.position(), SoundEvents.BOOK_PAGE_TURN, 1.5F);
                    hud(player, s);
                }
            }
        }
    }

    private void flick(ServerPlayer player) {
        Targeting.Aim aim = Targeting.aim(player, 24);
        Vec3 eye = player.getEyePosition();
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 90);
        List<Vec3> to = List.of(aim.point().add(side.scale(-0.7)), aim.point(), aim.point().add(side.scale(0.7)));
        broadcast(player, Cue.of(FLICK_CUE).at(eye).points(to));
        sound(player, eye, SoundEvents.BOOK_PAGE_TURN, 1.5F);
        later(player, 4, owner -> {
            for (Vec3 at : to) {
                for (LivingEntity e : Targeting.victims(owner, at, 1, aim.target())) {
                    hurt(owner, e, 5, false);
                }
            }
        });
    }

    private void play(ServerPlayer player, State s, boolean reversed) {
        if (s.hand.isEmpty()) {
            return;
        }
        Card card = s.hand.removeFirst();
        s.discard.add(card);
        fill(player, s);
        boolean free = now(player) < s.journey;
        if (s.costly > 0 && !free) {
            s.costly--;
        }
        int fate = reversed ? 2 : 1;
        if (s.fizzles) {
            s.fizzles = false;
            gain(s, fate);
            sound(player, player.position(), SoundEvents.FIRE_EXTINGUISH, 1);
            hud(player, s);
            return;
        }
        float scale = s.doubled ? 2 : 1;
        s.doubled = false;
        int times = 1;
        if (s.twice > 0 && card != Card.MAGICIAN) {
            s.twice--;
            times = 2;
        }
        if (++s.plays % 5 == 0 && ModItems.has(player, "echo_ring")) {
            times++;
        }
        if (reversed && !free) {
            Entropy.add(player, 3,
                    School.ARCANA);
        }
        Card.Reading reading = s.last != null && now(player) - s.lastAt < 300 ? Card.Reading.of(s.last, card) : null;
        s.last = reading == null ? card : null;
        s.lastAt = now(player);
        gain(s, fate);
        int repeats = times;
        for (int i = 0; i < repeats; i++) {
            float strength = scale;
            boolean first = i == 0;
            if (first) {
                effect(player, s, card, reversed, true, strength, reading);
            } else {
                later(player, i * 8, owner -> effect(owner, s, card, reversed, false, strength, null));
            }
        }
        if (reading != null) {
            broadcast(player, Cue.of(READING_CUE).at(player.position()).value(reading.ordinal()));
            sound(player, player.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.6F);
        }
        hud(player, s);
    }

    private void show(ServerPlayer player, Card card, int flags, Vec3 at, int duration, List<? extends LivingEntity> on) {
        broadcast(player, Cue.of(CARD_CUE).at(at).points(player.getEyePosition()).value(card.ordinal() | flags)
                .yaw(player.getYRot()).duration(duration)
                .entities(on.stream().mapToInt(LivingEntity::getId).toArray()));
    }

    private void heal(ServerPlayer player, float fraction) {
        player.heal(player.getMaxHealth() * fraction);
    }

    void effect(ServerPlayer player, State s, Card card, boolean reversed, boolean costs, float strength,
                Card.Reading reading) {
        boolean world = s.worldAt >= 0;
        int flags = (reversed ? REVERSED : 0) | (world ? WORLD : 0);
        boolean pays = reversed && costs && !world;
        long now = now(player);
        Targeting.Aim aim = Targeting.aim(player, 24);
        Vec3 at = aim.point();
        if (world) {
            var enemies = Targeting.enemies(player, player.position().add(0, 1, 0), 20);
            if (!enemies.isEmpty()) {
                LivingEntity mark = enemies.get(player.getRandom().nextInt(enemies.size()));
                at = mark.getBoundingBox().getCenter();
                aim = new Targeting.Aim(at, mark);
            }
        }
        boolean court = reading == Card.Reading.ROYAL_COURT;
        sound(player, player.position(), SoundEvents.BOOK_PUT, 1.5F);
        switch (card) {
            case MAGICIAN -> {
                s.twice = reversed ? 2 : 1;
                if (pays) {
                    s.costly = 2;
                }
                show(player, card, flags, player.position(), 30, List.of());
                sound(player, player.position(), SoundEvents.ENCHANTMENT_TABLE_USE, 1.5F);
            }
            case PRIESTESS -> {
                for (LivingEntity e : Targeting.enemies(player, player.position().add(0, 1, 0), 32)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, false, false));
                }
                if (reversed && !world) {
                    offer(player, s, 5, 1);
                } else {
                    s.revealUntil = now + 200;
                }
                if (pays) {
                    s.noShuffle = now + 200;
                }
                show(player, card, flags, player.position(), 30, List.of());
            }
            case EMPRESS -> {
                int ticks = court ? 120 : 60;
                Vec3 ground = Targeting.lookGround(player, 24);
                if (world) {
                    ground = at;
                }
                var caught = Targeting.enemies(player, ground.add(0, 1, 0), 5);
                hold(s.rooted, caught);
                s.rootUntil = now + ticks;
                for (LivingEntity e : caught) {
                    hurt(player, e, 6 * strength, false);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false));
                }
                if (reversed) {
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 1, false, false, true));
                }
                if (pays) {
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 6, false, false, true));
                }
                show(player, card, flags, ground, ticks, caught);
            }
            case EMPEROR -> {
                int ticks = court ? 240 : 120;
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, ticks, 1, false, false, true));
                s.throneUntil = now + ticks;
                s.throneShoves = reversed;
                if (pays) {
                    pin(player, ticks);
                }
                show(player, card, flags, player.position(), ticks, List.of());
                sound(player, player.position(), SoundEvents.ANVIL_PLACE, 0.6F);
            }
            case HIEROPHANT -> {
                if (reversed) {
                    bless(player, 0.5F, 160);
                } else {
                    bless(player, 0.2F, 160);
                    for (ServerPlayer other : player.serverLevel().players()) {
                        if (other != player && other.distanceTo(player) < 16 && !Targeting.isEnemy(player, other)) {
                            bless(other, 0.2F, 160);
                        }
                    }
                }
                show(player, card, flags, player.position(), 160, List.of());
                sound(player, player.position(), SoundEvents.BELL_BLOCK, 1.5F);
            }
            case LOVERS -> {
                var near = Targeting.victims(player, at, 6, aim.target());
                if (near.size() >= 2) {
                    LivingEntity a = near.get(0), b = near.get(1);
                    s.bond = new Bond(a.getUUID(), b.getUUID(), reversed ? 1 : 0.5F, now + 200, pays);
                    show(player, card, flags, at, 200, List.of(a, b));
                } else {
                    show(player, card, flags, at, 20, near);
                }
                sound(player, at, SoundEvents.AMETHYST_BLOCK_CHIME, 2);
            }
            case CHARIOT -> {
                if (world) {
                    for (LivingEntity e : Targeting.enemies(player, at, 3)) {
                        hurt(player, e, 20 * strength, false);
                    }
                    show(player, card, flags, at, 20, List.of());
                } else {
                    s.charges = reversed ? 3 : 1;
                    s.chargeScale = strength;
                    charge(player, s);
                    show(player, card, flags, player.position(), reversed ? 40 : 14, List.of());
                }
            }
            case STRENGTH -> {
                if (pays) {
                    bleed(player, 0.1F);
                }
                if (reversed) {
                    s.lionUntil = now + 160;
                    s.lionScale = strength;
                    show(player, card, flags, at, 160, List.of());
                } else {
                    var prey = Targeting.victims(player, at, 2.5, aim.target());
                    Vec3 mouth = at;
                    show(player, card, flags, mouth, 20, prey.isEmpty() ? prey : prey.subList(0, 1));
                    later(player, 8, owner -> Targeting.victims(owner, mouth, 2.5, null).stream().findFirst()
                            .ifPresent(e -> hurt(owner, e, 25 * strength, false)));
                }
                sound(player, at, SoundEvents.RAVAGER_ROAR, 1);
            }
            case HERMIT -> {
                int ticks = reversed ? 160 : 80;
                s.hiddenUntil = now + ticks;
                s.handsTied = pays;
                s.quietHeal = reading == Card.Reading.QUIET_PATH;
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, ticks, 0, false, false, true));
                if (s.quietHeal) {
                    player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 1, false, false, true));
                }
                for (var mob : player.serverLevel().getEntitiesOfClass(Mob.class,
                        player.getBoundingBox().inflate(32), m -> m.getTarget() == player)) {
                    mob.setTarget(null);
                }
                show(player, card, flags, player.position(), ticks, List.of());
            }
            case WHEEL -> {
                show(player, card, flags, player.position(), 30, List.of());
                int spins = reversed ? 3 : 1;
                for (int i = 0; i < spins; i++) {
                    boolean surge = pays && i == 1;
                    Card other;
                    do {
                        other = Card.values()[player.getRandom().nextInt(Card.values().length)];
                    } while (other == Card.WHEEL);
                    Card chosen = other;
                    later(player, 10 + i * 12, owner -> {
                        if (surge) {
                            Entropy.surge(owner);
                        } else {
                            effect(owner, s, chosen, false, false, strength, null);
                        }
                    });
                }
            }
            case JUSTICE -> {
                int count = reversed ? 3 : 1;
                List<LivingEntity> paid = new ArrayList<>();
                var wounds = new ArrayList<>(s.wounds);
                Collections.reverse(wounds);
                for (int i = 0; i < Math.min(count, wounds.size()); i++) {
                    var wound = wounds.get(i);
                    if (player.serverLevel().getEntity(wound.getKey()) instanceof LivingEntity e && e.isAlive()) {
                        hurt(player, e, wound.getValue() * 1.5F * strength, false);
                        paid.add(e);
                    }
                }
                if (pays) {
                    player.getPersistentData().putLong("atherium:frailUntil", now + 120);
                }
                show(player, card, flags, player.position(), 30, paid);
                sound(player, player.position(), SoundEvents.ANVIL_LAND, 0.5F);
            }
            case HANGED_MAN -> {
                Vec3 middle = at;
                var caught = Targeting.enemies(player, middle, reversed ? 7 : 4).stream()
                        .filter(e -> !Stasis.Field.tooGreat(e)).toList();
                int ticks = reversed ? 80 : 40;
                hold(s.hanged, caught);
                s.hangUntil = now + ticks;
                s.hangHeight = middle.y + 2.5;
                if (pays) {
                    player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0, false, false, true));
                }
                show(player, card, flags, middle, ticks, caught);
                sound(player, middle, SoundEvents.CHAIN_PLACE, 2);
            }
            case DEATH -> {
                if (pays) {
                    bleed(player, 0.2F);
                }
                Vec3 spot = at;
                var prey = Targeting.victims(player, spot, 2.5, aim.target());
                show(player, card, flags, spot, 24, prey);
                sound(player, spot, SoundEvents.WITHER_SHOOT, 1);
                float threshold = reversed ? 0.25F : 0.15F;
                Bond bond = reading == Card.Reading.TILL_DEATH ? s.bond : null;
                later(player, 10, owner -> {
                    for (LivingEntity e : prey) {
                        if (!e.isAlive() || e.level() != owner.level()) {
                            continue;
                        }
                        if (Stasis.Field.tooGreat(e)) {
                            hurt(owner, e, (reversed ? 70 : 50) * strength, false);
                        } else if (e.getHealth() < e.getMaxHealth() * threshold) {
                            hurt(owner, e, e.getMaxHealth() * 100, false);
                        } else {
                            hurt(owner, e, 30 * strength, false);
                        }
                        if (bond != null && (e.getUUID().equals(bond.a) || e.getUUID().equals(bond.b))) {
                            UUID other = e.getUUID().equals(bond.a) ? bond.b : bond.a;
                            if (owner.serverLevel().getEntity(other) instanceof LivingEntity partner) {
                                hurt(owner, partner, 50 * strength, false);
                            }
                        }
                    }
                });
            }
            case TEMPERANCE -> {
                var mana = Mana.get(player);
                mana.set(mana.mana() + (reversed ? 35 : 15));
                Mana.sync(player);
                if (pays) {
                    gain(s, -3);
                }
                show(player, card, flags, player.position(), 30, List.of());
                sound(player, player.position(), SoundEvents.BREWING_STAND_BREW, 1.5F);
            }
            case DEVIL -> {
                var four = Targeting.victims(player, at, 8, aim.target());
                four = four.subList(0, Math.min(4, four.size()));
                hold(s.chained, four);
                s.chainUntil = now + 120;
                s.chainDrains = reversed;
                if (pays) {
                    Entropy.add(player, 8,
                            School.OCCULT);
                }
                show(player, card, flags, at, 120, four);
                sound(player, at, SoundEvents.CHAIN_BREAK, 2);
            }
            case TOWER -> {
                Vec3 ground = world ? at : Targeting.lookGround(player, 24);
                if (reading == Card.Reading.RUIN) {
                    for (LivingEntity e : living(player, s.chained)) {
                        e.teleportTo(ground.x, ground.y, ground.z);
                    }
                }
                double radius = reversed ? 5 : 3;
                show(player, card, flags, ground, 34, List.of());
                sound(player, ground, SoundEvents.RESPAWN_ANCHOR_CHARGE, 2);
                later(player, 12, owner -> {
                    sound(owner, ground, SoundEvents.GENERIC_EXPLODE.value(), 3);
                    float damage = (reversed ? 60 : 30) * strength;
                    for (LivingEntity e : Targeting.enemies(owner, ground.add(0, 1, 0), radius)) {
                        hurt(owner, e, damage, false);
                    }
                    if (pays && owner.position().distanceTo(ground) <= radius) {
                        owner.hurt(owner.damageSources().fallingStalactite(owner), damage * 0.3F);
                    }
                });
            }
            case STAR -> {
                if (reversed) {
                    heal(player, 0.4F);
                } else {
                    s.healUntil = now + 100;
                    s.healEach = 0.25F / 10;
                }
                if (pays) {
                    player.getPersistentData().putLong(Mana.STARVED, now + 160);
                }
                show(player, card, flags, player.position(), 100, List.of());
                sound(player, player.position(), SoundEvents.BEACON_ACTIVATE, 1.5F);
            }
            case MOON -> {
                int ticks = reversed ? 160 : 80;
                hold(s.mooned, Targeting.enemies(player, at, 12));
                s.moonUntil = now + ticks;
                if (pays) {
                    s.moonHides = now + ticks;
                }
                show(player, card, flags, at, ticks, living(player, s.mooned));
                sound(player, at, SoundEvents.ILLUSIONER_PREPARE_BLINDNESS, 2);
            }
            case SUN -> {
                Vec3 spot = at;
                show(player, card, flags, spot, 30, List.of());
                sound(player, spot, SoundEvents.BLAZE_SHOOT, 2);
                later(player, 8, owner -> {
                    for (LivingEntity e : Targeting.enemies(owner, spot, 6)) {
                        hurt(owner, e, (reversed ? 50 : 25) * strength, false);
                        Residues.apply(e,
                                Residue.BLAZE, owner, 25);
                    }
                });
                if (pays) {
                    player.igniteForSeconds(3);
                }
            }
            case JUDGEMENT -> {
                float damage = (reversed ? 15 : 10) * (world ? MOST_FATE : s.fate) * strength;
                Vec3 spot = at;
                var judged = Targeting.enemies(player, spot, 8);
                show(player, card, flags, spot, 34, judged);
                sound(player, spot, SoundEvents.BELL_RESONATE, 2);
                later(player, 14, owner -> {
                    for (LivingEntity e : judged) {
                        if (e.isAlive() && e.level() == owner.level()) {
                            hurt(owner, e, damage, false);
                        }
                    }
                });
                if (pays && reading != Card.Reading.FINAL_WEIGHING) {
                    s.fate = 0;
                }
            }
        }
        if (reading == Card.Reading.ECLIPSE) {
            eclipse(player, at);
        }
    }

    private void eclipse(ServerPlayer player, Vec3 at) {
        for (LivingEntity e : Targeting.enemies(player, at, 10)) {
            e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
        }
        later(player, 40, owner -> {
            sound(owner, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 3);
            for (LivingEntity e : Targeting.enemies(owner, at, 10)) {
                hurt(owner, e, 40, false);
            }
        });
    }

    private void charge(ServerPlayer player, State s) {
        s.charges--;
        s.chargeUntil = now(player) + 10;
        Vec3 way = player.getLookAngle().multiply(1, 0, 1);
        s.chargeWay = way.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, player.getYRot()) : way.normalize();
        s.run.clear();
        sound(player, player.position(), SoundEvents.TRIDENT_RIPTIDE_1.value(), 1.5F);
    }

    private void pin(ServerPlayer player, int ticks) {
        var jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.addOrUpdateTransientModifier(new AttributeModifier(
                    id(), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            later(player, ticks, this::unpin);
        }
    }

    private void unpin(ServerPlayer player) {
        var jump = player.getAttribute(Attributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(id());
        }
    }

    private void offer(ServerPlayer player, State s, int show, int take) {
        s.offered.clear();
        for (int i = 0; i < show; i++) {
            Card card = take(player, s);
            if (card != null) {
                s.offered.add(card);
            }
        }
        s.need = Math.min(take, s.offered.size());
        s.picked = 0;
        s.pickBy = now(player) + (take > 1 ? 80 : 100);
    }

    private void settle(ServerPlayer player, State s) {
        List<Card> chosen = new ArrayList<>(), left = new ArrayList<>();
        for (int i = 0; i < s.offered.size(); i++) {
            ((s.picked & 1 << i) != 0 ? chosen : left).add(s.offered.get(i));
        }
        while (chosen.size() < s.need && !left.isEmpty()) {
            chosen.add(left.removeFirst());
        }
        if (s.need >= HAND) {
            s.discard.addAll(s.hand);
            s.hand.clear();
        }
        for (int i = left.size() - 1; i >= 0; i--) {
            s.draw.addFirst(left.get(i));
        }
        for (int i = chosen.size() - 1; i >= 0; i--) {
            s.hand.addFirst(chosen.get(i));
        }
        while (s.hand.size() > HAND) {
            s.draw.addFirst(s.hand.removeLast());
        }
        fill(player, s);
        s.offered.clear();
        s.need = s.picked = 0;
        sound(player, player.position(), SoundEvents.BOOK_PAGE_TURN, 2);
        hud(player, s);
    }

    @Override
    protected void other(ServerPlayer player, State s, int button) {
        if (button == JUMP && !player.onGround()) {
            player.fallDistance = 0;
            broadcast(player, Cue.of(JUMP_CUE).at(player.position()).yaw(player.getYRot()));
            sound(player, player.position(), SoundEvents.BOOK_PAGE_TURN, 2);
        } else if (button >= PICK && button - PICK < s.offered.size() && s.need > 0) {
            s.picked ^= 1 << button - PICK;
            if (Integer.bitCount(s.picked) >= s.need) {
                settle(player, s);
            } else {
                hud(player, s);
            }
        }
    }

    @Override
    protected void skill(ServerPlayer player, State s, Ability ability) {
        if (s.worldAt >= 0 || s.need > 0) {
            return;
        }
        switch ((DeckAbility) ability) {
            case STACKED_DECK -> {
                if (needs(player, s, 3) && tryCast(player, DeckAbility.STACKED_DECK)) {
                    gain(s, -3);
                    for (LivingEntity e : Targeting.enemies(player, player.position().add(0, 1, 0), 12)) {
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 4, false, false));
                    }
                    offer(player, s, 6, 3);
                }
            }
            case DOUBLE_OR_NOTHING -> {
                if (tryCast(player, DeckAbility.DOUBLE_OR_NOTHING)) {
                    boolean heads = s.luckyNext || player.getRandom().nextBoolean();
                    s.luckyNext = !heads;
                    s.doubled = heads;
                    s.fizzles = !heads;
                    if (!heads) {
                        gain(s, 3);
                    }
                    broadcast(player, Cue.of(COIN_CUE).at(player.position()).value(heads ? 1 : 0));
                    sound(player, player.position(), SoundEvents.AMETHYST_CLUSTER_HIT, 2);
                }
            }
            case THE_FOOL -> fool(player, s);
            case THE_WORLD -> world(player, s);
        }
    }

    private boolean needs(ServerPlayer player, State s, int fate) {
        if (s.fate >= fate || player.isCreative()) {
            return true;
        }
        player.displayClientMessage(Component.translatable("message.atherium.deck.fate", fate), true);
        return false;
    }

    private void fool(ServerPlayer player, State s) {
        if (!needs(player, s, 5) || !tryCast(player, DeckAbility.THE_FOOL)) {
            return;
        }
        gain(s, -5);
        int roll = player.getRandom().nextInt(10);
        int fortune = roll < 6 ? 0 : roll < 9 ? 1 : 2;
        broadcast(player, Cue.of(FOOL_CUE).at(player.position()).value(fortune).yaw(player.getYRot()));
        sound(player, player.position(), SoundEvents.UI_TOAST_IN, 2);
        later(player, 20, owner -> fortune(owner, s, fortune));
    }

    void fortune(ServerPlayer player, State s, int fortune) {
        if (fortune == 0) {
            s.journey = now(player) + 200;
            sound(player, player.position(), SoundEvents.PLAYER_LEVELUP, 1);
        } else if (fortune == 1) {
            List<Card> cards = new ArrayList<>(s.hand);
            s.discard.addAll(s.hand);
            s.hand.clear();
            fill(player, s);
            for (int i = 0; i < cards.size(); i++) {
                Card card = cards.get(i);
                later(player, i * 12, owner -> effect(owner, s, card, true, false, 1, null));
            }
            sound(player, player.position(), SoundEvents.TOTEM_USE, 0.6F);
        } else {
            if (player.getHealth() > player.getMaxHealth() * 0.3F && !player.isCreative()) {
                player.setHealth(player.getMaxHealth() * 0.3F);
            }
            gain(s, MOST_FATE);
            var mana = Mana.get(player);
            mana.set(ManaData.max());
            Mana.sync(player);
            sound(player, player.position(), SoundEvents.PLAYER_BIG_FALL, 2);
        }
        hud(player, s);
    }

    private void world(ServerPlayer player, State s) {
        if (!needs(player, s, MOST_FATE) || !tryCast(player, DeckAbility.THE_WORLD)) {
            return;
        }
        s.fate = 0;
        s.pending = null;
        long start = now(player);
        s.worldAt = start;
        s.worldIndex = 0;
        s.worldCards.clear();
        s.worldCards.addAll(s.hand);
        s.worldCards.addAll(s.draw);
        s.worldCards.addAll(s.discard);
        s.busyUntil = start + CUTSCENE;
        film(player, 32, CUTSCENE, Cue.of(WORLD_CUE).at(player.position()).yaw(player.getYRot()));
        sound(player, player.position(), SoundEvents.END_PORTAL_SPAWN, 1);
    }

    private void turn(ServerPlayer player, State s) {
        long age = now(player) - s.worldAt - CUTSCENE;
        if (age < 0) {
            return;
        }
        if (age % WORLD_GAP == 0 && s.worldIndex < s.worldCards.size()) {
            effect(player, s, s.worldCards.get(s.worldIndex++), false, false, 0.6F, null);
        }
        long end = (long) s.worldCards.size() * WORLD_GAP + 10;
        if (age >= end) {
            s.worldAt = -1;
            broadcast(player, Cue.of(WREATH_CUE).at(player.position()));
            sound(player, player.position(), SoundEvents.GLASS_BREAK, 3);
            sound(player, player.position(), SoundEvents.GENERIC_EXPLODE.value(), 3);
            later(player, 6, owner -> {
                for (LivingEntity e : Targeting.enemies(owner, owner.position().add(0, 1, 0), 24)) {
                    hurt(owner, e, 60, false);
                }
            });
            hud(player, s);
        }
    }

    @Override
    protected void lingering(ServerPlayer player, State s) {
        long now = now(player);
        if (s.pending != null && now >= s.pendingAt && s.taken) {
            DeckMove move = s.pending;
            s.pending = null;
            if (move == DeckMove.PLAY) {
                boolean reversed = Casting.isOvercasting(player);
                if (charge(player, s, reversed ? DeckMove.REVERSED : DeckMove.PLAY)) {
                    play(player, s, reversed);
                }
            } else if (charge(player, s, DeckMove.SHUFFLE)) {
                s.discard.addAll(s.hand);
                s.hand.clear();
                fill(player, s);
                broadcast(player, Cue.of(SHUFFLE_CUE).at(player.position()));
                sound(player, player.position(), SoundEvents.BOOK_PAGE_TURN, 2);
                hud(player, s);
            }
        }
        if (s.need > 0 && now >= s.pickBy) {
            settle(player, s);
        }
        if (s.worldAt >= 0) {
            turn(player, s);
        }
        if (now < s.chargeUntil) {
            player.setDeltaMovement(s.chargeWay.x * 1.3, Math.min(player.getDeltaMovement().y, 0.1),
                    s.chargeWay.z * 1.3);
            player.hurtMarked = true;
            player.fallDistance = 0;
            for (LivingEntity e : Targeting.enemies(player, player.position().add(s.chargeWay).add(0, 1, 0), 2.2)) {
                if (!s.run.contains(e.getUUID())) {
                    s.run.add(e.getUUID());
                    hurt(player, e, 20 * s.chargeScale, false);
                    shove(e, s.chargeWay.x, 0.5, s.chargeWay.z);
                }
            }
        } else if (s.charges > 0 && now >= s.chargeUntil + 4) {
            charge(player, s);
        }
        if (now < s.rootUntil) {
            for (LivingEntity e : living(player, s.rooted)) {
                e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0);
                e.hurtMarked = true;
            }
        }
        if (now < s.hangUntil) {
            for (LivingEntity e : living(player, s.hanged)) {
                e.setDeltaMovement(0, Math.clamp((s.hangHeight - e.getY()) * 0.25, -0.4, 0.4), 0);
                e.hurtMarked = true;
                e.fallDistance = 0;
            }
        }
        if (now < s.chainUntil) {
            chains(player, s, now);
        }
        if (now < s.moonUntil && now % 10 == 0) {
            var mad = living(player, s.mooned);
            for (LivingEntity e : mad) {
                if (e instanceof Mob mob && mad.size() > 1) {
                    mad.stream().filter(o -> o != mob).min(Comparator.comparingDouble(mob::distanceToSqr))
                            .ifPresent(mob::setTarget);
                }
            }
        }
        if (now < s.throneUntil && s.throneShoves && now % 5 == 0) {
            for (LivingEntity e : Targeting.enemies(player, player.position().add(0, 1, 0), 5)) {
                Vec3 out = e.position().subtract(player.position()).multiply(1, 0, 1).normalize();
                shove(e, out.x * 0.6, 0.2, out.z * 0.6);
            }
        }
        if (now < s.lionUntil && (s.lionUntil - now) % 20 == 0) {
            Targeting.enemies(player, player.position().add(0, 1, 0), 16).stream().findFirst().ifPresent(e -> {
                hurt(player, e, 15 * s.lionScale, false);
                show(player, Card.STRENGTH, REVERSED, e.getBoundingBox().getCenter(), 20, List.of(e));
            });
        }
        if (now < s.healUntil && now % 10 == 0) {
            heal(player, s.healEach);
        }
    }

    private void chains(ServerPlayer player, State s, long now) {
        var bound = living(player, s.chained);
        if (bound.isEmpty()) {
            return;
        }
        Vec3 middle = bound.stream().map(LivingEntity::position).reduce(Vec3.ZERO, Vec3::add)
                .scale(1.0 / bound.size());
        for (LivingEntity e : bound) {
            Vec3 in = middle.subtract(e.position()).multiply(1, 0, 1);
            if (in.length() > 2) {
                Vec3 pull = in.normalize().scale(0.18 * Math.max(0.35, give(e)));
                e.setDeltaMovement(e.getDeltaMovement().multiply(0.4, 1, 0.4).add(pull));
                e.hurtMarked = true;
            }
            if (s.chainDrains && now % 20 == 0 && hurt(player, e, 4, false)) {
                player.heal(1);
            }
        }
    }

    @Override
    protected int[] numbers(ServerPlayer player, State s) {
        long now = now(player);
        int[] out = new int[19];
        out[0] = s.fate;
        for (int i = 0; i < HAND; i++) {
            out[1 + i] = i < s.hand.size() ? s.hand.get(i).ordinal() : -1;
        }
        out[4] = now < s.moonHides ? 1 : 0;
        out[5] = s.need;
        out[6] = s.picked;
        for (int i = 0; i < 6; i++) {
            out[7 + i] = i < s.offered.size() ? s.offered.get(i).ordinal() : -1;
        }
        out[13] = (int) Math.max(0, s.journey - now);
        out[14] = s.doubled ? 1 : s.fizzles ? 2 : s.twice > 0 ? 3 : 0;
        var next = s.draw.iterator();
        for (int i = 0; i < 3; i++) {
            out[15 + i] = now < s.revealUntil && next.hasNext() ? next.next().ordinal() : -1;
        }
        out[18] = s.worldAt >= 0 ? 1 : 0;
        return out;
    }

    private void still(ServerPlayer player, State s) {
        s.pending = null;
        s.charges = 0;
        s.chargeUntil = s.rootUntil = s.hangUntil = s.chainUntil = s.moonUntil = s.throneUntil = s.lionUntil = 0;
        s.healUntil = 0;
        s.worldAt = -1;
        s.bond = null;
        if (now(player) < s.hiddenUntil) {
            s.hiddenUntil = 0;
            player.removeEffect(MobEffects.INVISIBILITY);
        }
        unpin(player);
        broadcast(player, Cue.of(STOP_CUE));
    }

    @Override
    protected void closing(ServerPlayer player, State s) {
        if (s.need > 0) {
            settle(player, s);
        }
        s.closedAt = now(player);
        still(player, s);
    }

    @Override
    protected void lost(ServerPlayer player, State s) {
        still(player, s);
    }

    private record Bond(UUID a, UUID b, float share, long until, boolean costly) {
    }

    public static final class State extends FormKit.Form {
        final Deque<Card> draw = new ArrayDeque<>();
        final List<Card> discard = new ArrayList<>(), hand = new ArrayList<>();
        final List<Card> offered = new ArrayList<>();
        final List<UUID> rooted = new ArrayList<>(), hanged = new ArrayList<>(), chained = new ArrayList<>(),
                mooned = new ArrayList<>();
        final List<UUID> run = new ArrayList<>();
        final Deque<Map.Entry<UUID, Float>> wounds = new ArrayDeque<>();
        final List<Card> worldCards = new ArrayList<>();
        int fate, twice, costly, plays;
        long closedAt = -1, pendingAt = -1, noShuffle, journey, revealUntil, moonHides;
        DeckMove pending;
        int need, picked;
        long pickBy;
        boolean doubled, fizzles, luckyNext;
        Card last;
        long lastAt;
        Bond bond;
        long rootUntil, hangUntil, chainUntil, moonUntil, throneUntil, lionUntil, hiddenUntil, healUntil, chargeUntil,
                worldAt = -1;
        double hangHeight;
        boolean throneShoves, chainDrains, handsTied, quietHeal;
        float chargeScale = 1, lionScale = 1, healEach;
        int charges;
        Vec3 chargeWay;
        int worldIndex;
    }
}
