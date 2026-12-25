package dev.amberkoukuro.mc.atherium.neo1_21_1.gametest;

import com.mojang.authlib.GameProfile;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.BlockActions;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PillarBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.RuneBlock;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.Cataclysms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.chronos.Chronos;
import dev.amberkoukuro.mc.atherium.neo1_21_1.client.spellkit.CameraPath;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.Card;
import dev.amberkoukuro.mc.atherium.neo1_21_1.deck.FoolsDeck;
import dev.amberkoukuro.mc.atherium.neo1_21_1.divine.Divinity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.divine.Relic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalShape;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.glass.HallOfGlass;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.HourAbility;
import dev.amberkoukuro.mc.atherium.neo1_21_1.hour.ThirteenthHour;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.ItemActions;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.PartItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.School;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.maw.AbyssalMaw;
import dev.amberkoukuro.mc.atherium.neo1_21_1.overlap.MatrixOverlap;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Inquiry;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Milestone;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Progress;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Stage;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmCombo;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmMove;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModTabs;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Crits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.CastResult;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Servants;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.*;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.Figure;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarAbility;
import dev.amberkoukuro.mc.atherium.neo1_21_1.stars.StarCartographer;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Combo;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordStrike;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.Builder;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.DecrepitTreeFeature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowStructures;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.KingSeats;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.Ruins;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

@GameTestHolder(Atherium.MODID)
@PrefixGameTestTemplate(false)
public final class AtheriumGameTests {
    private static final String EMPTY = "empty";
    private static final BlockPos FOCUS = new BlockPos(4, 1, 4);

    private AtheriumGameTests() {
    }

