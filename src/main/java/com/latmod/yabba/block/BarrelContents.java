package com.latmod.yabba.block;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * What a barrel holds while it is an item. It uses the same data as the placed barrel, which the game copies when the block is placed.
 *
 * @param item  the stored item with a stack size of 1. Must not be modified.
 * @param count 0 if the barrel is empty but locked to the item
 */
public record BarrelContents(ItemStack item, int count)
{
	static final String ITEM_KEY = "Item";
	static final String COUNT_KEY = "Count";

	public static boolean isIn(ItemStack barrel)
	{
		CompoundTag tag = BlockItem.getBlockEntityData(barrel);
		return tag != null && tag.contains(ITEM_KEY);
	}

	/**
	 * @return null if the barrel is empty
	 */
	@Nullable
	public static BarrelContents of(ItemStack barrel)
	{
		if (!isIn(barrel))
		{
			return null;
		}

		CompoundTag tag = BlockItem.getBlockEntityData(barrel);
		ItemStack item = ItemStack.of(tag.getCompound(ITEM_KEY));
		return item.isEmpty() ? null : new BarrelContents(item, tag.getInt(COUNT_KEY));
	}

	public void applyToItem(ItemStack barrel)
	{
		save(barrel.getOrCreateTagElement(BlockItem.BLOCK_ENTITY_TAG));
	}

	void save(CompoundTag tag)
	{
		tag.put(ITEM_KEY, item.save(new CompoundTag()));
		tag.putInt(COUNT_KEY, count);
	}

	// ItemStack has no equals()

	@Override
	public boolean equals(Object o)
	{
		return o instanceof BarrelContents c && count == c.count && ItemStack.isSameItemSameTags(item, c.item);
	}

	@Override
	public int hashCode()
	{
		return 31 * item.getItem().hashCode() + count;
	}
}
