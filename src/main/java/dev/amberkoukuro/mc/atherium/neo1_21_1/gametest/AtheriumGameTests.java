package dev.amberkoukuro.mc.atherium.neo1_21_1.gametest;

import com.mojang.authlib.GameProfile;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import dev.amberkoukuro.mc.atherium.neo1_21_1.Config;
import dev.amberkoukuro.mc.atherium.neo1_21_1.cataclysm.Cataclysms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmCombo;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.RealmMove;
import dev.amberkoukuro.mc.atherium.neo1_21_1.realm.Realms;
import dev.amberkoukuro.mc.atherium.neo1_21_1.aether.RegionData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.block.PedestalEntity;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.ArcaneBolt;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Arena;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.Creature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.CreatureType;
import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.KingEncounter;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalColor;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.CrystalShape;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusFrame;
import dev.amberkoukuro.mc.atherium.neo1_21_1.focus.FocusParts;
import dev.amberkoukuro.mc.atherium.neo1_21_1.item.PartItem;
import dev.amberkoukuro.mc.atherium.neo1_21_1.magic.Magic;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.Mana;
import dev.amberkoukuro.mc.atherium.neo1_21_1.mana.ManaData;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModComponents;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModEntities;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModItems;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Crits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residue;
import dev.amberkoukuro.mc.atherium.neo1_21_1.residue.Residues;
import dev.amberkoukuro.mc.atherium.neo1_21_1.ritual.Rituals;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.CastResult;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Casting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spell.Spell;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.SpellKits;
import dev.amberkoukuro.mc.atherium.neo1_21_1.spellkit.Targeting;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Combo;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordEffects;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.SwordStrike;
import dev.amberkoukuro.mc.atherium.neo1_21_1.sword.Swords;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.DecrepitTreeFeature;
import dev.amberkoukuro.mc.atherium.neo1_21_1.world.HollowStructures;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Run with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(Atherium.MODID)
@PrefixGameTestTemplate(false)
public final class AtheriumGameTests {
    private static final String EMPTY = "empty";

