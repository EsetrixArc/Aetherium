package dev.amberkoukuro.mc.atherium.neo1_21_1.divine;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.FoolsDeck;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.KingEncounter;
import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.HallOfGlass;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.ThirteenthHour;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellDamage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKit;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarCartographer;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.*;

public final class Divinity extends SpellKit {
    public static final Divinity KIT = new Divinity();

    public static final String CUT = "cut", BROKEN = "broken", REFORGED = "reforged", PART = "part",
            ECLIPSE = "eclipse", TURN = "turn", NOVA = "nova", SUN = "sun", THREAD = "thread", LINK = "link",
            REWIND = "rewind", AGE = "age", SWALLOW = "swallow", HANDS = "hands", STROKES = "strokes",
            SETTLE = "settle", GLINT = "glint", SHARDS = "shards", EXCHANGE = "exchange", PILLAR = "pillar",
            ROAD = "road", ASIDE = "aside", DEATH_CARD = "death_card", MORPH = "morph";
    public static final ResourceKey<DamageType> DAMAGE = SpellDamage.type("divine");
    public static final String MORTAL = "atherium:mortal";

    private final Map<Relic, Power> powers = new EnumMap<>(Relic.class);
    private final Map<UUID, Relic> held = new HashMap<>();

    private Divinity() {
        super("divine");
        powers.put(Relic.NINEFOLD, new NinefoldPower());
        powers.put(Relic.ASTROLABE, new AstrolabePower());
        powers.put(Relic.STAR, new StarPower());
        powers.put(Relic.LENS, new LensPower());
        powers.put(Relic.SCEPTER, new ScepterPower());
        powers.put(Relic.CENSER, new CenserPower());
        powers.put(Relic.HOUR, new HourPower());
        powers.put(Relic.GLASS, new GlassPower());
        powers.put(Relic.SEXTANT, new SextantPower());
        powers.put(Relic.DECK, new DeckPower());
    }

    public static Relic wielded(ServerPlayer player) {
        if (!Config.DIVINE_POWERS.get() || player.isSpectator() || player.getPersistentData().getBoolean(MORTAL)) {
            return null;
        }
        Relic relic = Relic.of(player.getMainHandItem());
        if (relic == null) {
            relic = Swords.drawn(player) ? Relic.NINEFOLD
                    : Realms.formed(player) ? Relic.ASTROLABE
                    : ThirteenthHour.KIT.isFormed(player) ? Relic.HOUR
                    : HallOfGlass.KIT.isFormed(player) ? Relic.GLASS
                    : StarCartographer.KIT.isFormed(player) ? Relic.SEXTANT
                    : FoolsDeck.KIT.isFormed(player) ? Relic.DECK : null;
        }
        return relic != null && Progress.open(player, relic.stage) ? relic : null;
    }

    static boolean great(LivingEntity e) {
        return e.getType().is(Tags.EntityTypes.BOSSES) || e.getType() == EntityType.WARDEN
                || e instanceof Creature c && (c.creature().kind == CreatureType.Kind.BOSS
                || c.creature().kind == CreatureType.Kind.FIELD_BOSS
                || c.creature().kind == CreatureType.Kind.MINI_BOSS)
                || e.getMaxHealth() >= 150
                || e.getPersistentData().hasUUID("atherium:summoner");
    }

    static void use(PlayerInteractEvent.RightClickItem event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !Config.DIVINE_POWERS.get()) {
            return;
        }
        Relic relic = Relic.of(event.getItemStack());
        if (relic == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (player instanceof ServerPlayer server) {
            KIT.invoke(server, relic);
            player.getCooldowns().addCooldown(event.getItemStack().getItem(), 12);
        }
    }

