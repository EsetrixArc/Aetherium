package dev.amberkoukuro.mc.atherium.neo1_21_1.block;

import dev.amberkoukuro.mc.atherium.neo1_21_1.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class PedestalEntity extends BlockEntity {
    private ItemStack item = ItemStack.EMPTY;
    private BlockPos channel;
    private long channelStart;
    private int channelLength;

    public PedestalEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PEDESTAL_ENTITY.get(), pos, state);
    }

    public ItemStack item() {
        return item;
    }

    public void setItem(ItemStack stack) {
        item = stack;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public void channel(BlockPos focus, long start, int length) {
        channel = focus;
        channelStart = start;
        channelLength = length;
        setItem(item);
    }

    public void release() {
        if (channel != null) {
            channel = null;
            setItem(item);
        }
    }

    public BlockPos channel() {
        return channel;
    }

    public long channelStart() {
        return channelStart;
    }

    public int channelLength() {
        return channelLength;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        if (!item.isEmpty()) {
            tag.put("item", item.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        item = ItemStack.parseOptional(registries, tag.getCompound("item"));
        channel = tag.contains("focus") ? BlockPos.of(tag.getLong("focus")) : null;
        channelStart = tag.getLong("start");
        channelLength = tag.getInt("length");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putBoolean("sync", true);
        if (channel != null) {
            tag.putLong("focus", channel.asLong());
            tag.putLong("start", channelStart);
            tag.putInt("length", channelLength);
        }
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
