package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.entity.MotherFight;
import dev.amberkoukuro.mc.atherium.neo1_21_1.progression.Inquiry;
import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BroodNestBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 11, 14);

    public BroodNestBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        boolean cure = stack.is(Items.BONE_MEAL) || stack.is(ModBlocks.get("aether_bloom").asItem())
                || stack.is(Items.GLOWSTONE_DUST);
        boolean burn = stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE);
        if (!cure && !burn) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer by) {
            server.sendParticles(cure ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.FLAME, pos.getX() + 0.5,
                    pos.getY() + 0.4, pos.getZ() + 0.5, 30, 0.35, 0.35, 0.35, 0.02);
            server.playSound(null, pos, cure ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.FIRECHARGE_USE,
                    SoundSource.BLOCKS, 1, 1);
            if (stack.is(Items.FLINT_AND_STEEL)) {
                stack.hurtAndBreak(1, by, LivingEntity.getSlotForHand(hand));
            } else {
                stack.consume(1, player);
            }
            if (!cure || !MotherFight.cured(by, pos)) {
                Inquiry.nestGone(by);
            }
            level.removeBlock(pos, false);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    public static class Anchor extends Block {
        private static final VoxelShape POST = Block.box(4, 0, 4, 12, 15, 12);

        public Anchor(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return POST;
        }
    }
}