    static void defiance(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || unstoppable(player, event.getSource())) {
            return;
        }
        Relic relic = wielded(player);
        if (relic == null || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && relic != Relic.CENSER) {
            return;
        }
        Gift gift = relic.defiance();
        if (KIT.cooldownLeft(player, gift) > 0 || !KIT.powers.get(relic).defy(player, event.getSource())) {
            return;
        }
        event.setCanceled(true);
        if (player.getHealth() <= 0) {
            player.setHealth(player.getMaxHealth());
        }
        player.deathTime = 0;
        player.fallDistance = 0;
        player.clearFire();
        player.invulnerableTime = 40;
        KIT.tryCast(player, gift);
        player.displayClientMessage(Component.translatable("divine.atherium." + relic.item + ".defiance.done")
                .withColor(relic.colour), true);
        KIT.tell(player, relic);
    }

    private static boolean unstoppable(ServerPlayer player, DamageSource source) {
        return source.is(DamageTypes.GENERIC_KILL) || player.getPersistentData().getBoolean(KingEncounter.DOOMED);
    }

    static void slain(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity()) {
            Relic relic = wielded(player);
            if (relic != null) {
                KIT.powers.get(relic).slew(player, event.getEntity());
            }
        }
    }

    static void drops(LivingDropsEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && player != event.getEntity()) {
            Relic relic = wielded(player);
            if (relic != null) {
                KIT.powers.get(relic).drops(player, event);
            }
        }
    }

    static void wounded(LivingDamageEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player && !unstoppable(player, event.getSource())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Relic relic = wielded(player);
            if (relic != null) {
                KIT.powers.get(relic).wounded(player, event);
            }
        }
    }

    static void targeted(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && event.getEntity() instanceof Mob mob) {
            Relic relic = wielded(player);
            if (relic != null && !KIT.powers.get(relic).mayTarget(player, mob)) {
                event.setCanceled(true);
            }
        }
    }

    @Override
    public List<Gift> abilities() {
        return Gift.ALL;
    }

    @Override
    protected ResourceKey<DamageType> damageType() {
        return DAMAGE;
    }

    Power power(Relic relic) {
        return powers.get(relic);
    }

    @Override
    public void tick(ServerPlayer player) {
        Relic now = wielded(player);
        Relic was = held.get(player.getUUID());
        if (was != now) {
            if (was != null) {
                powers.get(was).lose(player);
            }
            if (now == null) {
                held.remove(player.getUUID());
            } else {
                held.put(player.getUUID(), now);
            }
            tell(player, now);
        }
        if (now != null) {
            powers.get(now).aura(player);
            if (player.tickCount % 5 == 0) {
                tell(player, now);
            }
        }
        for (Power power : powers.values()) {
            power.linger(player);
        }
    }

    private void tell(ServerPlayer player, Relic relic) {
        int[] more = relic == null ? new int[0] : powers.get(relic).numbers(player);
        int[] all = new int[1 + more.length];
        all[0] = relic == null ? 0 : relic.ordinal() + 1;
        System.arraycopy(more, 0, all, 1, more.length);
        status(player, all);
    }

    @Override
    public void refresh(ServerPlayer player) {
        tell(player, held.get(player.getUUID()));
    }

    @Override
    public void end(ServerPlayer player) {
        Relic was = held.remove(player.getUUID());
        if (was != null) {
            powers.get(was).lose(player);
            tell(player, null);
        }
        powers.values().forEach(p -> p.forget(player.getUUID()));
    }

    @Override
    public void reset() {
        held.clear();
        powers.values().forEach(Power::reset);
    }

    public void invoke(ServerPlayer player, Relic relic) {
        if (player.isSpectator() || !Progress.allows(player, relic.stage)) {
            return;
        }
        Gift gift = relic.miracle();
        int left = cooldownLeft(player, gift);
        if (left > 0) {
            player.displayClientMessage(Component.translatable("message.atherium.spell.cooling", (left + 19) / 20),
                    true);
            return;
        }
        if (!player.isCreative() && Mana.get(player).mana() < gift.mana() && !Casting.isOvercasting(player)) {
            player.displayClientMessage(Component.translatable("message.atherium.cast.no_mana"), true);
            return;
        }
        if (powers.get(relic).miracle(player)) {
            tryCast(player, gift);
            tell(player, wielded(player));
        }
    }

    @Override
    public void incomingDamage(LivingIncomingDamageEvent event) {
        if (!event.isCanceled() && event.getEntity() instanceof ServerPlayer player
                && !unstoppable(player, event.getSource())
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            Relic relic = wielded(player);
            if (relic != null) {
                powers.get(relic).struck(player, event);
            }
        }
    }

    @EventBusSubscriber(modid = Atherium.MODID)
    static final class Events {
        @SubscribeEvent(priority = EventPriority.HIGH)
        static void use(PlayerInteractEvent.RightClickItem event) {
            Divinity.use(event);
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        static void defiance(LivingDeathEvent event) {
            Divinity.defiance(event);
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        static void slain(LivingDeathEvent event) {
            Divinity.slain(event);
        }

        @SubscribeEvent
        static void drops(LivingDropsEvent event) {
            Divinity.drops(event);
        }

        @SubscribeEvent
        static void wounded(LivingDamageEvent.Pre event) {
            Divinity.wounded(event);
        }

        @SubscribeEvent
        static void targeted(LivingChangeTargetEvent event) {
            Divinity.targeted(event);
        }

        @SubscribeEvent
        static void echo(LivingDamageEvent.Post event) {
            if (!event.getEntity().level().isClientSide) {
                ((LensPower) KIT.power(Relic.LENS)).echo(event);
            }
        }
    }
}
