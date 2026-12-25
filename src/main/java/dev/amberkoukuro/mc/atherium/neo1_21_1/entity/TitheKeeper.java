package dev.amberkoukuro.mc.atherium.neo1_21_1.entity;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

import java.util.*;

final class TitheKeeper implements Brain, Merchant {
    static final int STAYS = 3600;

    private Creature self;
    private Player customer;
    private MerchantOffers offers;
    private int age;

    private static MerchantOffer sell(int emeralds, ItemLike item, int count, int times) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(item, count), times, 0, 0);
    }

    private static MerchantOffer sell(int emeralds, ItemLike also, ItemLike item, int times) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), Optional.of(new ItemCost(also)),
                new ItemStack(item), times, 0, 0);
    }

    private static MerchantOffer buy(ItemLike item, int count, int emeralds, int times) {
        return new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD, emeralds), times, 0, 0);
    }

    static MerchantOffers stall(Random random) {
        MerchantOffers out = new MerchantOffers();
        out.add(buy(Items.PAPER, 16, 1, 16));
        out.add(buy(Items.AMETHYST_SHARD, 8, 1, 12));
        out.add(sell(1, item("chalk"), 3, 8));
        out.add(sell(4, item("manuscript_page"), 1, 6));
        List<MerchantOffer> deep = new ArrayList<>(List.of(
                sell(5, item("witness_candle"), 1, 2),
                sell(4, item("ritual_pillar"), 2, 4),
                sell(3, item("pedestal"), 1, 4),
                sell(8, item("mana_flask"), 1, 2),
                sell(9, item("memory_salt"), 1, 2),
                sell(7, item("aether_bloom"), 3, 3),
                sell(10, Items.ECHO_SHARD, 1, 3),
                sell(12, Items.PHANTOM_MEMBRANE, 2, 3),
                sell(16, Items.BOOK, item("grimoire"), 1),
                sell(18, Items.AMETHYST_SHARD, item("moonstone_pendant"), 1),
                sell(20, Items.ECHO_SHARD, item("echo_phial"), 1),
                sell(14, Items.ENDER_PEARL, 4, 2)));
        Collections.shuffle(deep, random);
        deep.stream().limit(5).forEach(out::add);
        return out;
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(Atherium.id(id));
    }

    @Override
    public void init(Creature self) {
        this.self = self;
    }

    @Override
    public boolean melee() {
        return false;
    }

    @Override
    public void tick(Creature self, ServerLevel level) {
        if (age == 0) {
            self.setScripted(true);
            sound(SoundEvents.AMETHYST_BLOCK_CHIME);
        }
        age++;
        if (customer != null && (!customer.isAlive() || customer.distanceToSqr(self) > 64)) {
            close();
        }
        Player near = customer != null ? customer : level.getNearestPlayer(self, 12);
        if (near != null) {
            float yaw = (float) Math.toDegrees(Math.atan2(-(near.getX() - self.getX()), near.getZ() - self.getZ()));
            self.setYRot(yaw);
            self.yBodyRot = self.yHeadRot = yaw;
        }
        if (age % 8 == 0) {
            level.sendParticles(ParticleTypes.WAX_OFF, self.getX(), self.getY() + 0.3, self.getZ(), 1, 0.5, 0.2, 0.5,
                    0);
        }
        if (age >= STAYS && customer == null) {
            leave(level);
        }
    }

    private void close() {
        if (customer instanceof ServerPlayer player
                && player.containerMenu instanceof MerchantMenu) {
            player.closeContainer();
        }
        customer = null;
    }

    private void leave(ServerLevel level) {
        close();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, self.getX(), self.getY() + 1.2, self.getZ(), 60, 0.3, 0.8,
                0.3, 0.05);
        sound(SoundEvents.AMETHYST_BLOCK_RESONATE);
        self.discard();
    }

    private void sound(SoundEvent sound) {
        self.level().playSound(null, self.getX(), self.getY() + 1, self.getZ(), sound, SoundSource.NEUTRAL, 1, 0.8F);
    }

    @Override
    public float incoming(Creature self, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return amount;
        }
        if (source.getEntity() instanceof ServerPlayer player && self.level() instanceof ServerLevel level) {
            player.sendSystemMessage(Component.translatable("message.atherium.keeper.offended"));
            leave(level);
        }
        return 0;
    }

    @Override
    public boolean interact(Creature self, ServerPlayer player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return false;
        }
        if (customer != null && customer != player && customer.containerMenu
                instanceof MerchantMenu) {
            player.displayClientMessage(Component.translatable("message.atherium.keeper.busy"), true);
            return true;
        }
        setTradingPlayer(player);
        openTradingScreen(player, self.getDisplayName(), 1);
        return true;
    }

    @Override
    public Player getTradingPlayer() {
        return customer;
    }

    @Override
    public void setTradingPlayer(Player player) {
        customer = player;
    }

    @Override
    public MerchantOffers getOffers() {
        if (offers == null) {
            offers = stall(new Random(self.getUUID().getLeastSignificantBits()));
        }
        return offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        sound(SoundEvents.AMETHYST_BLOCK_CHIME);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    public boolean isClientSide() {
        return self.level().isClientSide;
    }

    @Override
    public void save(CompoundTag tag) {
        tag.putInt("age", age);
        if (offers != null) {
            MerchantOffers.CODEC.encodeStart(self.registryAccess().createSerializationContext(NbtOps.INSTANCE), offers)
                    .ifSuccess(written -> tag.put("offers", written));
        }
    }

    @Override
    public void load(CompoundTag tag) {
        age = Math.max(1, tag.getInt("age"));
        self.setScripted(true);
        if (tag.contains("offers")) {
            MerchantOffers.CODEC.parse(self.registryAccess().createSerializationContext(NbtOps.INSTANCE),
                    tag.get("offers")).ifSuccess(read -> offers = read);
        }
    }
}
