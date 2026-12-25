package dev.amberkoukuro.mc.atherium.neo1_21_1.progression;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.FocusItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.MagicData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class ProgressEvents {
    private static final double CREDIT = 48;

    private ProgressEvents() {
    }

    @SubscribeEvent
    static void join(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || player.getPersistentData().getBoolean(Progress.EXEMPT)) {
            return;
        }
        Progress.Advancements.grant(player, "root");
        Progress.refreshMana(player);
        MagicData data = Magic.get(player);
        if (data.count("welcomed") == 0) {
            data.counters.put("welcomed", 1);
            if (Config.JOURNAL_ON_JOIN.get()) {
                player.getInventory().add(ModItems.stack("research_journal"));
            }
            player.sendSystemMessage(Component.translatable("message.atherium.progress.welcome")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    @SubscribeEvent
    static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && !player.getPersistentData().getBoolean(Progress.EXEMPT)) {
            Progress.refreshMana(player);
        }
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0 && player.isAlive()) {
            look(player);
            if (!player.getPersistentData().getBoolean(Progress.EXEMPT)) {
                Inquiry.look(player);
            }
        }
    }

    public static void look(ServerPlayer player) {
        MagicData data = Magic.get(player);
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof FocusItem focus) {
                Progress.complete(player, Milestone.FIRST_FOCUS);
                var parts = focus.parts(stack);
                if (parts.color() != focus.defaults().color() || parts.shape() != focus.defaults().shape()) {
                    Progress.complete(player, Milestone.CRYSTAL);
                }
                if (stack.is(ModItems.ARCANE_STAFF.get())) {
                    Progress.complete(player, Milestone.STAFF);
                }
            }
        }
        if (ModItems.has(player, "manuscript_page")) {
            Progress.complete(player, Milestone.TORN_PAGE);
        }
        if (data.known.size() >= 10) {
            Progress.complete(player, Milestone.TEN_SPELLS);
        }
        if (data.attuned.size() >= 2) {
            Progress.complete(player, Milestone.SECOND_PATH);
        }
        if (data.counters.entrySet().stream().anyMatch(e -> e.getKey().startsWith("mastery.") && e.getValue() >= 50)) {
            Progress.complete(player, Milestone.PRACTISED);
        }
    }

    @SubscribeEvent
    static void death(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Creature creature) || creature.level().isClientSide
                || creature.isImage()) {
            return;
        }
        CreatureType type = creature.creature();
        Milestone deed = deed(type);
        Spell taught = taught(type);
        if (deed == null && taught == null) {
            return;
        }
        for (var player : ((ServerLevel) creature.level()).players()) {
            if (!player.isSpectator()
                    && (player == event.getSource().getEntity() || player.distanceTo(creature) <= CREDIT)) {
                if (deed != null) {
                    Progress.complete(player, deed);
                }
                if (taught != null) {
                    Magic.learn(player, taught);
                }
                if (Inquiry.POWERS.contains(type)) {
                    Inquiry.ended(player, type);
                }
            }
        }
    }

    static Spell taught(CreatureType type) {
        return switch (type) {
            case HOLLOW_KING -> Spell.RAISE_DEAD;
            case SLEEPER_BELOW -> Spell.DECOY;
            case ONE_BEYOND -> Spell.REWIND;
            case PALE_ARCHITECT -> Spell.VOID_DOOR;
            case STARLESS_MOTHER -> Spell.SPORE_CLOUD;
            case STORM_STAG -> Spell.CHAIN_LIGHTNING;
            case LEY_DEVOURER -> Spell.WARD_AREA;
            default -> null;
        };
    }

    private static Milestone deed(CreatureType type) {
        return switch (type) {
            case FAILED_APPRENTICE -> Milestone.APPRENTICE;
            case HOLLOW_KING -> Milestone.HOLLOW_KING;
            case SLEEPER_BELOW -> Milestone.SLEEPER_BELOW;
            case ONE_BEYOND -> Milestone.ONE_BEYOND;
            case PALE_ARCHITECT -> Milestone.PALE_ARCHITECT;
            case STARLESS_MOTHER -> Milestone.STARLESS_MOTHER;
            case STORM_STAG, BONE_CARAVAN, LEY_DEVOURER -> Milestone.FIELD_HUNT;
            default -> null;
        };
    }
}