    @GameTest(template = EMPTY)
    public static void castingSpendsMana(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.assertTrue(Mana.get(player).mana() == ManaData.max(), "a new player starts full");
        helper.assertTrue(cast(player, Spell.ARCANE_BOLT) == CastResult.SUCCESS, "bolt should cast");
        near(helper, Mana.get(player).mana(), ManaData.max() - Casting.cost(player, Spell.ARCANE_BOLT, FocusParts.WAND), "bolt cost");

        Mana.get(player).set(1);
        helper.assertTrue(cast(player, Spell.ARCANE_BOLT) == CastResult.NO_MANA, "bolt needs mana");
        near(helper, Mana.get(player).mana(), 1, "a failed cast costs nothing");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void manaRegenerates(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        // Other tests' creatures may have drawn on this region, which slows regeneration.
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

    @GameTest(template = EMPTY)
    public static void ritualNeedsOfferingsAndChalk(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        for (BlockPos floor : BlockPos.betweenClosed(0, 0, 0, 8, 0, 8)) {
            helper.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
        }
        BlockPos focus = new BlockPos(4, 1, 4);
        helper.setBlock(focus, ModBlocks.get("ritual_focus"));
        BlockPos[] pedestals = {new BlockPos(2, 1, 4), new BlockPos(6, 1, 4)};
        var offerings = new net.minecraft.world.item.Item[] {Items.GLOWSTONE_DUST, Items.QUARTZ};
        for (int i = 0; i < 2; i++) {
            helper.setBlock(pedestals[i], ModBlocks.get("pedestal"));
            ((PedestalEntity) helper.getBlockEntity(pedestals[i])).setItem(new ItemStack(offerings[i]));
        }
        helper.assertTrue(!Rituals.perform(player, helper.absolutePos(focus)), "no chalk yet");
        for (int x = 2; x < 6; x++) {
            helper.setBlock(new BlockPos(x, 1, 2), ModBlocks.get("chalk_line"));
            helper.setBlock(new BlockPos(x, 1, 6), ModBlocks.get("chalk_line"));
        }
        helper.assertTrue(Rituals.perform(player, helper.absolutePos(focus)), "ritual should work");
        helper.assertTrue(((PedestalEntity) helper.getBlockEntity(pedestals[0])).item().isEmpty(), "consumed");
        done(helper, player);
    }

    @GameTest(template = EMPTY)
    public static void everyCreatureSpawnsAndTicks(GameTestHelper helper) {
        var spawned = new java.util.ArrayList<net.minecraft.world.entity.Entity>();
        for (CreatureType type : CreatureType.values()) {
            spawned.add(helper.spawn(ModEntities.creature(type), new BlockPos(4, 1, 4)));
        }
        helper.runAfterDelay(90, () -> {
            spawned.forEach(net.minecraft.world.entity.Entity::discard);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY)
    public static void chalkStrokesJoinAndTurn(GameTestHelper helper) {
        var chalk = (dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock) ModBlocks.get("chalk_line");
        var sides = dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock.class;
        BlockPos middle = new BlockPos(2, 2, 2);
        for (BlockPos pos : new BlockPos[] {middle, middle.north(), middle.east()}) {
            helper.setBlock(pos.below(), Blocks.STONE);
        }
        helper.setBlock(middle, chalk.drawnAt(helper.getLevel(), helper.absolutePos(middle), Direction.EAST));
        helper.assertTrue(helper.getBlockState(middle).getValue(
                dev.amberkoukuro.mc.atherium.neo1_21_1.block.ChalkBlock.FACING) == Direction.EAST, "facing");
        helper.setBlock(middle.north(), chalk);
        helper.setBlock(middle.east(), chalk);
        BlockState corner = helper.getBlockState(middle);
        helper.assertTrue(corner.getValue(chalk.side(Direction.NORTH)) && corner.getValue(chalk.side(Direction.EAST))
                && !corner.getValue(chalk.side(Direction.SOUTH)) && !corner.getValue(chalk.side(Direction.WEST)),
                "corner " + corner);
        helper.assertTrue(helper.getBlockState(middle.north()).getValue(chalk.side(Direction.SOUTH)), "back link");
        helper.setBlock(middle.north(), Blocks.AIR);
        helper.assertTrue(!helper.getBlockState(middle).getValue(chalk.side(Direction.NORTH)), "unlink");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void pillarsJoinAndKeepsakesDoNotStack(GameTestHelper helper) {
        Block pillar = ModBlocks.get("ritual_pillar");
        BlockPos base = new BlockPos(2, 2, 2);
        for (int y = 0; y < 3; y++) {
            helper.setBlock(base.above(y), pillar);
        }
        var up = dev.amberkoukuro.mc.atherium.neo1_21_1.block.PillarBlock.UP;
        var down = dev.amberkoukuro.mc.atherium.neo1_21_1.block.PillarBlock.DOWN;
        helper.assertTrue(helper.getBlockState(base).getValue(up) && !helper.getBlockState(base).getValue(down),
                "base");
        helper.assertTrue(helper.getBlockState(base.above()).getValue(up)
                && helper.getBlockState(base.above()).getValue(down), "shaft");
        helper.assertTrue(!helper.getBlockState(base.above(2)).getValue(up), "capital");

        for (String id : new String[] {"ritual_dagger", "grimoire", "research_journal", "echo_ring", "aether_lens"}) {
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

        var hood = (net.minecraft.world.item.ArmorItem) ModItems.stack("apprentice_hood").getItem();
        helper.assertTrue(hood.getMaterial().value().layers().get(0).texture(false).getNamespace()
                .equals(Atherium.MODID), "borrowed armour art");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dataFilesLoad(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (String name : new String[] {"ruined_observatory", "sunken_library", "wizard_tower",
                "overgrown_greenhouse", "catacomb", "frozen_clocktower", "mirage_palace", "failed_laboratory",
                "standing_stones"}) {
            helper.assertTrue(server.registryAccess().registryOrThrow(Registries.STRUCTURE)
                    .containsKey(Atherium.id(name)), name + " structure");
        }
        for (String name : new String[] {"astral_sea", "veil", "dreaming", "angled_city"}) {
            // The test server only creates the vanilla dimensions, so check the types loaded.
            helper.assertTrue(server.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE)
                    .containsKey(Atherium.id(name)), name);
        }
        helper.assertTrue(server.registryAccess().registryOrThrow(Rituals.REGISTRY).size() == 6, "rituals");
        for (String recipe : new String[] {"apprentice_wand", "arcane_staff", "focus_crystal_ember", "assembly"}) {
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
            helper.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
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
        // Healing is the proof: it only heals by drinking, and other tests may refill the region.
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
            helper.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
        }
        Creature king = creature(helper, CreatureType.HOLLOW_KING);
        Zombie dummy = target(helper);
        dummy.setInvulnerable(true);
        king.setTarget(dummy);
        java.util.function.Supplier<java.util.List<Mob>> court = () -> helper.getLevel().getEntitiesOfClass(Mob.class,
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
            var saved = new net.minecraft.nbt.CompoundTag();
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
            helper.setBlock(floor, net.minecraft.world.level.block.Blocks.STONE);
        }
        // A box around the king: anything raised outside it would be out of sight.
        for (BlockPos wall : BlockPos.betweenClosed(1, 1, 1, 7, 6, 7)) {
            boolean edge = wall.getX() == 1 || wall.getX() == 7 || wall.getZ() == 1 || wall.getZ() == 7;
            if (edge) {
                helper.setBlock(wall, net.minecraft.world.level.block.Blocks.STONE);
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
            var inside = new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(1, 1, 1)))
                    .minmax(new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(7, 6, 7))));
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
        // High above the test grid so they disturb nothing.
        var level = helper.getLevel();
        BlockPos sky = helper.absolutePos(new BlockPos(0, 0, 0)).atY(150);
        level.setChunkForced(sky.getX() >> 4, sky.getZ() >> 4, true);
        for (HollowStructures design : HollowStructures.values()) {
            design.build(level, sky, net.minecraft.core.Direction.SOUTH);
            helper.assertTrue(BlockPos.betweenClosedStream(sky.offset(-16, 0, 0), sky.offset(16, 20, 64))
                    .anyMatch(p -> level.getBlockState(p).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK)),
                    design.name() + " has a crowned throne");
        }
        for (BlockPos p : BlockPos.betweenClosed(sky.offset(-19, -9, -2), sky.offset(19, 45, 66))) {
            level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        level.getEntitiesOfClass(Creature.class, new net.minecraft.world.phys.AABB(sky).inflate(70),
                c -> c.creature() == CreatureType.HOLLOW_KING).forEach(Creature::discard);
        level.setChunkForced(sky.getX() >> 4, sky.getZ() >> 4, false);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void decrepitTreeGrows(GameTestHelper helper) {
        BlockPos soil = new BlockPos(4, 0, 4);
        helper.setBlock(soil, net.minecraft.world.level.block.Blocks.DIRT);
        DecrepitTreeFeature.plant(helper.getLevel(), helper.absolutePos(soil.above()),
                net.minecraft.util.RandomSource.create(3));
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
            HollowStructures.E.build(level, sky, net.minecraft.core.Direction.SOUTH);
            var king = level.getEntitiesOfClass(Creature.class,
                    new net.minecraft.world.phys.AABB(sky).inflate(70), c -> c.creature() == CreatureType.HOLLOW_KING);
            helper.assertTrue(king.size() == 1, "one king on the throne");
            Creature hollow = king.getFirst();
            Arena arena = hollow.arena();
            ServerPlayer player = player(helper);
            var armour = new net.minecraft.world.item.ItemStack[] {
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_HELMET),
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE)};
            helper.assertTrue(hollow.stage() == KingEncounter.Stage.DORMANT, "seated");
            helper.assertTrue(!hollow.hurt(player.damageSources().playerAttack(player), 50), "untouchable while seated");
            var inside = arena.at(0, 4.2, 23);
            helper.runAfterDelay(70, () -> player.teleportTo(inside.x, inside.y, inside.z));
            helper.runAfterDelay(80, () -> helper.assertTrue(hollow.stage() == KingEncounter.Stage.RISING,
                    "rising, was " + hollow.stage()));
            // Nobody is at the keyboard, so stand the mock player in the graveyard for the walk.
            var graves = arena.at(0, 0, 4.5);
            // Full resistance, or the court finishes the mock player before the test means to.
            helper.runAfterDelay(220, () -> {
                player.teleportTo(graves.x, graves.y, graves.z);
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                        net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2000, 4));
            });
            helper.runAfterDelay(580, () -> {
                helper.assertTrue(hollow.stage() == KingEncounter.Stage.FIGHT, "fighting, was " + hollow.stage());
                helper.assertTrue(level.getBlockState(arena.centre().offset(11, 2, 0)).is(ModBlocks.WARD.get()), "warded");
                helper.assertTrue(arena.radius(hollow.position()) < 10, "king is inside");
            });
            helper.runAfterDelay(680, () -> {
                player.removeAllEffects();
                player.invulnerableTime = 0;
                // Unbreaking armour: a killing blow that wears it out stalls the server for a minute.
                var unbreaking = level.registryAccess()
                        .lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                        .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING);
                for (var piece : java.util.Map.of(
                        net.minecraft.world.entity.EquipmentSlot.HEAD, armour[0],
                        net.minecraft.world.entity.EquipmentSlot.CHEST, armour[1]).entrySet()) {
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
                            .is(net.minecraft.world.level.block.Blocks.CHEST), "a chest under grave " + grave);
                }
                var seats = dev.amberkoukuro.mc.atherium.neo1_21_1.world.KingSeats.of(level);
                hollow.kill();
                helper.assertTrue(seats.waiting(arena.centre()), "his return is booked");
                // Too early, then ten minutes on.
                seats.tick(level);
                helper.assertTrue(seats.waiting(arena.centre()), "not before time");
                var clock = (net.minecraft.world.level.storage.ServerLevelData) level.getLevelData();
                long now = level.getGameTime();
                clock.setGameTime(now + dev.amberkoukuro.mc.atherium.neo1_21_1.world.KingSeats.RESPAWN_TICKS - 1);
                seats.tick(level);
                helper.assertTrue(seats.waiting(arena.centre()), "not a tick early");
                clock.setGameTime(now + dev.amberkoukuro.mc.atherium.neo1_21_1.world.KingSeats.RESPAWN_TICKS);
                seats.tick(level);
                clock.setGameTime(now);
                helper.assertTrue(!seats.waiting(arena.centre()), "back on time");
                // Only this arena's: the jump in time also brings back Kings that other tests killed nearby.
                var returned = level.getEntitiesOfClass(Creature.class,
                        new net.minecraft.world.phys.AABB(arena.centre()).inflate(70),
                        c -> c.creature() == CreatureType.HOLLOW_KING && c.isAlive()
                                && c.arena().centre().equals(arena.centre()));
                helper.assertTrue(returned.size() == 1 && returned.getFirst().stage() == KingEncounter.Stage.DORMANT,
                        "one King, seated: " + returned.size());
                returned.getFirst().discard();
                for (BlockPos p : BlockPos.betweenClosed(sky.offset(-19, -9, -2), sky.offset(19, 45, 66))) {
                    level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                }
                done(helper, player);
            });
        });
    }

    @GameTest(template = EMPTY)
    public static void everyRuinDrawsInsideItsFootprintAndGenerates(GameTestHelper helper) {
        var level = helper.getLevel();
        var structures = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        BlockPos origin = helper.absolutePos(new BlockPos(0, 0, 0)).atY(100);
        for (var design : dev.amberkoukuro.mc.atherium.neo1_21_1.world.Ruins.values()) {
            var drawing = dev.amberkoukuro.mc.atherium.neo1_21_1.world.Builder.draw(design, origin,
                    net.minecraft.core.Direction.SOUTH, 7);
            helper.assertTrue(structures.containsKey(dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium.id(design.id())),
                    design.id() + " is registered for world generation");
            int chests = 0;
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-design.halfWidth() - 1, -design.below() - 1, -2),
                    origin.offset(design.halfWidth() + 1, design.height() + 1, design.depth() + 1))) {
                if (drawing.get(p).is(net.minecraft.world.level.block.Blocks.CHEST)) {
                    chests++;
                }
            }
            helper.assertTrue(chests > 0, design.id() + " holds a chest");
        }
        helper.assertTrue(structures.containsKey(dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium.id("kings_seat")),
                "the King's Seat generates");
        for (var table : new String[] {"grave/wren", "library_vault", "standing_stones"}) {
            var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium.id("chests/" + table));
            helper.assertTrue(level.getServer().reloadableRegistries().getLootTable(key)
                    != net.minecraft.world.level.storage.loot.LootTable.EMPTY, table + " loads");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeTabsHoldEverythingOnce(GameTestHelper helper) {
        var level = helper.getLevel();
        var params = new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                level.enabledFeatures(), true, level.registryAccess());
        var seen = new java.util.HashMap<net.minecraft.world.item.Item, String>();
        for (var tab : dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModTabs.ALL) {
            tab.get().buildContents(params);
            String name = tab.getId().getPath();
            helper.assertTrue(!tab.get().getDisplayItems().isEmpty(), name + " is empty");
            for (var stack : tab.get().getDisplayItems()) {
                String other = seen.put(stack.getItem(), name);
                helper.assertTrue(other == null || other.equals(name), stack + " is in two tabs");
            }
        }
        for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals("atherium") && !id.getPath().equals("arcane_bolt")) {
                helper.assertTrue(seen.containsKey(item), id + " is in no tab");
            }
        }
        helper.succeed();
    }

    // --- the Ninefold Blade. Each has its own batch: its swords reach a long way. ---

    @GameTest(template = EMPTY, batch = "blade_logic")
    public static void bladeCombosAndAim(GameTestHelper helper) {
        int state = Combo.START;
        for (SwordStrike expected : new SwordStrike[] {SwordStrike.SLASH, SwordStrike.CROSS, SwordStrike.LANCE}) {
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

    // --- Realm Collapse. Each has its own batch: it reaches further still. -----

    @GameTest(template = EMPTY, batch = "realm_logic")
    public static void realmCombos(GameTestHelper helper) {
        var tap = RealmCombo.Press.TAP;
        var hold = RealmCombo.Press.HOLD;
        java.util.Set<RealmMove> reached = java.util.EnumSet.noneOf(RealmMove.class);
        for (var presses : new RealmCombo.Press[][] {{tap, tap, tap}, {tap, tap, hold}, {tap, hold}, {hold, tap},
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
        // Test areas are walled: everything has to stay inside nine by nine.
        Mob husk = tough(helper, new BlockPos(4, 1, 7));
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        Realms.use(player);
        Realms.press(player, Realms.Button.DUAL_ASCENSION);
        helper.assertTrue(Realms.form(player) == Realms.ASCENDED, "ascended");
        helper.assertTrue(SpellKits.isProtected(player), "untouchable while it happens");
        helper.runAfterDelay(Realms.ASCENSION_CAST + 2, () -> {
            float mana = Mana.get(player).mana(), health = husk.getHealth();
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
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

    // --- Cataclysm ------------------------------------------------------------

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

    private static ServerPlayer seamed(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.stack("twin_astrolabe").copy());
        player.getAttribute(Crits.CHANCE).setBaseValue(0);
        return player;
    }

    private static ServerPlayer starcaller(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.stack("starfall_staff").copy());
        player.getAttribute(Crits.CHANCE).setBaseValue(0);
        return player;
    }

    /** A husk with enough health to take whatever is thrown at it and show how much that was. */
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

    /** A survival-mode server player (the vanilla mock is always creative), facing +Z. */
    private static ServerPlayer player(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-player"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(new Vec3(4.5, 1, 1.5));
        player.moveTo(pos.x, pos.y, pos.z, 0, 0);
        return player;
    }

    private static void near(GameTestHelper helper, float actual, float expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < 0.01F, what + ": expected " + expected + ", got " + actual);
    }

    private static void done(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private AtheriumGameTests() {}
}