    @GameTest(template = EMPTY)
    public static void castingSpendsMana(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertTrue(Mana.get(player).mana() == ManaData.max(), "a new player starts full");
        helper.assertTrue(Magic.get(player).count(Mana.SPENT) == 0, "nothing spent yet");
        helper.assertTrue(cast(player, Spell.ARCANE_BOLT) == CastResult.SUCCESS, "bolt should cast");
        near(helper, Mana.get(player).mana(), ManaData.max() - Casting.cost(player, Spell.ARCANE_BOLT, FocusParts.WAND), "bolt cost");
        helper.assertTrue(Magic.get(player).count(Mana.SPENT) == 1, "the first spending is remembered");

        Mana.get(player).set(1);
        helper.assertTrue(cast(player, Spell.ARCANE_BOLT) == CastResult.NO_MANA, "bolt needs mana");
        near(helper, Mana.get(player).mana(), 1, "a failed cast costs nothing");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void manaRegenerates(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        RegionData.of(helper.getLevel()).drain(helper.getLevel(), player.blockPosition(), -100_000, null);
        Mana.get(player).set(10);
        for (int tick = 0; tick < 20; tick++) {
            Mana.tick(player);
        }
        near(helper, Mana.get(player).mana(), 12, "one second of regeneration");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void manaAndShieldAreSaved(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mana.get(player).set(37);
        Mana.setShield(player, true);
        CompoundTag saved = player.saveWithoutId(new CompoundTag());

        ServerPlayer reloaded = player(helper);
        reloaded.load(saved);
        near(helper, Mana.get(reloaded).mana(), 37, "saved mana");
        helper.assertTrue(Mana.get(reloaded).shield(), "saved shield");
        helper.getLevel().getServer().getPlayerList().remove(reloaded);
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void shieldAbsorbsUntilManaRunsOut(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertTrue(cast(player, Spell.MANA_SHIELD) == CastResult.SUCCESS, "shield should raise");
        Mana.get(player).set(30);
        near(helper, Mana.absorb(player, 4), 0, "fully absorbed");
        near(helper, Mana.get(player).mana(), 18, "3 mana per damage");
        near(helper, Mana.absorb(player, 10), 4, "only 6 damage can be paid for");
        helper.assertTrue(!Mana.get(player).shield(), "an empty shield drops");
        near(helper, Mana.absorb(player, 5), 5, "no shield, no absorption");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void blinkMovesForwardButNotThroughWalls(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (int x = 0; x < 9; x++) {
            for (int y = 1; y < 5; y++) {
                helper.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
            }
        }
        Vec3 start = player.position();
        helper.assertTrue(cast(player, Spell.BLINK) == CastResult.SUCCESS, "blink should cast");
        double moved = player.getZ() - start.z;
        helper.assertTrue(moved >= 1, "should have moved forward, moved " + moved);
        helper.assertTrue(player.getZ() < helper.absoluteVec(new Vec3(0, 0, 6)).z, "stops before the wall");

        float mana = Mana.get(player).mana();
        helper.assertTrue(cast(player, Spell.BLINK) == CastResult.BLOCKED, "no room left");
        near(helper, Mana.get(player).mana(), mana, "a blocked blink is free");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void boltHurtsWhatItHits(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 6));
        float health = zombie.getHealth();
        ArcaneBolt bolt = new ArcaneBolt(helper.getLevel(), player);
        bolt.shootFromRotation(player, 0, 0, 0, 1.8F, 0);
        helper.getLevel().addFreshEntity(bolt);
        helper.succeedWhen(() -> {
            helper.assertTrue(zombie.getHealth() < health, "zombie should be hurt");
            helper.assertTrue(bolt.isRemoved(), "bolt should be gone");
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(template = EMPTY)
    public static void onlyLearntSpellsCanBeSelected(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Magic.select(player, "fire_lash");
        helper.assertTrue(Magic.get(player).selected.equals("arcane_bolt"), "unknown spell refused");
        helper.assertTrue(cast(player, Spell.FIRE_LASH) == CastResult.UNAVAILABLE, "cannot cast unknown");
        Magic.learn(player, Spell.FIRE_LASH);
        Magic.select(player, "fire_lash");
        helper.assertTrue(Magic.get(player).selected.equals("fire_lash"), "learnt spell selected");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void knowledgeIsSaved(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Magic.learn(player, Spell.HASTE);
        Magic.get(player).forbidden = 7;
        ServerPlayer reloaded = player(helper);
        reloaded.load(player.saveWithoutId(new CompoundTag()));
        helper.assertTrue(Magic.get(reloaded).known.contains("haste"), "spell kept");
        helper.assertTrue(Magic.get(reloaded).forbidden == 7, "knowledge kept");
        helper.getLevel().getServer().getPlayerList().remove(reloaded);
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void blazeStripsArmorUpToTheCap(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = target(helper);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(20);
        double armor = zombie.getAttributeValue(Attributes.ARMOR);
        Residues.apply(zombie, Residue.BLAZE, player, 4);
        near(helper, (float) zombie.getAttributeValue(Attributes.ARMOR), (float) (armor * 0.5), "one stack");
        for (int i = 0; i < 8; i++) {
            Residues.apply(zombie, Residue.BLAZE, player, 4);
        }
        helper.assertTrue(Residues.stacks(zombie, Residue.BLAZE) == 5, "five stacks at most");
        near(helper, (float) zombie.getAttributeValue(Attributes.ARMOR), (float) (armor * 0.05), "95% cap");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void entropyAndFreezeFollowTheNotes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = target(helper);
        float max = zombie.getMaxHealth();
        Residues.apply(zombie, Residue.ENTROPY, player, 4);
        near(helper, zombie.getMaxHealth(), max * 0.9F, "first stack");
        for (int i = 0; i < 8; i++) {
            Residues.apply(zombie, Residue.ENTROPY, player, 4);
        }
        near(helper, zombie.getMaxHealth(), max * 0.7F, "30% cap");

        Zombie frozen = target(helper);
        for (int i = 0; i < 5; i++) {
            Residues.apply(frozen, Residue.FREEZE, player, 3);
        }
        near(helper, Crits.chance(player, frozen), 0.55F, "base 5% plus 50% from freeze");
        near(helper, Crits.bonus(player, 1.2F), 1.7F, "overflow adds to crit damage");
        near(helper, Crits.bonus(player, 0.5F), 1.5F, "default crit damage");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void asecondResidueReactsAndConsumesBoth(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Zombie zombie = target(helper);
        Residues.apply(zombie, Residue.BLAZE, player, 4);
        float health = zombie.getHealth();
        Residues.apply(zombie, Residue.FREEZE, player, 4);
        helper.assertTrue(Residues.stacks(zombie, Residue.BLAZE) == 0, "blaze consumed");
        helper.assertTrue(Residues.stacks(zombie, Residue.FREEZE) == 0, "freeze consumed");
        helper.assertTrue(zombie.getHealth() < health, "fracture deals damage");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void overcastingIsDeliberateAndCostsEntropy(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mana.get(player).set(1);
        helper.assertTrue(cast(player, Spell.ARCANE_BOLT) == CastResult.NO_MANA, "never by accident");
        Casting.setOvercasting(player, true);
        float aether = RegionData.of(helper.getLevel()).aether(helper.getLevel(), player.blockPosition());
        helper.assertTrue(cast(player, Spell.ARCANE_BOLT) == CastResult.SUCCESS, "overcast");
        helper.assertTrue(Magic.get(player).entropy > 0, "entropy gained");
        helper.assertTrue(RegionData.of(helper.getLevel()).aether(helper.getLevel(), player.blockPosition()) < aether,
                "aether drawn from the land");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void crystalsSwapAndTheOldOneComesBack(GameTestHelper helper) {
        ItemStack wand = new ItemStack(ModItems.APPRENTICE_WAND.get());
        ItemStack crystal = ModItems.FOCUS_CRYSTAL.get()
                .of(FocusParts.WAND.withCrystal(CrystalColor.EMBER, CrystalShape.ORB));
        var input = CraftingInput.of(2, 1, List.of(wand, crystal));
        var recipe = helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "assembly recipe");
        ItemStack result = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        FocusParts parts = result.get(ModComponents.PARTS);
        helper.assertTrue(parts.color() == CrystalColor.EMBER && parts.shape() == CrystalShape.ORB, "new crystal");
        var left = recipe.get().value().getRemainingItems(input);
        helper.assertTrue(PartItem.parts(left.get(1)).color() == CrystalColor.ARCANE, "old crystal returned");

        ItemStack staffFrame = ModItems.FOCUS_FRAME.get().of(FocusParts.WAND.withFrame(FocusFrame.CROOK));
        helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,
                        CraftingInput.of(2, 1, List.of(wand, staffFrame)), helper.getLevel()).isEmpty(),
                "a staff frame does not fit a wand");
        helper.succeed();
    }

    private static void circle(GameTestHelper helper, Tier tier, Item... offerings) {
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        helper.setBlock(FOCUS, ModBlocks.get("ritual_focus"));
        for (BlockPos spot : Circle.ring(FOCUS, tier.radius)) {
            helper.setBlock(spot, ModBlocks.get("chalk_line"));
        }
        for (int i = 0; i < offerings.length; i++) {
            helper.setBlock(pedestal(i), ModBlocks.get("pedestal"));
            ((PedestalEntity) helper.getBlockEntity(pedestal(i))).setItem(new ItemStack(offerings[i]));
        }
    }

    private static BlockPos pedestal(int i) {
        int[][] spots = {{-1, 0}, {1, 0}, {0, 1}, {0, -1}};
        return FOCUS.offset(spots[i][0], 0, spots[i][1]);
    }

    private static ItemStack offered(GameTestHelper helper, int i) {
        return ((PedestalEntity) helper.getBlockEntity(pedestal(i))).item();
    }

    private static boolean work(GameTestHelper helper, ServerPlayer player) {
        return Rites.use(player, helper.absolutePos(FOCUS));
    }

    private static boolean working(GameTestHelper helper) {
        return Rites.running(helper.getLevel(), helper.absolutePos(FOCUS));
    }

    private static void skip(GameTestHelper helper, int ticks) {
        Rites.skip(helper.getLevel(), helper.absolutePos(FOCUS), ticks);
    }

    @GameTest(template = EMPTY)
    public static void riteNeedsItsCircleAndUsesOfferingsAtTheEnd(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        circle(helper, Tier.LESSER, Items.GLOWSTONE_DUST, Items.QUARTZ);
        BlockPos stroke = Circle.ring(FOCUS, 2).get(0);
        helper.setBlock(stroke, Blocks.AIR);
        helper.assertTrue(!work(helper, player), "a stroke is missing");
        helper.setBlock(stroke, ModBlocks.get("chalk_line"));
        var regions = RegionData.of(helper.getLevel());
        regions.addEntropy(helper.getLevel(), helper.absolutePos(FOCUS), 80);
        float dirty = regions.entropy(helper.getLevel(), helper.absolutePos(FOCUS));
        helper.assertTrue(work(helper, player), "the rite should begin");
        helper.assertTrue(!offered(helper, 0).isEmpty(), "nothing is used up at the start");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(working(helper), "it takes a while");
            skip(helper, Tier.LESSER.length);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(!working(helper), "it is over");
            helper.assertTrue(offered(helper, 0).isEmpty() && offered(helper, 1).isEmpty(), "consumed");
            helper.assertTrue(regions.entropy(helper.getLevel(), helper.absolutePos(FOCUS)) < dirty, "sanctified");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void riteLetGoCostsNothing(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        circle(helper, Tier.LESSER, Items.SUNFLOWER, Items.FEATHER);
        helper.assertTrue(work(helper, player), "the rite should begin");
        player.setShiftKeyDown(true);
        helper.assertTrue(!work(helper, player) && !working(helper), "sneaking lets it go");
        helper.assertTrue(!offered(helper, 0).isEmpty() && !offered(helper, 1).isEmpty(), "offerings kept");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void riteFailsWhenItsOfferingIsGone(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        circle(helper, Tier.LESSER, Items.SUNFLOWER, Items.FEATHER);
        helper.assertTrue(work(helper, player), "the rite should begin");
        skip(helper, 80);
        ((PedestalEntity) helper.getBlockEntity(pedestal(0))).setItem(ItemStack.EMPTY);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!working(helper), "it tears loose");
            helper.assertTrue(offered(helper, 1).isEmpty(), "the rest are flung off");
            helper.assertTrue(Magic.get(player).entropy > 0, "the surge leaves its mark");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 150)
    public static void riteIsBrokenByWhatGetsIn(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        circle(helper, Tier.LESSER, Items.SUNFLOWER, Items.FEATHER);
        helper.assertTrue(work(helper, player), "the rite should begin");
        var husks = new ArrayList<Mob>();
        for (int i = 0; i < 14; i++) {
            husks.add(helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 3)));
        }
        helper.runAfterDelay(75, () -> {
            helper.assertTrue(!working(helper), "overrun");
            husks.forEach(Mob::discard);
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void attunementRite(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        circle(helper, Tier.LESSER, Items.LAPIS_BLOCK, Items.AMETHYST_SHARD);
        helper.assertTrue(work(helper, player), "the rite should begin");
        skip(helper, Tier.LESSER.length);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(Magic.get(player).attuned.contains("arcana"), "attuned");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void greaterRiteNeedsPillars(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        circle(helper, Tier.GREATER, Items.BOOKSHELF, Items.BOOKSHELF,
                ModItems.stack("manuscript_page").getItem());
        helper.assertTrue(!work(helper, player), "no pillars yet");
        for (int[] at : Tier.GREATER.pillars()) {
            for (int y = 0; y < Tier.GREATER.pillarHeight; y++) {
                helper.setBlock(FOCUS.offset(at[0], y, at[1]), ModBlocks.get("ritual_pillar"));
            }
        }
        helper.assertTrue(work(helper, player), "the rite should begin");
        player.setShiftKeyDown(true);
        work(helper, player);
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void stagesOpenThingsUp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getPersistentData().remove(Progress.EXEMPT);
        circle(helper, Tier.LESSER, Items.GLOWSTONE_DUST, Items.QUARTZ);
        helper.assertTrue(!work(helper, player), "rites wait for Study");
        var astrolabe = ModItems.stack("twin_astrolabe").copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, astrolabe);
        helper.assertTrue(astrolabe.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).getResult()
                == InteractionResult.FAIL, "the Astrolabe waits for Beyond");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        for (Milestone deed : Milestone.of(Stage.AWAKENING)) {
            Progress.complete(player, deed);
        }
        helper.assertTrue(Progress.stage(Magic.get(player)) == Stage.STUDY, "all deeds done: on to Study");
        helper.assertTrue(Mana.get(player).cap() > ManaData.max(), "the pool widens");
        var advancement = helper.getLevel().getServer().getAdvancements().get(Atherium.id("progress/stage_study"));
        helper.assertTrue(advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone(),
                "advancement awarded");
        helper.assertTrue(work(helper, player), "now the rite begins");
        player.setShiftKeyDown(true);
        work(helper, player);

        Progress.set(player, Stage.BEYOND);
        helper.assertTrue(Progress.open(player, Stage.BEYOND), "nothing is closed at the last stage");
        Progress.set(player, Stage.AWAKENING);
        helper.assertTrue(!Progress.open(player, Stage.STUDY) && Mana.get(player).cap() == ManaData.max(), "reset");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void aPedestalBesideASmallRiteIsIgnored(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        circle(helper, Tier.LESSER, Items.SUNFLOWER, Items.FEATHER);
        BlockPos beside = FOCUS.offset(3, 0, 0);
        helper.setBlock(beside, ModBlocks.get("pedestal"));
        ((PedestalEntity) helper.getBlockEntity(beside)).setItem(new ItemStack(Items.APPLE));
        helper.assertTrue(work(helper, player), "the rite should begin");
        skip(helper, Tier.LESSER.length);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(offered(helper, 0).isEmpty(), "its own offerings are used");
            helper.assertTrue(!((PedestalEntity) helper.getBlockEntity(beside)).item().isEmpty(), "the other is not");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void theWiderManaPoolSurvivesDeath(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getPersistentData().remove(Progress.EXEMPT);
        Progress.set(player, Stage.PRACTICE);
        float cap = Mana.get(player).cap();
        helper.assertTrue(cap > ManaData.max(), "widened");
        var server = helper.getLevel().getServer();
        ServerPlayer again = server.getPlayerList().respawn(player, false,
                Entity.RemovalReason.KILLED);
        near(helper, Mana.get(again).cap(), cap, "the pool after death");
        helper.assertTrue(Progress.stage(Magic.get(again)) == Stage.PRACTICE, "the stage is kept");
        done(helper, again);
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void everyLesserRiteCanBeWorked(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var rites = helper.getLevel().registryAccess().registryOrThrow(Rituals.REGISTRY).holders()
                .filter(r -> r.value().tier() == Tier.LESSER && r.value().needs().isEmpty()).toList().iterator();
        workEach(helper, player, rites);
    }

    private static void workEach(GameTestHelper helper, ServerPlayer player,
                                 Iterator<net.minecraft.core.Holder.Reference<Ritual>> rites) {
        if (!rites.hasNext()) {
            var familiars = helper.getLevel().getEntitiesOfClass(Creature.class,
                    new AABB(helper.absolutePos(FOCUS)).inflate(6),
                    c -> c.isOwnedBy(player));
            helper.assertTrue(familiars.size() == 6, "a familiar from each binding: " + familiars.size());
            familiars.forEach(Creature::discard);
            keepers(helper).forEach(Creature::discard);
            done(helper, player);
            return;
        }
        var rite = rites.next();
        String name = rite.key().location().getPath();
        circle(helper, Tier.LESSER, rite.value().offerings().stream()
                .map(BuiltInRegistries.ITEM::get)
                .toArray(Item[]::new));
        helper.assertTrue(work(helper, player), name + " should begin");
        skip(helper, Tier.LESSER.length);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(!working(helper), name + " should be over");
            helper.assertTrue(offered(helper, 0).isEmpty() || offered(helper, 0).is(Items.BUCKET)
                    || offered(helper, 1).is(Items.BUCKET), name + " uses its offerings");
            workEach(helper, player, rites);
        });
    }

    @GameTest(template = EMPTY)
    public static void everyRiteNamesThingsThatExist(GameTestHelper helper) {
        var items = BuiltInRegistries.ITEM;
        var seen = new HashSet<String>();
        helper.getLevel().registryAccess().registryOrThrow(Rituals.REGISTRY).holders().forEach(holder -> {
            Ritual rite = holder.value();
            String name = holder.key().location().getPath(), argument = rite.argument().toUpperCase(Locale.ROOT);
            helper.assertTrue(rite.offerings().stream().allMatch(items::containsKey), name + ": offerings");
            helper.assertTrue(rite.offerings().size() <= 4, name + ": no more than there are places for");
            helper.assertTrue(seen.add(rite.offerings().stream().sorted().toList().toString()),
                    name + ": asks for the same things as another");
            switch (rite.kind()) {
                case "familiar", "summon" -> CreatureType.valueOf(argument);
                case "attune" -> School.valueOf(argument);
                case "item" -> helper.assertTrue(items.containsKey(ResourceLocation
                        .parse(rite.argument())), name + ": result");
                default -> helper.assertTrue(Kind.of(rite) != Kind.ITEM, name + ": unknown result");
            }
        });
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void deskTeachesOnlyWhatTheStageAllows(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getPersistentData().remove(Progress.EXEMPT);
        Progress.set(player, Stage.STUDY);
        for (int i = 0; i < 40; i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.stack("manuscript_page").copy());
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.INK_SAC));
            BlockActions.decipher(player, helper.absolutePos(FOCUS));
        }
        var known = Magic.get(player).known;
        helper.assertTrue(known.size() >= 10, "enough to practise with: " + known.size());
        helper.assertTrue(known.stream().map(Spell::byId).allMatch(s -> s.stage().ordinal() <= Stage.STUDY.ordinal()),
                "nothing above Study: " + known);
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void everyCreatureSpawnsAndTicks(GameTestHelper helper) {
        var spawned = new ArrayList<Entity>();
        for (CreatureType type : CreatureType.values()) {
            if (type != CreatureType.ASTRAL_LEVIATHAN) {
                spawned.add(helper.spawn(ModEntities.creature(type), new BlockPos(4, 1, 4)));
            }
        }
        helper.runAfterDelay(90, () -> {
            spawned.forEach(Entity::discard);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void chalkStrokesJoinAndTurn(GameTestHelper helper) {
        var chalk = (ChalkBlock) ModBlocks.get("chalk_line");
        var sides = ChalkBlock.class;
        BlockPos middle = new BlockPos(2, 2, 2);
        for (BlockPos pos : new BlockPos[]{middle, middle.north(), middle.east()}) {
            helper.setBlock(pos.below(), Blocks.STONE);
        }
        helper.setBlock(middle, chalk.drawnAt(helper.getLevel(), helper.absolutePos(middle), Direction.EAST));
        helper.assertTrue(helper.getBlockState(middle).getValue(
                ChalkBlock.FACING) == Direction.EAST, "facing");
        helper.setBlock(middle.north(), chalk);
        helper.setBlock(middle.east(), chalk);
        BlockState corner = helper.getBlockState(middle);
        helper.assertTrue(corner.getValue(ChalkBlock.side(Direction.NORTH)) && corner.getValue(ChalkBlock.side(Direction.EAST))
                        && !corner.getValue(ChalkBlock.side(Direction.SOUTH)) && !corner.getValue(ChalkBlock.side(Direction.WEST)),
                "corner " + corner);
        helper.assertTrue(helper.getBlockState(middle.north()).getValue(ChalkBlock.side(Direction.SOUTH)), "back link");
        helper.setBlock(middle.north(), Blocks.AIR);
        helper.assertTrue(!helper.getBlockState(middle).getValue(ChalkBlock.side(Direction.NORTH)), "unlink");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void pillarsJoinAndKeepsakesDoNotStack(GameTestHelper helper) {
        Block pillar = ModBlocks.get("ritual_pillar");
        BlockPos base = new BlockPos(2, 2, 2);
        for (int y = 0; y < 3; y++) {
            helper.setBlock(base.above(y), pillar);
        }
        var up = PillarBlock.UP;
        var down = PillarBlock.DOWN;
        helper.assertTrue(helper.getBlockState(base).getValue(up) && !helper.getBlockState(base).getValue(down),
                "base");
        helper.assertTrue(helper.getBlockState(base.above()).getValue(up)
                && helper.getBlockState(base.above()).getValue(down), "shaft");
        helper.assertTrue(!helper.getBlockState(base.above(2)).getValue(up), "capital");

        for (String id : new String[]{"ritual_dagger", "grimoire", "research_journal", "echo_ring", "aether_lens"}) {
            helper.assertTrue(ModItems.stack(id).getMaxStackSize() == 1, id + " stacks");
        }
        ServerPlayer player = player(helper);
        var dagger = ModItems.stack("ritual_dagger");
        player.setItemInHand(InteractionHand.MAIN_HAND, dagger);
        for (int i = 0; i < 2; i++) {
            player.setHealth(20);
            player.invulnerableTime = 0;
            dagger.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(dagger.getCount() == 1 && player.getMainHandItem() == dagger, "dagger used up");

        var hood = (ArmorItem) ModItems.stack("apprentice_hood").getItem();
        helper.assertTrue(hood.getMaterial().value().layers().get(0).texture(false).getNamespace()
                .equals(Atherium.MODID), "borrowed armour art");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dataFilesLoad(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (String name : new String[]{"ruined_observatory", "sunken_library", "wizard_tower",
                "overgrown_greenhouse", "catacomb", "frozen_clocktower", "mirage_palace", "failed_laboratory",
                "standing_stones"}) {
            helper.assertTrue(server.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .containsKey(Atherium.id(name)), name + " structure");
        }
        for (String name : new String[]{"astral_sea", "veil", "dreaming", "angled_city", "astral_wastes"}) {
            helper.assertTrue(server.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE)
                    .containsKey(Atherium.id(name)), name);
        }
        helper.assertTrue(server.registryAccess().registryOrThrow(Rituals.REGISTRY).size() == 44, "rituals");
        for (String recipe : new String[]{"apprentice_wand", "arcane_staff", "focus_crystal_ember", "assembly"}) {
            helper.assertTrue(server.getRecipeManager().byKey(Atherium.id(recipe)).isPresent(), recipe);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void spellEaterFeedsOnMagicButNotOnSteel(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature eater = creature(helper, CreatureType.SPELL_EATER);
        float health = eater.getHealth();
        helper.assertTrue(!eater.hurt(player.damageSources().indirectMagic(player, player), 8), "magic absorbed");
        helper.assertTrue(eater.getHealth() >= health && eater.modelScale() > 1, "it grows");
        eater.invulnerableTime = 0;
        helper.assertTrue(eater.hurt(player.damageSources().playerAttack(player), 8), "steel works");
        eater.discard();
        done(helper, player);
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void hollowKingIsSafeWhileHisCourtStands(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature king = creature(helper, CreatureType.HOLLOW_KING);
        Zombie courtier = target(helper);
        courtier.getPersistentData().putUUID("atherium:summoner", king.getUUID());
        helper.assertTrue(!king.hurt(player.damageSources().playerAttack(player), 20), "protected");
        courtier.discard();
        helper.assertTrue(king.hurt(player.damageSources().playerAttack(player), 20), "open once they fall");
        king.discard();
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void tortoiseHidesAndMimicWakes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature tortoise = creature(helper, CreatureType.MOSS_TORTOISE);
        tortoise.hurt(player.damageSources().playerAttack(player), 2);
        helper.assertTrue(tortoise.action() == Creature.Action.HIDDEN, "in its shell");
        Creature mimic = creature(helper, CreatureType.MIMIC_GRIMOIRE);
        helper.assertTrue(mimic.action() == Creature.Action.HIDDEN, "playing dead");
        mimic.hurt(player.damageSources().playerAttack(player), 2);
        helper.assertTrue(mimic.action() == Creature.Action.IDLE, "awake");
        tortoise.discard();
        mimic.discard();
        done(helper, player);
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void runeCrawlerEatsRunes(GameTestHelper helper) {
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        BlockPos rune = new BlockPos(4, 1, 6);
        helper.setBlock(rune, ModBlocks.get("sink_rune"));
        Creature crawler = helper.spawn(ModEntities.creature(CreatureType.RUNE_CRAWLER), new BlockPos(4, 1, 3));
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(rune).isAir(), "rune still there");
            crawler.discard();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void leyDevourerDrinksTheNexus(GameTestHelper helper) {
        Creature devourer = creature(helper, CreatureType.LEY_DEVOURER);
        devourer.setHealth(devourer.getMaxHealth() - 40);
        float hurt = devourer.getHealth();
        RegionData.of(helper.getLevel()).drain(helper.getLevel(), devourer.blockPosition(), -100_000, null);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(devourer.getHealth() > hurt, "healed from the nexus");
            devourer.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void hollowKingWaitsBeforeRaisingANewCourt(GameTestHelper helper) {
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        Creature king = creature(helper, CreatureType.HOLLOW_KING);
        Zombie dummy = target(helper);
        dummy.setInvulnerable(true);
        king.setTarget(dummy);
        Supplier<List<Mob>> court = () -> helper.getLevel().getEntitiesOfClass(Mob.class,
                king.getBoundingBox().inflate(64), m -> m.isAlive()
                        && m.getPersistentData().hasUUID("atherium:summoner")
                        && m.getPersistentData().getUUID("atherium:summoner").equals(king.getUUID()));
        helper.runAfterDelay(60, () -> {
            var members = court.get();
            helper.assertTrue(members.size() == 4, "four courtiers, got " + members.size());
            helper.assertTrue(members.stream().allMatch(m -> m.getArmorValue() >= 12
                    && m.getMainHandItem().isEnchanted()), "armoured and enchanted");
            members.forEach(Mob::discard);
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(court.get().isEmpty(), "no new court yet");
            var saved = new CompoundTag();
            king.addAdditionalSaveData(saved);
            int left = saved.getInt("court_cooldown");
            helper.assertTrue(left > 1500 && left < 1800, "cooldown running: " + left);
            king.discard();
            dummy.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void courtIsNeverRaisedBehindAWall(GameTestHelper helper) {
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        for (BlockPos wall : BlockPos.betweenClosed(1, 1, 1, 7, 6, 7)) {
            boolean edge = wall.getX() == 1 || wall.getX() == 7 || wall.getZ() == 1 || wall.getZ() == 7;
            if (edge) {
                helper.setBlock(wall, Blocks.STONE);
            }
        }
        Creature king = creature(helper, CreatureType.HOLLOW_KING);
        Zombie dummy = target(helper);
        dummy.setInvulnerable(true);
        dummy.setNoAi(true);
        king.setTarget(dummy);
        helper.runAfterDelay(50, () -> {
            var court = helper.getLevel().getEntitiesOfClass(Mob.class, king.getBoundingBox().inflate(16),
                    m -> m.getPersistentData().hasUUID("atherium:summoner")
                            && m.getPersistentData().getUUID("atherium:summoner").equals(king.getUUID()));
            var inside = new AABB(helper.absolutePos(new BlockPos(1, 1, 1)))
                    .minmax(new AABB(helper.absolutePos(new BlockPos(7, 6, 7))));
            helper.assertTrue(court.size() == 4, "four courtiers, got " + court.size());
            helper.assertTrue(court.stream().allMatch(m -> inside.contains(m.position())), "all inside the walls");
            court.forEach(Mob::discard);
            king.discard();
            dummy.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void hollowKingStructuresBuild(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos sky = helper.absolutePos(new BlockPos(0, 0, 0)).atY(150);
        level.setChunkForced(sky.getX() >> 4, sky.getZ() >> 4, true);
        for (HollowStructures design : HollowStructures.values()) {
            design.build(level, sky, Direction.SOUTH);
            helper.assertTrue(BlockPos.betweenClosedStream(sky.offset(-16, 0, 0), sky.offset(16, 20, 64))
                            .anyMatch(p -> level.getBlockState(p).is(Blocks.GOLD_BLOCK)),
                    design.name() + " has a crowned throne");
        }
        for (BlockPos p : BlockPos.betweenClosed(sky.offset(-19, -9, -2), sky.offset(19, 45, 66))) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        level.getEntitiesOfClass(Creature.class, new AABB(sky).inflate(70, 45, 70),
                c -> c.creature() == CreatureType.HOLLOW_KING).forEach(Creature::discard);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void decrepitTreeGrows(GameTestHelper helper) {
        BlockPos soil = new BlockPos(4, 0, 4);
        helper.setBlock(soil, Blocks.DIRT);
        DecrepitTreeFeature.plant(helper.getLevel(), helper.absolutePos(soil.above()),
                RandomSource.create(3));
        helper.assertTrue(helper.getBlockState(soil.above()).is(ModBlocks.get("withered_wood")), "a trunk");
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void kingsEncounterRunsFromThroneToExecution(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos sky = helper.absolutePos(new BlockPos(0, 0, 0)).atY(220);
        for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 5; z++) {
                level.setChunkForced((sky.getX() >> 4) + x, (sky.getZ() >> 4) + z, true);
            }
        }
        helper.runAfterDelay(40, () -> {
            HollowStructures.E.build(level, sky, Direction.SOUTH);
            var king = level.getEntitiesOfClass(Creature.class,
                    new AABB(sky).inflate(70), c -> c.creature() == CreatureType.HOLLOW_KING);
            helper.assertTrue(king.size() == 1, "one king on the throne");
            Creature hollow = king.getFirst();
            Arena arena = hollow.arena();
            ServerPlayer player = player(helper);
            var armour = new ItemStack[]{
                    new ItemStack(Items.DIAMOND_HELMET),
                    new ItemStack(Items.DIAMOND_CHESTPLATE)};
            helper.assertTrue(hollow.stage() == KingEncounter.Stage.DORMANT, "seated");
            helper.assertTrue(!hollow.hurt(player.damageSources().playerAttack(player), 50), "untouchable while seated");
            var inside = arena.at(0, 4.2, 23);
            helper.runAfterDelay(70, () -> player.teleportTo(inside.x, inside.y, inside.z));
            helper.runAfterDelay(80, () -> helper.assertTrue(hollow.stage() == KingEncounter.Stage.RISING,
                    "rising, was " + hollow.stage()));
            var graves = arena.at(0, 0, 4.5);
            helper.runAfterDelay(220, () -> {
                player.teleportTo(graves.x, graves.y, graves.z);
                player.addEffect(new MobEffectInstance(
                        MobEffects.DAMAGE_RESISTANCE, 2000, 4));
            });
            helper.runAfterDelay(580, () -> {
                helper.assertTrue(hollow.stage() == KingEncounter.Stage.FIGHT, "fighting, was " + hollow.stage());
                helper.assertTrue(level.getBlockState(arena.centre().offset(11, 2, 0)).is(ModBlocks.WARD.get()), "warded");
                helper.assertTrue(arena.radius(hollow.position()) < 10, "king is inside");
            });
            helper.runAfterDelay(680, () -> {
                player.removeAllEffects();
                player.invulnerableTime = 0;
                var unbreaking = level.registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.UNBREAKING);
                for (var piece : Map.of(
                        EquipmentSlot.HEAD, armour[0],
                        EquipmentSlot.CHEST, armour[1]).entrySet()) {
                    piece.getValue().enchant(unbreaking, 3);
                    player.setItemSlot(piece.getKey(), piece.getValue());
                }
                player.setHealth(1);
                player.hurt(player.damageSources().mobAttack(hollow), 12);
                helper.assertTrue(player.isAlive() && hollow.stage() == KingEncounter.Stage.EXECUTION,
                        "death taken over, was " + hollow.stage());
            });
            helper.runAfterDelay(680 + KingEncounter.KILL_TICK + 10, () -> {
                helper.assertTrue(!player.isAlive(), "executed");
                for (var piece : armour) {
                    helper.assertTrue(!piece.isEmpty() && piece.getDamageValue() < 20,
                            "armour survives the execution, damage " + piece.getDamageValue());
                }
                helper.assertTrue(hollow.stage() == KingEncounter.Stage.DORMANT, "back on the throne");
                helper.assertTrue(level.getBlockState(arena.centre().offset(11, 2, 0)).isAir(), "ward down");
                for (int grave = 0; grave < Arena.COURT.length; grave++) {
                    helper.assertTrue(level.getBlockState(BlockPos.containing(arena.grave(grave)).below(2))
                            .is(Blocks.CHEST), "a chest under grave " + grave);
                }
                var seats = KingSeats.of(level);
                hollow.kill();
                helper.assertTrue(seats.waiting(arena.centre()), "his return is booked");
                seats.tick(level);
                helper.assertTrue(seats.waiting(arena.centre()), "not before time");
                var clock = (ServerLevelData) level.getLevelData();
                long now = level.getGameTime();
                clock.setGameTime(now + KingSeats.RESPAWN_TICKS - 1);
                seats.tick(level);
                helper.assertTrue(seats.waiting(arena.centre()), "not a tick early");
                clock.setGameTime(now + KingSeats.RESPAWN_TICKS);
                seats.tick(level);
                clock.setGameTime(now);
                helper.assertTrue(!seats.waiting(arena.centre()), "back on time");
                var returned = level.getEntitiesOfClass(Creature.class,
                        new AABB(arena.centre()).inflate(70),
                        c -> c.creature() == CreatureType.HOLLOW_KING && c.isAlive()
                                && c.arena().centre().equals(arena.centre()));
                helper.assertTrue(returned.size() == 1 && returned.getFirst().stage() == KingEncounter.Stage.DORMANT,
                        "one King, seated: " + returned.size());
                returned.getFirst().discard();
                for (BlockPos p : BlockPos.betweenClosed(sky.offset(-19, -9, -2), sky.offset(19, 45, 66))) {
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16);
                }
                done(helper, player);
            });
        });
    }

    @GameTest(template = EMPTY)
    public static void everyRuinDrawsInsideItsFootprintAndGenerates(GameTestHelper helper) {
        var level = helper.getLevel();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 0, 0)).atY(100);
        for (var design : Ruins.values()) {
            var drawing = Builder.draw(design, origin,
                    Direction.SOUTH, 7);
            helper.assertTrue(structures.containsKey(Atherium.id(design.id())),
                    design.id() + " is registered for world generation");
            int chests = 0;
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-design.halfWidth() - 1, -design.below() - 1, -2),
                    origin.offset(design.halfWidth() + 1, design.height() + 1, design.depth() + 1))) {
                if (drawing.get(p).is(Blocks.CHEST)) {
                    chests++;
                }
            }
            helper.assertTrue(chests > 0, design.id() + " holds a chest");
        }
        helper.assertTrue(structures.containsKey(Atherium.id("kings_seat")),
                "the King's Seat generates");
        for (var table : new String[]{"grave/wren", "library_vault", "standing_stones"}) {
            var key = ResourceKey.create(Registries.LOOT_TABLE,
                    Atherium.id("chests/" + table));
            helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(key)
                    != LootTable.EMPTY, table + " loads");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeTabsHoldEverythingOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        var params = new CreativeModeTab.ItemDisplayParameters(
                level.enabledFeatures(), true, level.registryAccess());
        var seen = new HashMap<Item, String>();
        for (var tab : ModTabs.ALL) {
            tab.get().buildContents(params);
            String name = tab.getId().getPath();
            helper.assertTrue(!tab.get().getDisplayItems().isEmpty(), name + " is empty");
            for (var stack : tab.get().getDisplayItems()) {
                String other = seen.put(stack.getItem(), name);
                helper.assertTrue(other == null || other.equals(name), stack + " is in two tabs");
            }
        }
        for (var item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals("atherium") && !id.getPath().equals("arcane_bolt")) {
                helper.assertTrue(seen.containsKey(item), id + " is in no tab");
            }
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "fixes")
    public static void renamedTrinketsStillWork(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ItemStack band = ModItems.stack("causal_band");
        band.set(DataComponents.CUSTOM_NAME,
                Component.literal("Nan's ring"));
        player.getInventory().add(band);
        helper.assertTrue(ModItems.has(player, "causal_band"), "a renamed trinket is still carried");
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "fixes")
    public static void bloodPriceIsPaidInBlood(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mana.setShield(player, true);
        Mana.get(player).set(30);
        ItemStack dagger = ModItems.stack("ritual_dagger");
        player.setItemInHand(InteractionHand.MAIN_HAND, dagger);
        float health = player.getHealth();
        helper.assertTrue(ItemActions.ritualDagger(player, dagger),
                "the cut");
        near(helper, player.getHealth(), health - 4, "health, shield or no shield");
        near(helper, Mana.get(player).mana(), 50, "mana");
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "fixes")
    public static void yourOwnDeadAreNotEnemies(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob mob = Servants.raise(player, EntityType.ZOMBIE, 200);
        helper.assertTrue(mob != null, "raised");
        helper.assertTrue(!Targeting.isEnemy(player, mob), "not something to aim a spell at");
        Residues.apply(mob, Residue.FREEZE, player, 4);
        helper.assertTrue(Residues.stacks(mob, Residue.FREEZE) == 0, "not frozen by its master");
        Vec3 where = new Vec3(5, 0, 5);
        helper.assertTrue(Targeting.clusters(List.of(), where, 1, 16).getFirst().equals(where),
                "a lone strike with nobody about lands where it was meant");
        mob.discard();
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "rune_sensor", timeoutTicks = 220)
    public static void sensorRuneKeepsItsArray(GameTestHelper helper) {
        String[] runes = {"source_rune", "sensor_rune", "effect_rune"};
        for (int i = 0; i < runes.length; i++) {
            helper.setBlock(new BlockPos(3 + i, 1, 3), ModBlocks.get(runes[i]));
        }
        var zombie = target(helper);
        BlockPos sensor = new BlockPos(4, 1, 3);
        for (int tick : new int[]{60, 100, 140, 180}) {
            helper.runAtTickTime(tick, () -> helper.assertTrue(helper.getBlockState(sensor)
                            .getValue(RuneBlock.POWERED),
                    "the sensor stays lit while the monster is there"));
        }
        helper.runAtTickTime(200, () -> {
            zombie.discard();
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY, batch = "blade_logic")
    public static void bladeCombosAndAim(GameTestHelper helper) {
        int state = Combo.START;
        for (SwordStrike expected : new SwordStrike[]{SwordStrike.SLASH, SwordStrike.CROSS, SwordStrike.LANCE}) {
            Combo.Step step = Combo.next(state, Combo.Press.TAP);
            helper.assertTrue(step.move() == expected, "tap chain: " + step.move());
            state = step.next();
        }
        helper.assertTrue(state == Combo.START, "the chain comes round");
        helper.assertTrue(Combo.next(Combo.START, Combo.Press.HOLD).move() == SwordStrike.FALL, "hold");
        helper.assertTrue(Combo.next(Combo.CROSSED, Combo.Press.HOLD).move() == SwordStrike.SCISSOR, "tap tap hold");
        helper.assertTrue(Combo.next(Combo.FALLEN, Combo.Press.TAP).move() == SwordStrike.WHIRL, "hold tap");

        List<Vec3> crowd = List.of(new Vec3(30, 0, 0), new Vec3(0, 0, 0), new Vec3(1, 0, 1), new Vec3(2, 0, 0),
                new Vec3(0, 0, 2));
        List<Vec3> points = Targeting.clusters(crowd, Vec3.ZERO, 6, 6);
        helper.assertTrue(points.size() == 6, "six swords, got " + points.size());
        helper.assertTrue(points.get(0).distanceTo(new Vec3(0.75, 0, 0.75)) < 2, "the crowd first: " + points.get(0));
        helper.assertTrue(points.get(1).distanceTo(new Vec3(30, 0, 0)) < 1, "then the straggler: " + points.get(1));
        helper.assertTrue(Targeting.clusters(List.of(), new Vec3(5, 0, 5), 6, 6).size() == 6, "with nobody");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "blade_draw", timeoutTicks = 100)
    public static void bladeDrawsFliesAndSheathes(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        helper.assertTrue(!player.mayFly(), "no flight to begin with");
        Swords.use(player);
        helper.assertTrue(Swords.pose(player) == Swords.HOVER && player.mayFly(), "drawn and able to fly");
        helper.assertTrue(Mana.get(player).mana() < ManaData.max(), "drawing costs mana");
        Swords.use(player);
        helper.assertTrue(Swords.pose(player) == Swords.NONE && !player.mayFly(), "sheathed and grounded");

        Swords.use(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(Swords.pose(player) == Swords.NONE && !player.mayFly(), "no blade, no swords");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "blade_slash", timeoutTicks = 100)
    public static void bladeAttacksEnemiesNotVillagers(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 5));
        Mob villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(5, 1, 5));
        Swords.press(player, Swords.Button.TAP);
        helper.assertTrue(Mana.get(player).mana() == ManaData.max(), "nothing happens with the swords away");
        Swords.use(player);
        Swords.press(player, Swords.Button.TAP);
        helper.runAfterDelay(9, () -> {
            float after = husk.getHealth();
            helper.assertTrue(after < husk.getMaxHealth(), "the slash lands");
            helper.assertTrue(villager.getHealth() == villager.getMaxHealth(), "villagers are spared");
            Swords.press(player, Swords.Button.TAP);
            helper.runAfterDelay(9, () -> {
                helper.assertTrue(husk.getHealth() < after, "and the cross after it");
                done(helper, player);
            });
        });
    }

    @GameTest(template = EMPTY, batch = "blade_dance", timeoutTicks = 100)
    public static void swordDanceStrengthensSpells(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 5));
        Swords.use(player);
        Swords.press(player, Swords.Button.SWORD_DANCE);
        helper.assertTrue(Swords.pose(player) == Swords.WINGS && player.hasEffect(SwordEffects.DANCE), "wings");
        husk.hurt(helper.getLevel().damageSources().indirectMagic(player, player), 4);
        near(helper, husk.getHealth(), husk.getMaxHealth() - 6, "half as much again");

        SpellKits.clearCooldowns(player);
        Swords.press(player, Swords.Button.HEAVENLY_ARRAY);
        helper.assertTrue(!player.hasEffect(SwordEffects.DANCE), "the next skill ends the dance");
        float before = husk.getHealth();
        helper.runAfterDelay(SwordStrike.RELEASE.hit + 7, () -> {
            helper.assertTrue(husk.getHealth() < before, "the six swords fly out and strike");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "blade_array", timeoutTicks = 320)
    public static void heavenlyArrayGroundsThenHangs(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        Swords.use(player);
        Swords.press(player, Swords.Button.HEAVENLY_ARRAY);
        helper.assertTrue(Swords.arraySpinning(player), "the circle turns");
        Swords.use(player);
        helper.assertTrue(Swords.arraySpinning(player) && Swords.pose(player) == Swords.NONE, "no recall yet");
        helper.runAfterDelay(Swords.ARRAY_CAST + 4, () -> helper.assertTrue(!player.mayFly(), "out of flight"));
        helper.runAfterDelay(Swords.ARRAY_CAST + Swords.ARRAY_SPIN + 6, () -> {
            helper.assertTrue(!husk.isAlive() || husk.getHealth() < husk.getMaxHealth(), "swords rained on it");
            helper.assertTrue(Swords.arrayWaiting(player), "the swords hang there");
            Swords.use(player);
            helper.assertTrue(!Swords.arrayWaiting(player) && Swords.pose(player) == Swords.HOVER && player.mayFly(),
                    "and come back when called");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "blade_heavenfall", timeoutTicks = 300)
    public static void heavenfallProtectsAndFalls(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        Swords.use(player);
        Swords.press(player, Swords.Button.HEAVENFALL);
        helper.assertTrue(SpellKits.isProtected(player), "untouchable while it plays");
        float health = player.getHealth();
        player.hurt(helper.getLevel().damageSources().generic(), 5);
        near(helper, player.getHealth(), health, "no harm");
        helper.runAfterDelay(20, () -> helper.assertTrue(husk.isAlive(), "nothing has landed yet"));
        helper.runAfterDelay(Swords.FALL_IMPACT + Swords.FALL_SWORDS * Swords.FALL_STAGGER + 4, () -> {
            helper.assertTrue(!husk.isAlive(), "the great swords land, left " + husk.getHealth());
        });
        helper.runAfterDelay(Swords.FALL_LENGTH + 4, () -> {
            helper.assertTrue(!SpellKits.isProtected(player), "and the protection ends");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "blade_domain", timeoutTicks = 400)
    public static void myriadReturnCutsAndExecutes(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        husk.setHealth(400);
        Swords.use(player);
        Swords.press(player, Swords.Button.MYRIAD_RETURN);
        helper.runAfterDelay(Swords.DOMAIN_STRIKE - 4, () -> {
            helper.assertTrue(husk.getHealth() < 320, "cut again and again, left " + husk.getHealth());
            float before = husk.getHealth();
            helper.runAfterDelay(SwordStrike.EXECUTE.hit + 8, () -> {
                helper.assertTrue(before - husk.getHealth() > 100, "the last blade, took " + (before - husk.getHealth()));
                done(helper, player);
            });
        });
    }

    @GameTest(template = EMPTY, batch = "blade_pvp")
    public static void seekingSwordsLeaveBystandersAlone(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        boolean pvp = server.isPvpAllowed();
        server.setPvpAllowed(true);
        ServerPlayer caster = bladed(helper);
        ServerPlayer friend = player(helper);
        helper.assertTrue(!Targeting.isEnemy(caster, friend), "a bystander is not a target");
        caster.setLastHurtByMob(friend);
        helper.assertTrue(Targeting.isEnemy(caster, friend), "someone who hits you is");
        server.setPvpAllowed(pvp);
        server.getPlayerList().remove(friend);
        done(helper, caster);
    }

    @GameTest(template = EMPTY, batch = "realm_logic")
    public static void realmCombos(GameTestHelper helper) {
        var tap = RealmCombo.Press.TAP;
        var hold = RealmCombo.Press.HOLD;
        Set<RealmMove> reached = EnumSet.noneOf(RealmMove.class);
        for (var presses : new RealmCombo.Press[][]{{tap, tap, tap}, {tap, tap, hold}, {tap, hold}, {hold, tap},
                {hold, hold}}) {
            int state = RealmCombo.START;
            for (var press : presses) {
                RealmCombo.Step step = RealmCombo.next(state, press);
                reached.add(step.move());
                state = step.next();
            }
            helper.assertTrue(state == RealmCombo.START, "every chain comes round");
        }
        helper.assertTrue(reached.size() == RealmMove.values().length, "every move has an input: " + reached);
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "realm_form", timeoutTicks = 100)
    public static void realmFormFliesAndEnds(GameTestHelper helper) {
        ServerPlayer player = seamed(helper);
        helper.assertTrue(Realms.form(player) == Realms.NONE && !player.mayFly(), "nothing yet");
        Realms.use(player);
        helper.assertTrue(Realms.form(player) == Realms.FORM && player.mayFly(), "the form, with flight");
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "and some armour of its own");
        helper.assertTrue(Mana.get(player).mana() < ManaData.max(), "it costs mana");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(Realms.form(player) == Realms.NONE && !player.mayFly(), "no astrolabe, no form");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "realm_moves", timeoutTicks = 200)
    public static void realmComboStrikesEnemiesOnly(GameTestHelper helper) {
        ServerPlayer player = seamed(helper);
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        Mob villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(6, 1, 6));
        Realms.press(player, Realms.Button.TAP);
        helper.assertTrue(Mana.get(player).mana() == ManaData.max(), "nothing happens out of the form");
        Realms.use(player);
        Realms.press(player, Realms.Button.TAP);
        helper.runAfterDelay(RealmMove.LANCE.lockout + 1, () -> Realms.press(player, Realms.Button.TAP));
        helper.runAfterDelay(RealmMove.LANCE.lockout + RealmMove.CRESCENT.lockout + 3,
                () -> Realms.press(player, Realms.Button.TAP));
        helper.runAfterDelay(60, () -> {
            float taken = 500 - husk.getHealth();
            helper.assertTrue(taken > 40, "lance, crescent and convergence, took " + taken);
            helper.assertTrue(villager.getHealth() == villager.getMaxHealth(), "the villager is left be");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "realm_invert", timeoutTicks = 200)
    public static void inversionLiftsAndSlams(GameTestHelper helper) {
        ServerPlayer player = seamed(helper);
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        Realms.use(player);
        double floor = husk.getY();
        Realms.press(player, Realms.Button.INVERSION);
        helper.runAfterDelay(Realms.INVERSION_HANG, () -> helper.assertTrue(husk.getY() > floor + 2,
                "held aloft, at " + (husk.getY() - floor)));
        helper.runAfterDelay(Realms.INVERSION_END + 4, () -> {
            helper.assertTrue(500 - husk.getHealth() >= Realms.INVERSION_DAMAGE - 1,
                    "slammed, took " + (500 - husk.getHealth()));
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "realm_gate", timeoutTicks = 260)
    public static void heavensGateKeepsStriking(GameTestHelper helper) {
        ServerPlayer player = seamed(helper);
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        Realms.use(player);
        player.setXRot(20);
        Realms.press(player, Realms.Button.HEAVENS_GATE);
        helper.runAfterDelay(Realms.GATE_TICKS + 10, () -> {
            float taken = 500 - husk.getHealth();
            helper.assertTrue(taken >= Realms.GATE_DAMAGE * 10, "beam after beam, took " + taken);
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "realm_ascend", timeoutTicks = 200)
    public static void ascensionEchoesEveryMoveForNothing(GameTestHelper helper) {
        ServerPlayer player = seamed(helper);
        Mob husk = tough(helper, new BlockPos(4, 1, 7));
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        Realms.use(player);
        Realms.press(player, Realms.Button.DUAL_ASCENSION);
        helper.assertTrue(Realms.form(player) == Realms.ASCENDED, "ascended");
        helper.assertTrue(SpellKits.isProtected(player), "untouchable while it happens");
        helper.runAfterDelay(Realms.ASCENSION_CAST + 2, () -> {
            float mana = Mana.get(player).mana(), health = husk.getHealth();
            player.lookAt(EntityAnchorArgument.Anchor.EYES,
                    husk.getBoundingBox().getCenter());
            Realms.press(player, Realms.Button.TAP);
            helper.assertTrue(Mana.get(player).mana() >= mana, "the move is free");
            helper.runAfterDelay(30, () -> {
                float expected = RealmMove.LANCE.damage * (1 + Realms.ECHO);
                helper.assertTrue(health - husk.getHealth() >= expected - 0.5F,
                        "struck and struck again, took " + (health - husk.getHealth()));
                done(helper, player);
            });
        });
    }

    @GameTest(template = EMPTY, batch = "realm_collapse", timeoutTicks = 400)
    public static void realmCollapseCrushesTheField(GameTestHelper helper) {
        ServerPlayer player = seamed(helper);
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        Realms.use(player);
        Realms.press(player, Realms.Button.REALM_COLLAPSE);
        helper.assertTrue(SpellKits.isProtected(player), "untouchable while it plays");
        helper.runAfterDelay(Realms.COLLAPSE_IMPACT - 10,
                () -> helper.assertTrue(husk.getHealth() == 500, "the worlds have not met yet"));
        helper.runAfterDelay(Realms.COLLAPSE_IMPACT + 40, () -> {
            float taken = 500 - husk.getHealth();
            helper.assertTrue(taken >= Realms.COLLAPSE_DAMAGE + 500 * Realms.COLLAPSE_SHARE,
                    "crushed between them, took " + taken);
        });
        helper.runAfterDelay(Realms.COLLAPSE_LENGTH + 4, () -> {
            helper.assertTrue(!SpellKits.isProtected(player), "and the protection ends");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "realm_zero_hour", timeoutTicks = 300)
    public static void zeroHourCutsOnlyAhead(GameTestHelper helper) {
        ServerPlayer player = seamed(helper);
        Mob ahead = tough(helper, new BlockPos(4, 1, 7));
        Mob behind = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 0));
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1, 3.5));
        player.moveTo(pos.x, pos.y, pos.z, 0, 0);
        Realms.use(player);
        Realms.press(player, Realms.Button.ZERO_HOUR);
        helper.runAfterDelay(Realms.ZERO_CUT + 40, () -> {
            float taken = 500 - ahead.getHealth();
            helper.assertTrue(taken >= Realms.ZERO_DAMAGE + 500 * Realms.ZERO_SHARE, "cut, took " + taken);
            helper.assertTrue(behind.getHealth() == behind.getMaxHealth(), "what stood behind is untouched");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "star_blast", timeoutTicks = 400)
    public static void fallingStarFlattensAllButItsCaller(GameTestHelper helper) {
        ServerPlayer player = starcaller(helper);
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        Mob villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(5, 1, 6));
        boolean terrain = Config.CATACLYSM_TERRAIN.get();
        Config.CATACLYSM_TERRAIN.set(false);
        Vec3 target = helper.absoluteVec(new Vec3(4.5, 1, 5.5));
        helper.assertTrue(Cataclysms.cast(player, target), "the star is called");
        helper.assertTrue(!Cataclysms.cast(player, target), "but only one at a time");
        helper.assertTrue(Cataclysms.falling(player) == 0, "it is on its way");
        helper.runAfterDelay(Cataclysms.IMPACT - 10, () -> helper.assertTrue(husk.getHealth() == 500, "not yet"));
        helper.runAfterDelay(Cataclysms.IMPACT + 4, () -> {
            helper.assertTrue(500 - husk.getHealth() > Cataclysms.CORE_DAMAGE - 20,
                    "struck, took " + (500 - husk.getHealth()));
            helper.assertTrue(!villager.isAlive(), "a star does not choose");
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "bar the one who called it");
            Config.CATACLYSM_TERRAIN.set(terrain);
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "star_crater", timeoutTicks = 400)
    public static void fallingStarDigsButSparesChests(GameTestHelper helper) {
        ServerPlayer player = starcaller(helper);
        boolean terrain = Config.CATACLYSM_TERRAIN.get();
        int radius = Config.CATACLYSM_RADIUS.get();
        Config.CATACLYSM_TERRAIN.set(true);
        Config.CATACLYSM_RADIUS.set(3);
        BlockPos stone = new BlockPos(4, 1, 6), chest = new BlockPos(5, 1, 6), bedrock = new BlockPos(3, 1, 6);
        helper.setBlock(stone, Blocks.STONE);
        helper.setBlock(chest, Blocks.CHEST);
        helper.setBlock(bedrock, Blocks.BEDROCK);
        Cataclysms.cast(player, helper.absoluteVec(new Vec3(4.5, 1.5, 6.5)));
        helper.runAfterDelay(Cataclysms.IMPACT + 30, () -> {
            helper.assertBlockNotPresent(Blocks.STONE, stone);
            helper.assertBlockPresent(Blocks.CHEST, chest);
            helper.assertBlockPresent(Blocks.BEDROCK, bedrock);
            Config.CATACLYSM_TERRAIN.set(terrain);
            Config.CATACLYSM_RADIUS.set(radius);
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "overlap", timeoutTicks = 100)
    public static void matrixOverlapWritesTwoResidues(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "overlap_lens");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        MatrixOverlap.use(player);
        helper.assertTrue(MatrixOverlap.phase(player) == MatrixOverlap.MARKING, "it opens");
        MatrixOverlap.KIT.press(player, SpellKit.TAP);
        MatrixOverlap.KIT.press(player, MatrixOverlap.ADVANCE);
        helper.assertTrue(MatrixOverlap.phase(player) == MatrixOverlap.CHOOSING, "one mark is enough to go on");
        near(helper, Mana.get(player).mana(), 100, "nothing is paid yet");
        MatrixOverlap.KIT.press(player, MatrixOverlap.PICK + Residue.BLAZE.ordinal());
        MatrixOverlap.KIT.press(player, MatrixOverlap.PICK + Residue.BLOOM.ordinal());
        helper.assertTrue(MatrixOverlap.phase(player) == MatrixOverlap.NONE, "the second choice fires it");
        near(helper, Mana.get(player).mana(), 60, "and then it is paid for");
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(husk.getHealth() < 500, "the mark is struck");
            helper.assertTrue(Residues.stacks(husk, Residue.BLAZE) > 0 || Residues.stacks(husk, Residue.BLOOM) > 0
                    || husk.getPersistentData().contains("atherium:reactedAt"), "and written on");
            MatrixOverlap.use(player);
            helper.assertTrue(MatrixOverlap.phase(player) == MatrixOverlap.NONE, "it is cooling");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "chronos", timeoutTicks = 320)
    public static void chronosStopsAllButItsCaller(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "chronos_scepter");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        Vec3 up = helper.absoluteVec(new Vec3(6.5, 6, 6.5));
        ItemEntity apple = new ItemEntity(helper.getLevel(), up.x, up.y, up.z, new ItemStack(Items.APPLE), 0, 0, 0);
        Chronos.use(player);
        helper.assertTrue(Chronos.running(player), "the clock winds");
        helper.runAfterDelay(Chronos.WIND, () -> helper.getLevel().addFreshEntity(apple));
        helper.runAfterDelay(Chronos.WIND + 6, () -> {
            double held = apple.getY();
            helper.assertTrue(Stasis.holds(husk) && Stasis.holds(apple), "both are held");
            helper.assertTrue(!Stasis.holds(player), "the caller is not");
            helper.runAfterDelay(10, () -> near(helper, (float) apple.getY(), (float) held, "it hangs in the air"));
        });
        helper.runAfterDelay(Chronos.WIND + Chronos.STOPPED + 20, () -> {
            helper.assertTrue(!Stasis.holds(husk) && !Chronos.running(player), "and time goes on");
            helper.assertTrue(apple.getY() < up.y - 1, "and the apple falls");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "maw", timeoutTicks = 320)
    public static void abyssalMawSwallowsEnemiesOnly(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "abyssal_censer");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        Mob villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(5, 1, 6));
        BlockPos floor = new BlockPos(4, 0, 6);
        var block = helper.getBlockState(floor);
        helper.assertTrue(AbyssalMaw.KIT.openAt(player, helper.absoluteVec(new Vec3(4.5, 1, 6.5))), "it opens");
        helper.assertTrue(!AbyssalMaw.KIT.openAt(player, player.position()), "one at a time");
        helper.runAfterDelay(AbyssalMaw.OPENS - 5, () -> near(helper, husk.getHealth(), 500, "not yet"));
        helper.runAfterDelay(AbyssalMaw.IMPLODE + 6, () -> {
            helper.assertTrue(500 - husk.getHealth() > AbyssalMaw.IMPLOSION,
                    "bitten and crushed, took " + (500 - husk.getHealth()));
            near(helper, villager.getHealth(), villager.getMaxHealth(), "the harmless are let be");
            near(helper, player.getHealth(), player.getMaxHealth(), "and so is the caller");
            helper.assertTrue(helper.getBlockState(floor) == block, "the ground is not broken");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "hour", timeoutTicks = 200)
    public static void thirteenthHourStoresAndTolls(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "thirteenth_hour");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        ThirteenthHour.KIT.use(player);
        helper.assertTrue(ThirteenthHour.KIT.isFormed(player), "the watch opens");
        ThirteenthHour.KIT.press(player, SpellKit.TAP);
        helper.runAfterDelay(12, () -> {
            near(helper, husk.getHealth(), 497, "a third now");
            ThirteenthHour.KIT.press(player, SpellKit.TAP);
        });
        helper.runAfterDelay(24, () -> {
            near(helper, husk.getHealth(), 495.2F, "the borrowed moment is weaker");
            ThirteenthHour.KIT.press(player, SpellKit.TAP);
        });
        helper.runAfterDelay(40, () -> {
            near(helper, husk.getHealth(), 484, "the bell calls in the rest");
            ThirteenthHour.KIT.press(player, SpellKit.TAP);
        });
        helper.runAfterDelay(52, () -> {
            near(helper, husk.getHealth(), 481, "and it starts again");
            ThirteenthHour.KIT.use(player);
            helper.assertTrue(!ThirteenthHour.KIT.isFormed(player), "shut");
            near(helper, husk.getHealth(), 477.5F, "closing calls in half");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "hour_midnight", timeoutTicks = 320)
    public static void midnightLandsAllAtOnce(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "thirteenth_hour");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        ThirteenthHour.KIT.use(player);
        ThirteenthHour.KIT.press(player, SpellKit.ABILITY + HourAbility.MIDNIGHT.ordinal());
        helper.runAfterDelay(ThirteenthHour.CUTSCENE + 4, () -> {
            helper.assertTrue(Stasis.holds(husk), "time stands");
            ThirteenthHour.KIT.press(player, SpellKit.TAP);
        });
        helper.runAfterDelay(ThirteenthHour.CUTSCENE + 20,
                () -> near(helper, husk.getHealth(), 500, "nothing lands while it does"));
        helper.runAfterDelay(ThirteenthHour.RESUMES_AT + 6, () -> {
            near(helper, husk.getHealth(), 485, "then all of it, half as much again");
            helper.assertTrue(!Stasis.holds(husk), "and time goes on");
            Mana.get(player).set(100);
            ThirteenthHour.KIT.press(player, SpellKit.ABILITY + HourAbility.THIRTEENTH_BELL.ordinal());
        });
        helper.runAfterDelay(ThirteenthHour.RESUMES_AT + 46, () -> {
            near(helper, husk.getHealth(), 479, "and the thirteenth bell says some of it again");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "glass", timeoutTicks = 200)
    public static void hallOfGlassTurnsABlowBack(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "hall_of_glass");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        HallOfGlass.KIT.use(player);
        helper.assertTrue(HallOfGlass.KIT.isFormed(player), "the hall opens");
        HallOfGlass.KIT.press(player, SpellKit.TAP);
        helper.runAfterDelay(10, () -> near(helper, husk.getHealth(), 490, "a shard"));
        helper.runAfterDelay(70, () -> {
            Mana.get(player).set(100);
            HallOfGlass.KIT.press(player, FormKit.DOWN);
            helper.assertTrue(!player.hurt(player.damageSources().mobAttack(husk), 6), "the first instant takes it all");
            near(helper, player.getHealth(), player.getMaxHealth(), "untouched");
            helper.assertTrue(HallOfGlass.reflections(player) == 3, "three reflections");
            near(helper, Mana.get(player).mana(), 96, "paid for only when it catches something");
            HallOfGlass.KIT.press(player, FormKit.UP);
        });
        helper.runAfterDelay(76, () -> {
            near(helper, husk.getHealth(), 478, "and twice as much goes back");
            HallOfGlass.KIT.press(player, FormKit.DOWN);
        });
        helper.runAfterDelay(84, () -> {
            player.invulnerableTime = 0;
            player.hurt(player.damageSources().mobAttack(husk), 10);
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "a late guard lets some through");
            helper.assertTrue(player.getMaxHealth() - player.getHealth() < 5, "but not much");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "stars", timeoutTicks = 200)
    public static void starCartographerDrawsALine(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "star_cartographer");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        StarCartographer.KIT.use(player);
        helper.assertTrue(StarCartographer.KIT.isFormed(player), "the chart opens");
        lookAt(helper, player, new Vec3(1.5, 0, 6.5));
        StarCartographer.KIT.press(player, SpellKit.TAP);
        helper.runAfterDelay(16, () -> {
            lookAt(helper, player, new Vec3(7.5, 0, 6.5));
            StarCartographer.KIT.press(player, SpellKit.TAP);
            helper.assertTrue(StarCartographer.count(player) == 2, "two stars stand");
            near(helper, husk.getHealth(), 500, "neither touched it");
        });
        helper.runAfterDelay(32, () -> {
            StarCartographer.KIT.press(player, SpellKit.HOLD);
            helper.assertTrue(StarCartographer.count(player) == 0, "joining them uses them");
        });
        helper.runAfterDelay(42, () -> {
            helper.assertTrue(husk.getHealth() <= 480, "the meridian runs through, left " + husk.getHealth());
            helper.assertTrue(Residues.stacks(husk, Residue.BLAZE) > 0, "and leaves Blaze");
            lookAt(helper, player, new Vec3(2.5, 0, 4));
            Vec3 before = player.position();
            StarCartographer.KIT.press(player, SpellKit.ABILITY + StarAbility.FIXED_POINT.ordinal());
            helper.assertTrue(player.position().equals(before), "the first time only sets it");
            StarCartographer.KIT.press(player, SpellKit.ABILITY + StarAbility.FIXED_POINT.ordinal());
            helper.assertTrue(player.position().distanceTo(before) > 2, "the second goes to it");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "deck", timeoutTicks = 200)
    public static void foolsDeckPlaysWhatIsHeld(GameTestHelper helper) {
        ServerPlayer player = holding(helper, "fools_deck");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        FoolsDeck.KIT.use(player);
        helper.assertTrue(FoolsDeck.hand(player).size() == 3, "three in the hand");
        helper.assertTrue(FoolsDeck.hand(player).stream().distinct().count() == 3, "all different");
        FoolsDeck.deal(player, Card.SUN);
        FoolsDeck.KIT.press(player, SpellKit.TAP);
        helper.assertTrue(FoolsDeck.hand(player).getFirst() == Card.SUN, "a tap waits to see what follows");
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(husk.getHealth() <= 475, "the sun bursts, left " + husk.getHealth());
            helper.assertTrue(FoolsDeck.fate(player) == 1, "one Fate");
            helper.assertTrue(FoolsDeck.hand(player).size() == 3, "and another card is drawn");
            helper.assertTrue(!FoolsDeck.hand(player).contains(Card.SUN), "not the same one");
            FoolsDeck.deal(player, Card.TEMPERANCE);
            Mana.get(player).set(50);
            FoolsDeck.KIT.press(player, SpellKit.TAP);
        });
        helper.runAfterDelay(33, () -> {
            FoolsDeck.KIT.press(player, FormKit.DOWN);
            FoolsDeck.KIT.press(player, SpellKit.HOLD);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(FoolsDeck.fate(player) == 0,
                    "reversed: two Fate, then three spent, and only the one card: " + FoolsDeck.fate(player));
            helper.assertTrue(Mana.get(player).mana() > 70, "mana restored");
            var held = FoolsDeck.hand(player);
            FoolsDeck.KIT.use(player);
            helper.assertTrue(!FoolsDeck.KIT.isFormed(player), "shut");
            FoolsDeck.KIT.use(player);
            helper.assertTrue(FoolsDeck.hand(player).equals(held), "the hand is kept");
            done(helper, player);
        });
    }

    private static void lookAt(GameTestHelper helper, ServerPlayer player, Vec3 relative) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(relative));
    }

    @GameTest(template = EMPTY, batch = "inquiry")
    public static void everyPowerCanBeInvestigated(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getPersistentData().remove(Progress.EXEMPT);
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        helper.assertTrue(!Inquiry.ready(player, CreatureType.SLEEPER_BELOW), "nothing is known yet");

        Inquiry.slept(player);
        player.getInventory().add(ModItems.stack("drowned_diary"));
        Inquiry.look(player);
        Inquiry.slept(player);
        step(helper, player, CreatureType.SLEEPER_BELOW, Inquiry.DISRUPT);
        helper.setBlock(new BlockPos(6, 1, 2), ModBlocks.get("lucid_anchor"));
        Inquiry.slept(player);
        step(helper, player, CreatureType.SLEEPER_BELOW, Inquiry.CONFRONT);
        helper.assertTrue(Inquiry.ready(player, CreatureType.SLEEPER_BELOW), "its rite will answer");

        Inquiry.used(player, "talking_skull");
        player.getInventory().add(ModItems.stack("backwards_answer"));
        Inquiry.look(player);
        helper.getLevel().setDayTime(6000);
        Inquiry.used(player, "standing_stone");
        step(helper, player, CreatureType.ONE_BEYOND, Inquiry.DISRUPT);
        helper.getLevel().setDayTime(18000);
        Inquiry.used(player, "standing_stone");
        step(helper, player, CreatureType.ONE_BEYOND, Inquiry.CONFRONT);

        Inquiry.used(player, "telescope");
        player.getInventory().add(ModItems.stack("surveyors_folio"));
        Inquiry.look(player);
        Inquiry.advance(player, CreatureType.PALE_ARCHITECT, Inquiry.DISRUPT);
        step(helper, player, CreatureType.PALE_ARCHITECT, Inquiry.CONFRONT);

        Inquiry.used(player, "aether_lens");
        player.getInventory().add(ModItems.stack("living_sample"));
        Inquiry.look(player);
        for (int i = 0; i < 3; i++) {
            Inquiry.nestGone(player);
        }
        step(helper, player, CreatureType.STARLESS_MOTHER, Inquiry.CONFRONT);
        helper.getLevel().setDayTime(6000);
        done(helper, player);
    }

    private static void step(GameTestHelper helper, ServerPlayer player, CreatureType power, int expected) {
        int step = Inquiry.step(Magic.get(player), power);
        helper.assertTrue(step == expected, power.id() + " should be at step " + expected + ", is at " + step);
    }

    @GameTest(template = EMPTY, batch = "great_rite", timeoutTicks = 100)
    public static void grandRiteWaitsForTheInquiryThenWakesThePower(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getPersistentData().remove(Progress.EXEMPT);
        Progress.set(player, Stage.BEYOND);
        boolean trials = Config.RITE_TRIALS.get();
        Config.RITE_TRIALS.set(false);
        circle(helper, Tier.GRAND, Items.HEART_OF_THE_SEA, Items.PRISMARINE_CRYSTALS, Items.PRISMARINE_CRYSTALS);
        for (int[] at : Tier.GRAND.pillars()) {
            helper.setBlock(FOCUS.offset(at[0], -1, at[1]), Blocks.STONE);
            for (int y = 0; y < Tier.GRAND.pillarHeight; y++) {
                helper.setBlock(FOCUS.offset(at[0], y, at[1]), ModBlocks.get("ritual_pillar"));
            }
        }
        helper.setNight();
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!work(helper, player), "too little is known of it");
            player.getPersistentData().putBoolean(Progress.EXEMPT, true);
            helper.assertTrue(work(helper, player), "the rite should begin");
            skip(helper, Tier.GRAND.length);
        });
        helper.runAfterDelay(8, () -> {
            Creature power = found(helper, CreatureType.SLEEPER_BELOW);
            helper.assertTrue(power != null && power.brain() instanceof GreatFight fight && fight.centre() != null,
                    "it came, and its fight began");
            ((GreatFight) power.brain()).depart(power, helper.getLevel());
            Config.RITE_TRIALS.set(trials);
            helper.getLevel().setDayTime(6000);
            done(helper, player);
        });
    }

    private static Creature found(GameTestHelper helper, CreatureType type) {
        return helper.getLevel().getEntitiesOfClass(Creature.class,
                        new AABB(helper.absolutePos(FOCUS)).inflate(24), c -> c.creature() == type)
                .stream().findFirst().orElse(null);
    }

    private static Creature confront(GameTestHelper helper, ServerPlayer player, CreatureType type,
                                     List<ItemStack> offerings) {
        for (BlockPos floor : BlockPos.betweenClosed(-10, 0, -10, 18, 0, 18)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100_000, 4));
        player.getAttribute(Crits.CHANCE).setBaseValue(0);
        BlockPos middle = helper.absolutePos(FOCUS);
        for (BlockPos corner : BlockPos.betweenClosed(middle.offset(-32, 0, -32), middle.offset(32, 0, 32))) {
            if ((corner.getX() & 15) == 0 && (corner.getZ() & 15) == 0) {
                helper.getLevel().setChunkForced(corner.getX() >> 4, corner.getZ() >> 4, true);
            }
        }
        if (type == CreatureType.ASTRAL_LEVIATHAN) {
            for (int x = middle.getX() - 48 >> 4; x <= middle.getX() + 48 >> 4; x++) {
                for (int z = middle.getZ() - 48 >> 4; z <= middle.getZ() + 48 >> 4; z++) {
                    helper.getLevel().setChunkForced(x, z, true);
                }
            }
        }
        Creature power = creature(helper, type);
        ((GreatFight) power.brain()).begin(power, helper.absolutePos(FOCUS), offerings);
        return power;
    }

    private static void batter(Creature power, ServerPlayer player, int blows) {
        for (int i = 0; i < blows && power.isAlive(); i++) {
            power.invulnerableTime = 0;
            power.hurt(player.damageSources().playerAttack(player), 400);
        }
    }

    @GameTest(template = EMPTY, batch = "great_fall", timeoutTicks = 900)
    public static void greatPowerFallsInThreeMovementsAndGivesItsDue(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature power = confront(helper, player, CreatureType.ONE_BEYOND, List.of());
        GreatFight fight = (GreatFight) power.brain();
        helper.startSequence().thenExecuteAfter(5, () -> {
                    batter(power, player, 5);
                    helper.assertTrue(power.getHealth() == power.getMaxHealth(), "nothing lands while it arrives");
                }).thenWaitUntil(() -> arrived(helper, power)).thenExecute(() -> {
                    batter(power, player, 60);
                    near(helper, power.getHealth(), power.getMaxHealth() * 0.66F, "the first movement's floor");
                }).thenWaitUntil(() -> helper.assertTrue(fight.phase() == 2, "the second movement: " + fight.phase()))
                .thenExecuteAfter(55, () -> {
                    batter(power, player, 60);
                    near(helper, power.getHealth(), power.getMaxHealth() * 0.33F, "the second movement's floor");
                }).thenWaitUntil(() -> helper.assertTrue(fight.phase() == 3, "the third movement: " + fight.phase()))
                .thenExecuteAfter(55, () -> {
                    player.getPersistentData().remove(Progress.EXEMPT);
                    batter(power, player, 60);
                    helper.assertTrue(!power.isAlive(), "it should fall");
                }).thenExecuteAfter(10, () -> {
                    var data = Magic.get(player);
                    helper.assertTrue(data.known.contains(Spell.REWIND.id()), "it teaches Rewind");
                    helper.assertTrue(Progress.done(data, Milestone.ONE_BEYOND), "the deed is done");
                    step(helper, player, CreatureType.ONE_BEYOND, Inquiry.ENDED);
                    var dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                            new AABB(helper.absolutePos(FOCUS)).inflate(12));
                    helper.assertTrue(dropped.stream().anyMatch(e -> e.getItem().is(ModItems.stack("rewind_core").getItem())),
                            "it leaves its core");
                    dropped.forEach(Entity::discard);
                }).thenWaitUntil(() -> helper.assertTrue(power.isRemoved(), "gone after its death")).thenExecute(
                        () -> done(helper, player));
    }

    private static void arrived(GameTestHelper helper, Creature power) {
        helper.assertTrue(!((GreatFight) power.brain()).arriving(), "still arriving after " + power.tickCount);
    }

    @GameTest(template = EMPTY, batch = "great_leave", timeoutTicks = 800)
    public static void unbeatenPowerLeavesAndGivesBackTheOfferings(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature power = confront(helper, player, CreatureType.STARLESS_MOTHER,
                List.of(new ItemStack(Items.ECHO_SHARD), new ItemStack(Items.GHAST_TEAR)));
        helper.startSequence().thenWaitUntil(() -> arrived(helper, power))
                .thenExecuteAfter(3, () -> helper.getLevel().getServer().getPlayerList().remove(player))
                .thenWaitUntil(() -> helper.assertTrue(power.isRemoved(), "it should be gone")).thenExecute(() -> {
                    var returned = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                            new AABB(helper.absolutePos(FOCUS)).inflate(8));
                    helper.assertTrue(returned.stream().anyMatch(e -> e.getItem().is(Items.ECHO_SHARD))
                            && returned.stream().anyMatch(e -> e.getItem().is(Items.GHAST_TEAR)), "the offerings come back");
                    returned.forEach(Entity::discard);
                }).thenSucceed();
    }

    private static void runThrough(GameTestHelper helper, CreatureType type, Consumer<Creature> check) {
        ServerPlayer player = player(helper);
        Creature power = confront(helper, player, type, List.of());
        GreatFight fight = (GreatFight) power.brain();
        helper.startSequence().thenWaitUntil(() -> arrived(helper, power))
                .thenExecuteAfter(300, () -> batter(power, player, 80))
                .thenWaitUntil(() -> helper.assertTrue(fight.phase() == 2, "second movement: " + fight.phase()))
                .thenExecuteAfter(300, () -> batter(power, player, 80))
                .thenWaitUntil(() -> helper.assertTrue(fight.phase() == 3, "third movement: " + fight.phase()))
                .thenExecuteAfter(300, () -> {
                    helper.assertTrue(power.isAlive(), "still standing");
                    check.accept(power);
                    fight.depart(power, helper.getLevel());
                    done(helper, player);
                });
    }

    @GameTest(template = EMPTY, batch = "great_sleeper", timeoutTicks = 1800)
    public static void sleeperFightRuns(GameTestHelper helper) {
        runThrough(helper, CreatureType.SLEEPER_BELOW, power -> {
        });
    }

    @GameTest(template = EMPTY, batch = "great_beyond", timeoutTicks = 1800)
    public static void oneBeyondFightRuns(GameTestHelper helper) {
        runThrough(helper, CreatureType.ONE_BEYOND, power -> {
        });
    }

    @GameTest(template = EMPTY, batch = "great_architect", timeoutTicks = 1800)
    public static void architectUnmakesTheFloor(GameTestHelper helper) {
        runThrough(helper, CreatureType.PALE_ARCHITECT, power -> helper.assertTrue(
                !((ArchitectFight) power.brain()).voids().isEmpty(), "squares should be unmade"));
    }

    @GameTest(template = EMPTY, batch = "great_mother", timeoutTicks = 1800)
    public static void motherLaysNests(GameTestHelper helper) {
        runThrough(helper, CreatureType.STARLESS_MOTHER, power -> helper.assertTrue(
                !((MotherFight) power.brain()).nests().isEmpty(), "she should have laid"));
    }

    @GameTest(template = EMPTY, batch = "leviathan_body", timeoutTicks = 900)
    public static void leviathanIsAsLargeAsItsDesignAndCanBeStruckAnywhere(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature boss = confront(helper, player, CreatureType.ASTRAL_LEVIATHAN, List.of());
        Leviathan body = (Leviathan) boss;
        LeviathanFight fight = (LeviathanFight) boss.brain();
        near(helper, (float) fight.trueMaxHealth(boss), (float) LeviathanFight.TRUE_HEALTH, "true health");
        helper.assertTrue(!fight.empowered(), "it is the thing the Wastes feed, not one they feed");
        helper.startSequence().thenWaitUntil(() -> arrived(helper, boss))
                .thenWaitUntil(() -> helper.assertTrue(body.body().size() == Leviathan.SEGMENTS
                                && body.body().stream().allMatch(e -> e.isAddedToLevel() && e.head() == body),
                        "segments: " + body.body().size()))
                .thenExecuteAfter(2, () -> {
                    var tail = body.body().stream().filter(e -> e.index() == 20).findFirst().orElseThrow();
                    var mid = body.body().stream().filter(e -> e.index() == 10).findFirst().orElseThrow();
                    helper.assertTrue(tail.distanceTo(body) > 20, "the body trails far behind the head: "
                            + tail.distanceTo(body));
                    double before = fight.trueHealth(boss);
                    boss.invulnerableTime = 0;
                    helper.assertTrue(tail.hurt(player.damageSources().playerAttack(player), 400), "struck");
                    near(helper, (float) fight.trueHealth(boss), (float) before - 120, "one blow takes no more than 120");
                    boss.invulnerableTime = 0;
                    helper.assertTrue(!mid.hurt(player.damageSources().playerAttack(player), 400),
                            "one blow through two segments counts once");
                    boss.invulnerableTime = 0;
                    helper.assertTrue(!boss.hurt(boss.damageSources().fall(), 50), "the world cannot hurt it");
                }).thenExecute(() -> {
                    fight.depart(boss, helper.getLevel());
                    helper.assertTrue(body.body().isEmpty(), "its body goes with it");
                    done(helper, player);
                });
    }

    @GameTest(template = EMPTY, batch = "leviathan_attacks", timeoutTicks = 3000)
    public static void leviathanUsesEverythingAndOpensItsChest(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature boss = confront(helper, player, CreatureType.ASTRAL_LEVIATHAN, List.of());
        Leviathan body = (Leviathan) boss;
        LeviathanFight fight = (LeviathanFight) boss.brain();
        var seen = EnumSet.noneOf(LeviathanFight.Move.class);
        boolean[] done = {false, false};
        helper.onEachTick(() -> {
            if (boss.isRemoved()) {
                return;
            }
            seen.add(fight.move());
            var orbs = helper.getLevel().getEntitiesOfClass(Creature.class,
                    new AABB(helper.absolutePos(FOCUS)).inflate(48),
                    c -> c.creature() == CreatureType.ASTRAL_ORB && c.isAlive());
            if (!done[0] && !orbs.isEmpty()) {
                orbs.get(0).hurt(player.damageSources().playerAttack(player), 40);
                helper.assertTrue(!orbs.get(0).isAlive(), "a blow puts an orb out");
                done[0] = true;
            }
            if (!done[1] && boss.action() == Creature.Action.EXPOSED && body.body().size() == Leviathan.SEGMENTS) {
                done[1] = true;
                var core = body.body().stream().filter(e -> e.index() == Leviathan.CORE).findFirst().orElseThrow();
                double before = fight.trueHealth(boss);
                boss.invulnerableTime = 0;
                core.hurt(player.damageSources().playerAttack(player), 40);
                double atCore = before - fight.trueHealth(boss);
                boss.invulnerableTime = 0;
                before = fight.trueHealth(boss);
                boss.hurt(player.damageSources().mobAttack(player), 40);
                double elsewhere = before - fight.trueHealth(boss);
                helper.assertTrue(atCore > elsewhere * 1.5 && elsewhere > 0,
                        "the core is its weak point: " + atCore + " against " + elsewhere);
            }
        });
        helper.startSequence().thenWaitUntil(() -> {
            var missing = EnumSet.range(LeviathanFight.Move.CIRCLE, LeviathanFight.Move.CORE);
            missing.removeAll(seen);
            helper.assertTrue(missing.isEmpty() && done[0] && done[1], "still to see: " + missing);
        }).thenExecute(() -> {
            fight.depart(boss, helper.getLevel());
            done(helper, player);
        });
    }

    private static List<Creature> arena(GameTestHelper helper, Creature boss, CreatureType type) {
        return helper.getLevel().getEntitiesOfClass(Creature.class,
                new AABB(helper.absolutePos(FOCUS)).inflate(48),
                c -> c.creature() == type && c.isAlive()
                        && c.getPersistentData().hasUUID("atherium:of_leviathan")
                        && c.getPersistentData().getUUID("atherium:of_leviathan").equals(boss.getUUID()));
    }

    private static GameTestSequence devouring(GameTestHelper helper,
                                                                               ServerPlayer player, Creature boss) {
        LeviathanFight fight = (LeviathanFight) boss.brain();
        return helper.startSequence().thenWaitUntil(() -> arrived(helper, boss))
                .thenExecuteAfter(5, () -> batter(boss, player, 80))
                .thenWaitUntil(() -> helper.assertTrue(fight.phase() == 2
                        && fight.move() == LeviathanFight.Move.ASCEND, "rising: " + fight.phase()))
                .thenWaitUntil(() -> helper.assertTrue(boss.getY() - helper.absolutePos(FOCUS).getY() > 30,
                        "up out of reach: " + boss.getY()))
                .thenWaitUntil(() -> helper.assertTrue(fight.move() != LeviathanFight.Move.ASCEND, "down again"))
                .thenWaitUntil(() -> helper.assertTrue(arena(helper, boss, CreatureType.ASTRAL_ANCHOR).size() == 4,
                        "four anchors: " + arena(helper, boss, CreatureType.ASTRAL_ANCHOR).size()));
    }

    private static GameTestSequence through(
            GameTestSequence sequence, GameTestHelper helper, Creature boss,
            LeviathanFight.Move move) {
        LeviathanFight fight = (LeviathanFight) boss.brain();
        return sequence.thenExecute(() -> fight.force(boss, move))
                .thenExecuteAfter(3, () -> helper.assertTrue(fight.move() == move, "began " + move + ": "
                        + fight.move()))
                .thenWaitUntil(() -> helper.assertTrue(fight.move() != move, "finishing " + move));
    }

    private static void wake(Creature anchor, ServerPlayer player) {
        anchor.brain().interact(anchor, player, InteractionHand.MAIN_HAND);
    }

    @GameTest(template = EMPTY, batch = "leviathan_devouring", timeoutTicks = 4000)
    public static void leviathanDevoursAndItsAnchorsAnswer(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature boss = confront(helper, player, CreatureType.ASTRAL_LEVIATHAN, List.of());
        Leviathan body = (Leviathan) boss;
        LeviathanFight fight = (LeviathanFight) boss.brain();
        boolean[] seen = new boolean[2];
        helper.onEachTick(() -> {
            seen[0] |= !arena(helper, boss, CreatureType.METEORITE).isEmpty();
            seen[1] |= !arena(helper, boss, CreatureType.COSMIC_TENDRIL).isEmpty();
        });
        var sequence = devouring(helper, player, boss);
        for (var move : new LeviathanFight.Move[]{LeviathanFight.Move.COLLAPSE, LeviathanFight.Move.BARRAGE,
                LeviathanFight.Move.REND, LeviathanFight.Move.TENDRILS}) {
            sequence = through(sequence, helper, boss, move);
        }
        sequence.thenExecute(() -> {
                    helper.assertTrue(seen[0], "a fallen stone stayed standing");
                    helper.assertTrue(seen[1], "a tendril stayed standing");
                    fight.force(boss, LeviathanFight.Move.CONSUME);
                }).thenWaitUntil(() -> helper.assertTrue(!arena(helper, boss, CreatureType.CELESTIAL_MARKER).isEmpty(), "the light"))
                .thenExecute(() -> {
                    double before = fight.trueHealth(boss);
                    boss.invulnerableTime = 0;
                    boss.hurt(player.damageSources().playerAttack(player), 100);
                    double taken = before - fight.trueHealth(boss);
                    helper.assertTrue(taken > 0 && taken < 40, "hard to hurt while it drinks: " + taken);
                    var light = arena(helper, boss, CreatureType.CELESTIAL_MARKER).get(0);
                    for (int i = 0; i < 6 && light.isAlive(); i++) {
                        light.invulnerableTime = 0;
                        light.hurt(player.damageSources().playerAttack(player), 20);
                    }
                    helper.assertTrue(!light.isAlive(), "the light can be broken");
                })
                .thenWaitUntil(() -> helper.assertTrue(boss.action() == Creature.Action.EXPOSED,
                        "which opens its chest: " + fight.move()))
                .thenExecute(() -> {
                    var anchors = arena(helper, boss, CreatureType.ASTRAL_ANCHOR);
                    anchors.get(0).invulnerableTime = 0;
                    helper.assertTrue(!anchors.get(0).hurt(player.damageSources().playerAttack(player), 400),
                            "a blade does nothing to an anchor");
                    fight.force(boss, LeviathanFight.Move.CIRCLE);
                    anchors.forEach(anchor -> wake(anchor, player));
                    helper.assertTrue(fight.anchorsLit(helper.getLevel()) == 4, "all four lit");
                })
                .thenWaitUntil(() -> helper.assertTrue(boss.action() == Creature.Action.EXPOSED
                        && body.body().size() == Leviathan.SEGMENTS, "laid bare: " + fight.move()))
                .thenExecute(() -> {
                    var core = body.body().stream().filter(e -> e.index() == Leviathan.CORE).findFirst()
                            .orElseThrow();
                    double before = fight.trueHealth(boss);
                    boss.invulnerableTime = 0;
                    core.hurt(player.damageSources().playerAttack(player), 30);
                    double atCore = before - fight.trueHealth(boss);
                    boss.invulnerableTime = 0;
                    before = fight.trueHealth(boss);
                    boss.hurt(player.damageSources().mobAttack(player), 30);
                    double elsewhere = before - fight.trueHealth(boss);
                    helper.assertTrue(atCore > elsewhere * 2.5 && elsewhere > 0,
                            "the core takes three times over: " + atCore + " against " + elsewhere);
                    fight.depart(boss, helper.getLevel());
                    helper.assertTrue(arena(helper, boss, CreatureType.ASTRAL_ANCHOR).isEmpty(), "anchors go with it");
                    done(helper, player);
                });
    }

    @GameTest(template = EMPTY, batch = "leviathan_anchor", timeoutTicks = 2400)
    public static void leviathanPutsOutAnAnchorNobodyDefends(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature boss = confront(helper, player, CreatureType.ASTRAL_LEVIATHAN, List.of());
        LeviathanFight fight = (LeviathanFight) boss.brain();
        devouring(helper, player, boss).thenExecute(() -> {
                    wake(arena(helper, boss, CreatureType.ASTRAL_ANCHOR).get(0), player);
                    helper.assertTrue(fight.anchorsLit(helper.getLevel()) == 1, "one lit");
                    fight.force(boss, LeviathanFight.Move.DEVOUR);
                }).thenWaitUntil(() -> helper.assertTrue(fight.anchorsLit(helper.getLevel()) == 0,
                        "three of its lights put it out: " + fight.move()))
                .thenExecute(() -> {
                    fight.depart(boss, helper.getLevel());
                    done(helper, player);
                });
    }

    private static boolean strikeKnot(Leviathan body, ServerPlayer player, int ring) {
        var knot = body.body().stream().filter(e -> e.index() == ring * Leviathan.KNOTS).findFirst().orElseThrow();
        return knot.hurt(player.damageSources().playerAttack(player), 100);
    }

    @GameTest(template = EMPTY, batch = "leviathan_horizon", timeoutTicks = 5000)
    public static void leviathanBreaksIntoItsCoreAndFalls(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Creature boss = confront(helper, player, CreatureType.ASTRAL_LEVIATHAN, List.of());
        Leviathan body = (Leviathan) boss;
        LeviathanFight fight = (LeviathanFight) boss.brain();
        var sequence = devouring(helper, player, boss)
                .thenExecuteAfter(5, () -> batter(boss, player, 80))
                .thenWaitUntil(() -> helper.assertTrue(fight.phase() == 3
                        && fight.move() == LeviathanFight.Move.BREAK, "breaking: " + fight.phase()))
                .thenWaitUntil(() -> helper.assertTrue(fight.move() != LeviathanFight.Move.BREAK, "broken"))
                .thenWaitUntil(() -> helper.assertTrue(body.form() == Leviathan.CELESTIAL && body.body().size() == 9
                                && body.body().stream().allMatch(e -> e.isAddedToLevel() && e.knot()),
                        "a core and nine knots: " + body.body().size()))
                .thenExecute(() -> {
                    batter(boss, player, 90);
                    helper.assertTrue(boss.isAlive(), "the rings keep the core from being spent");
                    near(helper, boss.getHealth() / boss.getMaxHealth(), 0.12F, "down to its floor");
                })
                .thenExecuteAfter(2, () -> {
                    double gravity = fight.ringHealth(0), space = fight.ringHealth(1);
                    strikeKnot(body, player, 0);
                    helper.assertTrue(fight.ringHealth(0) < gravity, "the gravity ring can always be struck");
                    helper.assertTrue(fight.ringHealth(1) == space, "that was one ring only");
                })
                .thenExecuteAfter(2, () -> {
                    double space = fight.ringHealth(1), eats = fight.ringHealth(2);
                    strikeKnot(body, player, 1);
                    helper.assertTrue(fight.ringHealth(1) == space, "the space ring is sealed");
                    helper.assertTrue(fight.ringHealth(2) == eats, "and untouched");
                })
                .thenExecuteAfter(10, () -> {
                    fight.force(boss, LeviathanFight.Move.FRACTURE);
                    double space = fight.ringHealth(1);
                    strikeKnot(body, player, 1);
                    helper.assertTrue(fight.ringHealth(1) < space, "open while reality is cracked");
                })
                .thenWaitUntil(() -> helper.assertTrue(fight.move() != LeviathanFight.Move.FRACTURE, "mended"));
        for (var move : new LeviathanFight.Move[]{LeviathanFight.Move.STARS, LeviathanFight.Move.JUDGMENT,
                LeviathanFight.Move.HORIZON, LeviathanFight.Move.IMPLOSION}) {
            sequence = through(sequence, helper, boss, move);
        }
        sequence.thenExecute(() -> {
                    double eats = fight.ringHealth(2);
                    strikeKnot(body, player, 2);
                    helper.assertTrue(fight.ringHealth(2) < eats, "open after it has drawn everything in");
                    for (int ring = 0; ring < 3; ring++) {
                        fight.breakRing(boss, ring);
                    }
                }).thenWaitUntil(() -> helper.assertTrue(body.body().isEmpty(), "the knots go with their rings"))
                .thenExecuteAfter(2, () -> batter(boss, player, 4))
                .thenWaitUntil(() -> helper.assertTrue(fight.eclipsing(), "the last eclipse"))
                .thenExecute(() -> {
                    player.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,
                            100_000, 2));
                    for (int i = 0; i < 61; i++) {
                        player.tick();
                    }
                    player.setHealth(player.getMaxHealth());
                    player.invulnerableTime = 0;
                    fight.hastenEclipse(2);
                })
                .thenWaitUntil(() -> helper.assertTrue(fight.eclipses() == 1, "it strikes"))
                .thenExecute(() -> {
                    helper.assertTrue(player.getHealth() < player.getMaxHealth(), "and is felt: "
                            + player.getHealth());
                    batter(boss, player, 90);
                    helper.assertTrue(!boss.isAlive(), "it should fall, left " + fight.trueHealth(boss));
                })
                .thenWaitUntil(() -> helper.assertTrue(boss.isRemoved(), "gone after its death"))
                .thenWaitUntil(() -> helper.assertTrue(!helper.getLevel().getEntitiesOfClass(
                        ItemEntity.class,
                        new AABB(helper.absolutePos(FOCUS)).inflate(48, 64, 48),
                        e -> e.getItem().is(ModItems.stack(
                                "astral_core").getItem())).isEmpty(), "a last piece of it falls"))
                .thenExecute(() -> done(helper, player));
    }

    @GameTest(template = EMPTY, batch = "wastes_power", timeoutTicks = 200)
    public static void greatPowersAreStrongerOnTheDeadWorld(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        Creature power = creature(helper, CreatureType.ONE_BEYOND);
        power.getPersistentData().putBoolean(GreatFight.EMPOWERED, true);
        GreatFight fight = (GreatFight) power.brain();
        Vec3 away = helper.absoluteVec(new Vec3(4, 1, 34));
        player.moveTo(away.x, away.y, away.z);
        fight.begin(power, helper.absolutePos(FOCUS), List.of());
        helper.assertTrue(fight.empowered(), "fed");
        near(helper, (float) fight.trueMaxHealth(power), (float) (CreatureType.ONE_BEYOND.health * GreatFight.WASTES_HEALTH),
                "three times the health");
        near(helper, fight.might(), (float) GreatFight.WASTES_MIGHT, "and harder blows");
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        player.setHealth(player.getMaxHealth());
        float health = player.getHealth();
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().mobAttack(power), 4);
        near(helper, health - player.getHealth(), (float) (4 * GreatFight.WASTES_MIGHT), "which are felt");
        fight.depart(power, helper.getLevel());
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "granted_spells", timeoutTicks = 200)
    public static void grantedSpellsWork(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        for (Spell spell : Spell.values()) {
            Magic.learn(player, spell);
        }
        player.setYRot(0);
        player.setXRot(0);
        helper.assertTrue(cast(player, Spell.ICE_BRIDGE) == CastResult.SUCCESS, "ice");
        Mob foe = tough(helper, new BlockPos(4, 1, 6));
        Mana.get(player).set(ManaData.max());
        helper.assertTrue(cast(player, Spell.CHAIN_LIGHTNING) == CastResult.SUCCESS, "lightning");
        helper.assertTrue(foe.getHealth() < foe.getMaxHealth(), "it is struck");
        Mana.get(player).set(ManaData.max());
        player.setXRot(40);
        helper.assertTrue(cast(player, Spell.STONE_PILLAR) == CastResult.SUCCESS, "pillar");
        player.setXRot(0);
        Mana.get(player).set(ManaData.max());
        helper.assertTrue(cast(player, Spell.STASIS_BUBBLE) == CastResult.SUCCESS, "stasis");
        Mana.get(player).set(ManaData.max());
        helper.assertTrue(cast(player, Spell.RAISE_DEAD) == CastResult.SUCCESS, "raise");
        var servants = helper.getLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(8),
                m -> Servants.serves(m, player.getUUID()));
        helper.assertTrue(servants.size() == 2, "two servants: " + servants.size());
        for (Spell spell : new Spell[]{Spell.SPORE_CLOUD, Spell.METEOR, Spell.WARD_AREA, Spell.DECOY,
                Spell.ORE_WHISPER, Spell.POCKET_CRAFTING, Spell.PHANTOM_BRIDGE}) {
            Mana.get(player).set(ManaData.max());
            player.setXRot(spell == Spell.PHANTOM_BRIDGE ? 0 : 35);
            CastResult result = cast(player, spell);
            helper.assertTrue(result == CastResult.SUCCESS || spell == Spell.ORE_WHISPER, spell.id() + ": " + result);
        }
        for (Spell spell : new Spell[]{Spell.VINE_SWING, Spell.VOID_DOOR}) {
            Mana.get(player).set(ManaData.max());
            player.setXRot(spell == Spell.VINE_SWING ? 35 : 0);
            helper.assertTrue(cast(player, spell) == CastResult.SUCCESS, spell.id());
        }
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(!foe.isNoAi(), "what was stilled moves again");
            servants.forEach(Entity::discard);
            foe.discard();
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "band")
    public static void causalBandTakesBackAFatalBlow(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getInventory().add(ModItems.stack("causal_band"));
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        player.tickCount = 10;
        NeoForge.EVENT_BUS.post(
                new PlayerTickEvent.Post(player));
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().generic(), 1000);
        helper.assertTrue(player.isAlive() && player.getHealth() > 1, "the blow is undone: " + player.getHealth());
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().generic(), 1000);
        helper.assertTrue(!player.isAlive(), "but only once in a while");
        done(helper, player);
    }

    private static ServerPlayer seamed(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.stack("twin_astrolabe").copy());
        player.getAttribute(Crits.CHANCE).setBaseValue(0);
        return player;
    }

    private static ServerPlayer holding(GameTestHelper helper, String item) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.stack(item).getItem()));
        player.getAttribute(Crits.CHANCE).setBaseValue(0);
        return player;
    }

    private static ServerPlayer starcaller(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.stack("starfall_staff").copy());
        player.getAttribute(Crits.CHANCE).setBaseValue(0);
        return player;
    }

    private static Mob tough(GameTestHelper helper, BlockPos at) {
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, at);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        husk.setHealth(500);
        return husk;
    }

    private static ServerPlayer bladed(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.stack("ninefold_blade").getItem()));
        player.getAttribute(Crits.CHANCE).setBaseValue(0);
        return player;
    }

    private static Creature creature(GameTestHelper helper, CreatureType type) {
        return helper.spawn(ModEntities.creature(type), new BlockPos(4, 1, 4));
    }

    private static Zombie target(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 1, 6));
        zombie.setBaby(false);
        return zombie;
    }

    private static CastResult cast(ServerPlayer player, Spell spell) {
        return Casting.cast(player, spell, FocusParts.WAND);
    }

    @GameTest(template = EMPTY, batch = "casting_wait")
    public static void castingWaitFollowsTheCaster(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var level = helper.getLevel();
        ItemStack wand = new ItemStack(ModItems.APPRENTICE_WAND.get());
        ItemStack staff = new ItemStack(ModItems.ARCANE_STAFF.get());
        ItemStack gauntlet = ModItems.stack("spell_gauntlet");
        Magic.get(player).selected = Spell.ARCANE_BOLT.id();
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);
        helper.assertTrue(wand.getItem().use(level, player, InteractionHand.MAIN_HAND).getResult()
                .consumesAction(), "the wand casts");
        helper.assertTrue(player.getCooldowns().isOnCooldown(staff.getItem()), "the staff shows the wait");
        helper.assertTrue(player.getCooldowns().isOnCooldown(gauntlet.getItem()), "so does the gauntlet");
        float left = Mana.get(player).mana();
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        staff.getItem().use(level, player, InteractionHand.MAIN_HAND);
        near(helper, Mana.get(player).mana(), left, "changing hands does not skip the wait");
        player.getCooldowns().removeCooldown(staff.getItem());
        staff.getItem().use(level, player, InteractionHand.MAIN_HAND);
        near(helper, Mana.get(player).mana(), left, "nor does losing the sweep");
        helper.startSequence().thenExecuteAfter(Spell.ARCANE_BOLT.cooldownTicks() + 2, () -> {
            float before = Mana.get(player).mana();
            staff.getItem().use(level, player, InteractionHand.MAIN_HAND);
            helper.assertTrue(Mana.get(player).mana() < before, "and then it casts again");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY)
    public static void strongWorkingsAreMadeFromWhatBossesLeave(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        List<String> drops = List.of("hollow_crown_core", "rewind_core", "folding_staff_part", "dreamstone",
                "symbiote_gear", "storm_antler", "caravan_bell", "ley_heart", "floating_tome");
        Map<String, String> hearts = Map.of("ninefold_blade", "crowned_tang", "starfall_staff", "fallen_ember",
                "twin_astrolabe", "twin_sky_heart", "chronos_scepter", "stilled_instant", "thirteenth_hour",
                "thirteenth_cog", "hall_of_glass", "unbroken_silver", "star_cartographer", "lodestar_core",
                "fools_deck", "fated_vellum");
        hearts.forEach((working, heart) -> {
            var made = recipes.byKey(Atherium.id(working));
            helper.assertTrue(made.isPresent() && made.get().value().getIngredients().stream()
                    .anyMatch(i -> i.test(ModItems.stack(heart))), working + " is built round " + heart);
            var forged = recipes.byKey(Atherium.id(heart));
            helper.assertTrue(forged.isPresent() && forged.get().value().getIngredients().stream()
                    .anyMatch(i -> drops.stream().anyMatch(d -> i.test(ModItems.stack(d)))), heart + " needs a boss");
        });
        for (String lesser : List.of("overlap_lens", "abyssal_censer")) {
            helper.assertTrue(recipes.byKey(Atherium.id(lesser)).isPresent(), lesser);
        }
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.getPersistentData().putBoolean(Progress.EXEMPT, true);
        player.getPersistentData().putBoolean(Divinity.MORTAL, true);
        player.getInventory().clearContent();
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1, 1.5));
        player.moveTo(pos.x, pos.y, pos.z, 0, 0);
        return player;
    }

    @GameTest(template = EMPTY, batch = "words")
    public static void cameraPathIsSmooth(GameTestHelper helper) {
        float[] at = {0, 6, 40, 60, 90, 108, 110, 150};
        double[] x = {0, 3, 9, 20, 20, 24, -30, -18};
        List<CameraPath.Key> keys = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            keys.add(new CameraPath.Key(at[i], new Vec3(x[i], 2 + i % 3, i), Vec3.ZERO, 0, 0, at[i] == 110));
        }
        CameraPath path = new CameraPath(keys, 70);
        helper.assertTrue(path.cuts().equals(List.of(110F)), "cuts were " + path.cuts());
        Vec3 before = null, speed = null;
        double worst = 0, fastest = 0;
        for (float t = 0; t <= 150; t += 0.5F) {
            if (t > 109 && t < 112) {
                before = speed = null;
                continue;
            }
            Vec3 now = path.at(t).from();
            if (before != null) {
                Vec3 moving = now.subtract(before).scale(2);
                fastest = Math.max(fastest, moving.length());
                if (speed != null) {
                    worst = Math.max(worst, moving.subtract(speed).length());
                }
                speed = moving;
            }
            before = now;
        }
        helper.assertTrue(worst < fastest * 0.12, "the speed jumped by " + worst + " of " + fastest);
        helper.assertTrue(Math.abs(path.at(75).from().x - 20) < 0.6, "the hold drifted to " + path.at(75).from().x);
        helper.assertTrue(Math.abs(path.at(40).from().x - 9) < 1.5, "a key was missed: " + path.at(40).from().x);
        near(helper, path.at(20).fov(), 70, "an unnamed lens is the player's");
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "words")
    public static void everyNameHasText(GameTestHelper helper) {
        List<String> keys = new ArrayList<>(List.of("message.atherium.spell.cooling"));
        for (Spell spell : Spell.values()) {
            keys.add("spell.atherium." + spell.id());
        }
        for (var card : Card.values()) {
            keys.add("card.atherium." + card.id());
            keys.add("card.atherium." + card.id() + ".line");
        }
        for (var reading : Card.Reading.values()) {
            keys.add("hud.atherium.deck." + reading.id());
        }
        for (String word : List.of("doubled", "fizzles", "twice", "journey_won", "jackpot", "fall")) {
            keys.add("hud.atherium.deck." + word);
        }
        for (var figure : Figure.values()) {
            keys.add("hud.atherium.stars." + figure.id);
        }
        for (String beast : List.of("hunter", "scales", "serpent")) {
            keys.add("hud.atherium.stars." + beast);
        }
        for (Milestone deed : Milestone.values()) {
            keys.add("milestone.atherium." + deed.id());
            keys.add("milestone.atherium." + deed.id() + ".how");
        }
        for (Stage stage : Stage.values()) {
            keys.add("stage.atherium." + stage.id());
            keys.add("stage.atherium." + stage.id() + ".full");
        }
        for (CreatureType type : CreatureType.values()) {
            keys.add("entity.atherium." + type.id());
        }
        for (CreatureType power : Inquiry.POWERS) {
            String key = "power.atherium." + power.id() + ".";
            for (String step : List.of("signs", "research", "disrupt", "confront", "reward")) {
                keys.add(key + step);
            }
        }
        for (String kind : List.of("fire", "arrows", "magic", "blasts", "blades")) {
            keys.add("message.atherium.mantle." + kind);
        }
        for (String what : List.of("attuned", "circle_broken", "crowded", "empty", "let_go", "meteor_busy", "night",
                "offerings", "outside", "partial", "running", "sky", "unknown_power", "wave", "failed.abandoned",
                "failed.broken", "failed.overrun")) {
            keys.add("message.atherium.ritual." + what);
        }
        for (var kit : List.of(ThirteenthHour.KIT,
                HallOfGlass.KIT,
                StarCartographer.KIT,
                FoolsDeck.KIT)) {
            List<Integer> states = new ArrayList<>(List.of(0));
            for (int i = 0; i < states.size(); i++) {
                for (var press : dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.FormKit.Press.values()) {
                    var step = kit.next(states.get(i), press);
                    keys.add("move.atherium." + kit.id().getPath() + "." + step.move().id());
                    if (!states.contains(step.next())) {
                        states.add(step.next());
                    }
                }
            }
        }
        for (int state = 0; state < 4; state++) {
            for (var press : Combo.Press.values()) {
                keys.add("move.atherium." + Combo.next(state, press)
                        .move().name().toLowerCase(Locale.ROOT));
            }
        }
        for (Relic relic : Relic.values()) {
            for (String part : List.of("dominion", "dominion.desc", "miracle", "miracle.desc", "defiance",
                    "defiance.desc", "defiance.done")) {
                keys.add("divine.atherium." + relic.item + "." + part);
            }
        }
        var language = Language.getInstance();
        List<String> missing = keys.stream().filter(k -> !language.has(k)).distinct().toList();
        helper.assertTrue(missing.isEmpty(), "no text for " + missing);
        helper.succeed();
    }

    private static ServerPlayer god(GameTestHelper helper, String item) {
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, Blocks.STONE);
        }
        ServerPlayer player = holding(helper, item);
        player.getPersistentData().remove(Divinity.MORTAL);
        for (int i = 0; i < 61; i++) {
            player.tick();
        }
        Mana.get(player).set(100);
        return player;
    }

    private static void slay(ServerPlayer player) {
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().generic(), 1000);
    }

    private static void strike(ServerPlayer player, Mob by, float amount) {
        player.invulnerableTime = 0;
        player.hurt(player.damageSources().mobAttack(by), amount);
    }

    private static boolean miracle(ServerPlayer player) {
        player.setShiftKeyDown(true);
        var result = player.gameMode.useItem(player, player.serverLevel(), player.getMainHandItem(),
                InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        return result == InteractionResult.SUCCESS;
    }

    @GameTest(template = EMPTY, batch = "god_lives", timeoutTicks = 100)
    public static void ninefoldBladeHasNineLives(GameTestHelper helper) {
        ServerPlayer player = god(helper, "ninefold_blade");
        for (int i = 0; i < 8; i++) {
            slay(player);
            helper.assertTrue(player.isAlive(), "sword " + (i + 1) + " breaks instead");
            near(helper, player.getHealth(), player.getMaxHealth(), "whole again");
        }
        slay(player);
        helper.assertTrue(!player.isAlive(), "the ninth life is the last");
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "god_blade", timeoutTicks = 400)
    public static void ninefoldBladeDisarmsAndParts(GameTestHelper helper) {
        ServerPlayer player = god(helper, "ninefold_blade");
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 3));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        strike(player, husk, 4);
        helper.assertTrue(husk.getMainHandItem().isEmpty(), "whoever strikes is disarmed");
        husk.discard();
        var arrow = helper.spawn(EntityType.ARROW, new Vec3(4.5, 2.2, 5));
        arrow.setDeltaMovement(0, 0, -0.5);
        BlockPos water = new BlockPos(4, 1, 6);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(arrow.isRemoved(), "an arrow on its way in is cut down");
            helper.setBlock(water, Blocks.WATER);
            helper.assertTrue(miracle(player), "sneak and use");
            helper.assertTrue(helper.getBlockState(water).isAir(), "the water parts");
            near(helper, Mana.get(player).mana(), 85, "paid for");
        });
        helper.runAfterDelay(320, () -> {
            helper.assertTrue(helper.getBlockState(water).is(Blocks.WATER), "and closes again");
            player.getPersistentData().putBoolean(KingEncounter.DOOMED, true);
            slay(player);
            helper.assertTrue(!player.isAlive(), "an execution is not to be escaped");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "god_sky", timeoutTicks = 200)
    public static void astrolabeTurnsTheSky(GameTestHelper helper) {
        var level = helper.getLevel();
        long before = level.getDayTime();
        level.setDayTime(1000);
        ServerPlayer player = god(helper, "twin_astrolabe");
        helper.assertTrue(miracle(player), "the sky turns");
        helper.runAfterDelay(50, () -> {
            long time = level.getDayTime() % 24000;
            helper.assertTrue(time >= 17999 && time < 18100, "to midnight, not " + time);
            Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
            husk.setTarget(player);
            helper.assertTrue(husk.getTarget() == null, "unseen under the moon");
            slay(player);
            helper.assertTrue(player.isAlive(), "the sky turns for them");
            helper.assertTrue(level.getDayTime() % 24000 < 12500, "back to day");
            level.setDayTime(before);
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "god_star", timeoutTicks = 200)
    public static void cataclysmStaffHoldsASun(GameTestHelper helper) {
        ServerPlayer player = god(helper, "starfall_staff");
        player.invulnerableTime = 0;
        helper.assertTrue(!player.hurt(player.damageSources().onFire(), 5), "fire is nothing");
        helper.assertTrue(!player.hurt(player.damageSources().explosion(null, null), 5), "nor is a blast");
        player.setXRot(25);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 1, 6));
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        husk.setHealth(100);
        double floor = husk.getY();
        helper.assertTrue(miracle(player), "a sun is hung");
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(husk.getY() > floor + 1, "taken up: " + (husk.getY() - floor));
            slay(player);
            helper.assertTrue(player.isAlive(), "they go off instead of dying");
            helper.assertTrue(husk.getHealth() <= 70, "and burn what is near: " + husk.getHealth());
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "god_lens", timeoutTicks = 100)
    public static void overlapLensSharesAndMisplacesHarm(GameTestHelper helper) {
        ServerPlayer player = god(helper, "overlap_lens");
        Mob first = tough(helper, new BlockPos(4, 1, 4));
        Mob second = tough(helper, new BlockPos(6, 1, 6));
        helper.assertTrue(miracle(player), "laid over one another");
        first.hurt(first.damageSources().generic(), 10);
        near(helper, first.getHealth(), 490, "the one struck");
        near(helper, second.getHealth(), 490, "and the other");
        slay(player);
        helper.assertTrue(player.isAlive(), "the death was meant for someone else");
        helper.assertTrue(first.getHealth() < 400 && second.getHealth() < 400, "who had it: " + first.getHealth());
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "god_time", timeoutTicks = 100)
    public static void chronosScepterHastensAndUnhappens(GameTestHelper helper) {
        ServerPlayer player = god(helper, "chronos_scepter");
        BlockPos crop = new BlockPos(2, 1, 3);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(crop, Blocks.WHEAT);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        helper.assertTrue(miracle(player), "years pass");
        helper.assertTrue(helper.getBlockState(crop).getValue(CropBlock.AGE) == 7, "the wheat is grown");
        near(helper, husk.getHealth(), 15, "and a quarter of the husk is gone");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        slay(player);
        helper.assertTrue(player.isAlive() && !player.hasEffect(MobEffects.POISON), "it had not happened");
        near(helper, player.getHealth(), player.getMaxHealth(), "none of it");
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "god_censer", timeoutTicks = 100)
    public static void abyssalCenserDevoursAndSwallows(GameTestHelper helper) {
        ServerPlayer player = god(helper, "abyssal_censer");
        Mob pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 1, 3));
        pig.hurt(player.damageSources().playerAttack(player), 100);
        helper.assertTrue(player.getInventory().countItem(Items.PORKCHOP) > 0, "the dead's goods come to hand");
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 1, 3));
        helper.assertTrue(miracle(player), "hands come up");
        helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && husk.hasEffect(MobEffects.WEAKNESS),
                "and hold it");
        player.setOnGround(true);
        double stood = player.getZ();
        helper.runAfterDelay(25, () -> {
            player.setOnGround(false);
            player.teleportTo(player.getX(), player.getY(), stood + 6);
            slay(player);
            helper.assertTrue(player.isAlive(), "swallowed instead");
            helper.assertTrue(Math.abs(player.getZ() - stood) < 0.5, "and put down where they stood before");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "god_hour", timeoutTicks = 300)
    public static void thirteenthHourOwesItsWounds(GameTestHelper helper) {
        ServerPlayer player = god(helper, "thirteenth_hour");
        Mob husk = tough(helper, new BlockPos(4, 1, 6));
        strike(player, husk, 5);
        near(helper, player.getHealth(), 20, "owed, not taken");
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(player.getHealth() < 20, "paid off a little at a time");
            float left = player.getHealth();
            helper.assertTrue(miracle(player), "settle");
            near(helper, husk.getHealth(), 495, "what it dealt, it takes");
            helper.runAfterDelay(25, () -> {
                near(helper, player.getHealth(), left, "and nothing more is owed");
                slay(player);
                helper.assertTrue(player.isAlive(), "a debt, not yet a death");
                helper.runAfterDelay(25, () -> {
                    helper.assertTrue(player.isAlive(), "the thirteenth stroke");
                    near(helper, player.getHealth(), 20, "erased");
                    strike(player, husk, 100);
                    helper.assertTrue(player.isAlive(), "cannot die");
                    near(helper, player.getHealth(), 1, "but can be brought low");
                    done(helper, player);
                });
            });
        });
    }

    @GameTest(template = EMPTY, batch = "god_glass", timeoutTicks = 100)
    public static void hallOfGlassAnswersEveryBlow(GameTestHelper helper) {
        ServerPlayer player = god(helper, "hall_of_glass");
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        strike(player, husk, 6);
        near(helper, husk.getHealth(), 14, "the whole blow goes back");
        near(helper, player.getHealth(), 17, "and half of it lands");
        var arrow = helper.spawn(EntityType.ARROW, new Vec3(3, 2.2, 4));
        arrow.setDeltaMovement(0, 0, -0.5);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(arrow.isRemoved() || arrow.getDeltaMovement().z > 0, "a shot turns round");
            arrow.discard();
            double mine = player.getZ(), theirs = husk.getZ();
            helper.assertTrue(miracle(player), "exchange");
            helper.assertTrue(Math.abs(player.getZ() - theirs) < 0.5 && Math.abs(husk.getZ() - mine) < 0.5,
                    "places are traded");
            near(helper, player.getHealth(), 20, "and wounds");
            near(helper, husk.getHealth(), 11, "with it");
            slay(player);
            helper.assertTrue(player.isAlive() && player.hasEffect(MobEffects.INVISIBILITY), "a reflection died");
            done(helper, player);
        });
    }

    @GameTest(template = EMPTY, batch = "god_sextant", timeoutTicks = 100)
    public static void starCartographerWalksTheStarRoad(GameTestHelper helper) {
        ServerPlayer player = god(helper, "star_cartographer");
        player.invulnerableTime = 0;
        helper.assertTrue(!player.hurt(player.damageSources().fall(), 30), "no fall hurts");
        player.setXRot(20);
        double from = player.getZ();
        helper.assertTrue(miracle(player), "a road");
        helper.assertTrue(player.getZ() - from > 3, "walked: " + (player.getZ() - from));
        slay(player);
        helper.assertTrue(player.isAlive() && player.hasEffect(MobEffects.LEVITATION), "taken up instead");
        done(helper, player);
    }

    @GameTest(template = EMPTY, batch = "god_deck", timeoutTicks = 100)
    public static void foolsDeckPlaysTheMagicianAndDeath(GameTestHelper helper) {
        ServerPlayer player = god(helper, "fools_deck");
        var level = helper.getLevel();
        var around = player.getBoundingBox().inflate(9);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 1, 6));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        husk.setCustomName(Component.literal("Old Tomas"));
        helper.assertTrue(miracle(player), "the Magician");
        helper.assertTrue(!husk.isAlive(), "no husk");
        var changed = level.getEntitiesOfClass(Mob.class, around,
                m -> m.getPersistentData().contains("atherium:was"));
        helper.assertTrue(changed.size() == 1, "something harmless instead: " + changed.size());
        changed.getFirst().getPersistentData().putLong("atherium:until", 0);
        helper.runAfterDelay(3, () -> {
            var back = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class, around,
                    Mob::hasCustomName);
            helper.assertTrue(back.size() == 1 && back.getFirst().getMainHandItem().is(Items.IRON_SWORD),
                    "and it comes back as it was");
            back.getFirst().discard();
            int missed = 0;
            Mob other = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(2, 1, 6));
            for (int i = 0; i < 40; i++) {
                float before = player.getHealth();
                strike(player, other, 0.1F);
                missed += player.getHealth() == before ? 1 : 0;
            }
            helper.assertTrue(missed > 0 && missed < 40, "some blows miss: " + missed);
            Mob pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(6, 1, 3));
            pig.hurt(player.damageSources().playerAttack(player), 100);
            int pork = level.getEntitiesOfClass(ItemEntity.class, around, e -> e.getItem().is(Items.PORKCHOP))
                    .stream().mapToInt(e -> e.getItem().getCount()).sum();
            helper.assertTrue(pork >= 2, "the dead leave twice: " + pork);
            slay(player);
            helper.assertTrue(player.isAlive() && player.getActiveEffects().size() >= 2, "Death is a new hand");
            done(helper, player);
        });
    }

    private static void near(GameTestHelper helper, float actual, float expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < 0.01F, what + ": expected " + expected + ", got " + actual);
    }

    private static List<Creature> keepers(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Creature.class,
                new AABB(helper.absolutePos(FOCUS)).inflate(12),
                c -> c.creature() == CreatureType.TITHE_KEEPER);
    }

    private static void pillars(GameTestHelper helper, Tier tier) {
        for (int[] at : tier.pillars()) {
            for (int y = 0; y < tier.pillarHeight; y++) {
                helper.setBlock(FOCUS.offset(at[0], y, at[1]), ModBlocks.get("ritual_pillar"));
            }
        }
    }

    private static void rite(GameTestHelper helper, ServerPlayer player, Tier tier, Runnable then,
                             Item... offerings) {
        circle(helper, tier, offerings);
        pillars(helper, tier);
        helper.assertTrue(work(helper, player), "the rite should begin");
        skip(helper, tier.length);
        helper.runAfterDelay(3, then);
    }

    private static long hour(GameTestHelper helper) {
        return Math.floorMod(helper.getLevel().getDayTime(), 24_000L);
    }

    @GameTest(template = EMPTY, batch = "rite_hours", timeoutTicks = 200)
    public static void riteMovesTheHoursAndWhatNeedsThem(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var level = helper.getLevel();
        long was = level.getDayTime();
        level.setDayTime(1000);
        helper.runAfterDelay(4, () -> {
            circle(helper, Tier.LESSER, Items.CLOCK, Items.TORCH);
            helper.assertTrue(!work(helper, player), "there is no dawn to hasten by day");
            level.setDayTime(14_000);
            helper.runAfterDelay(4, () -> rite(helper, player, Tier.LESSER, () -> {
                helper.assertTrue(hour(helper) >= 1000 && hour(helper) < 1100, "morning: " + hour(helper));
                helper.assertTrue(level.getDayTime() >= 25_000, "the next morning, never the last one");
                helper.runAfterDelay(4, () -> rite(helper, player, Tier.LESSER, () -> {
                    helper.assertTrue(hour(helper) >= 13_000 && hour(helper) < 13_100, "evening: " + hour(helper));
                    level.setDayTime(was);
                    done(helper, player);
                }, Items.CLOCK, Items.COAL));
            }, Items.CLOCK, Items.TORCH));
        });
    }

    @GameTest(template = EMPTY, batch = "rite_vigil", timeoutTicks = 200)
    public static void vigilAndRecallWorkByNight(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var level = helper.getLevel();
        long was = level.getDayTime();
        level.setDayTime(18_000 + 24_000 * 3);
        var wolf = helper.spawn(EntityType.WOLF, new BlockPos(6, 1, 6));
        wolf.tame(player);
        wolf.setCustomName(Component.literal("Bramble"));
        helper.runAfterDelay(4, () -> {
            circle(helper, Tier.GREATER, Items.AMETHYST_BLOCK, Items.PHANTOM_MEMBRANE, Items.GLASS_BOTTLE);
            pillars(helper, Tier.GREATER);
            helper.assertTrue(!work(helper, player), "not under a waning moon");
            circle(helper, Tier.GREATER, Items.SOUL_LANTERN, Items.GOLDEN_APPLE, Items.BONE);
            helper.assertTrue(!work(helper, player), "nothing of theirs has died yet");
            wolf.kill();
            helper.assertTrue(Lost.waiting(player), "the wolf is remembered");
            rite(helper, player, Tier.GREATER, () -> {
                var back = level.getEntitiesOfClass(Wolf.class,
                        new AABB(helper.absolutePos(FOCUS)).inflate(6),
                        w -> w.isAlive() && w.isOwnedBy(player));
                helper.assertTrue(back.size() == 1 && back.get(0).getName().getString().equals("Bramble"),
                        "the same wolf is back");
                helper.assertTrue(back.get(0).getHealth() == back.get(0).getMaxHealth(), "and whole");
                helper.assertTrue(!Lost.waiting(player), "and no longer waiting");
                back.get(0).discard();

                level.setDayTime(18_000);
                helper.runAfterDelay(4, () -> {
                    float cap = Mana.get(player).cap();
                    rite(helper, player, Tier.GREATER, () -> {
                        helper.assertTrue(player.hasEffect(RiteEffects.MOONLIT), "moonlit");
                        Mana.tick(player);
                        near(helper, Mana.get(player).cap(), cap + RiteEffects.MANA, "a deeper pool");
                        player.removeEffect(RiteEffects.MOONLIT);
                        Mana.tick(player);
                        near(helper, Mana.get(player).cap(), cap, "until it wears off");
                        level.setDayTime(was);
                        done(helper, player);
                    }, Items.AMETHYST_BLOCK, Items.PHANTOM_MEMBRANE, Items.GLASS_BOTTLE);
                });
            }, Items.SOUL_LANTERN, Items.GOLDEN_APPLE, Items.BONE);
        });
    }

    @GameTest(template = EMPTY, batch = "rite_ward", timeoutTicks = 200)
    public static void hallowedGroundThrowsOutAndKeepsOut(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var level = helper.getLevel();
        var zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 8));
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 7));
        BlockPos focus = helper.absolutePos(FOCUS);
        rite(helper, player, Tier.GREATER, () -> {
            helper.assertTrue(Wards.warded(level, focus.getX() + 10, focus.getZ()), "hallowed");
            helper.assertTrue(!Wards.warded(level, focus.getX() + Wards.RADIUS + 3, focus.getZ()), "only so far");
            helper.assertTrue(!Wards.warded(level, zombie.getX(), zombie.getZ()), "the dead are thrown out");
            helper.assertTrue(Wards.warded(level, cow.getX(), cow.getZ()), "the living are not");
            circle(helper, Tier.GREATER, Items.LANTERN, Items.IRON_BLOCK, Items.GOLD_INGOT);
            helper.assertTrue(!work(helper, player), "ground is not hallowed twice");
            helper.setBlock(FOCUS, Blocks.AIR);
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(!Wards.warded(level, focus.getX(), focus.getZ()), "gone with its focus");
                zombie.discard();
                cow.discard();
                done(helper, player);
            });
        }, Items.LANTERN, Items.IRON_BLOCK, Items.GOLD_INGOT);
    }

    @GameTest(template = EMPTY, batch = "rite_dream", timeoutTicks = 200)
    public static void landDreamsAnotherBiome(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var level = helper.getLevel();
        BlockPos focus = helper.absolutePos(FOCUS);
        var was = level.getBiome(focus);
        rite(helper, player, Tier.GREATER, () -> {
            helper.assertTrue(level.getBiome(focus).is(Biomes.CHERRY_GROVE),
                    "blossom: " + level.getBiome(focus).unwrapKey());
            circle(helper, Tier.GREATER, Items.AMETHYST_BLOCK, Items.CHERRY_SAPLING);
            helper.assertTrue(!work(helper, player), "it dreams that already");
            var chunk = level.getChunkAt(focus);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    level.getChunk(chunk.getPos().x + dx, chunk.getPos().z + dz)
                            .fillBiomesFromNoise((x, y, z, sampler) -> was,
                                    level.getChunkSource().randomState().sampler());
                }
            }
            done(helper, player);
        }, Items.AMETHYST_BLOCK, Items.CHERRY_SAPLING);
    }

    @GameTest(template = EMPTY, batch = "rite_skyrock", timeoutTicks = 600)
    public static void skyrockRisesWithAWayUp(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        var level = helper.getLevel();
        BlockPos focus = helper.absolutePos(FOCUS), isle = focus.above(Skyrock.HEIGHT);
        rite(helper, player, Tier.GRAND, () -> helper.runAfterDelay(120, () -> {
            var rock = BlockPos.betweenClosedStream(isle.offset(-9, -8, -9), isle.offset(9, 9, 9))
                    .filter(pos -> !level.getBlockState(pos).isAir()).map(BlockPos::immutable).toList();
            helper.assertTrue(rock.size() > 300, "an island: " + rock.size());
            helper.assertTrue(rock.stream().anyMatch(pos -> level.getBlockState(pos).is(Blocks.WATER)), "a pool");
            helper.assertTrue(rock.stream().anyMatch(pos -> level.getBlockState(pos).is(Blocks.OAK_LOG)), "a tree");
            helper.assertTrue(BlockPos.betweenClosedStream(focus.offset(-9, 1, -9), focus.offset(9, 4, 9))
                            .anyMatch(pos -> level.getBlockState(pos).is(BlockTags.CLIMBABLE)),
                    "a vine within reach of the ground");
            helper.assertTrue(!Skyrock.roomFor(level, focus), "no second one on top of the first");
            BlockPos.betweenClosedStream(focus.offset(-12, 1, -12), focus.offset(12, Skyrock.HEIGHT + 9, 12))
                    .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            done(helper, player);
        }), Items.GRASS_BLOCK, Items.PHANTOM_MEMBRANE, Items.OAK_SAPLING);
    }

    @GameTest(template = EMPTY, batch = "rite_bargain", timeoutTicks = 200)
    public static void bargainBringsTheKeeperAndItWillNotBeStruck(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        rite(helper, player, Tier.LESSER, () -> {
            var there = keepers(helper);
            helper.assertTrue(there.size() == 1, "one Keeper: " + there.size());
            Creature keeper = there.get(0);
            circle(helper, Tier.LESSER, Items.EMERALD, Items.GOLD_INGOT);
            helper.assertTrue(!work(helper, player), "it is here already");

            player.interactOn(keeper, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.containerMenu instanceof MerchantMenu, "trading");
            var offers = ((MerchantMenu) player.containerMenu).getOffers();
            helper.assertTrue(offers.size() == 9, "four it always has and five from the pack: " + offers.size());
            for (var offer : offers) {
                String id = BuiltInRegistries.ITEM
                        .getKey(offer.getResult().getItem()).toString();
                helper.assertTrue(!offer.getResult().isEmpty() && !id.equals("minecraft:air"), "a real thing");
                helper.assertTrue(!id.contains("core") && !id.contains("heart"), "nothing of a boss: " + id);
            }
            keeper.hurt(helper.getLevel().damageSources().playerAttack(player), 50);
            helper.assertTrue(!keeper.isAlive(), "struck at, it is gone");
            helper.assertTrue(!(player.containerMenu instanceof MerchantMenu),
                    "and the stall with it");
            done(helper, player);
        }, Items.EMERALD, Items.GOLD_INGOT);
    }

    @GameTest(template = EMPTY)
    public static void everyServerSettingHasAPlaceOfItsOwn(GameTestHelper helper) {
        Set<String> paths = new HashSet<>();
        for (var field : Config.class.getFields()) {
            try {
                Object value = field.get(null);
                List<?> settings = value instanceof Config.Tuning tuning
                        ? List.of(tuning.damage(), tuning.cost(), tuning.cooldown()) : List.of(value);
                for (Object setting : settings) {
                    var path = ((ModConfigSpec.ConfigValue<?>) setting).getPath();
                    helper.assertTrue(path.size() == 2, field.getName() + " has no section: " + path);
                    helper.assertTrue(paths.add(String.join(".", path)), field.getName() + " shares " + path);
                }
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        helper.assertTrue(Config.BLINK_COST.getPath().equals(List.of("blink", "cost")), "blink's own cost");
        helper.succeed();
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }
}
