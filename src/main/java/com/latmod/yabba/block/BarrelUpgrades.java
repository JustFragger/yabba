package com.latmod.yabba.block;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The upgrades of a barrel while it is an item.
 *
 * @param stacks the installed upgrades, each with a stack size of 1. Must not be modified.
 */
public record BarrelUpgrades(List<ItemStack> stacks)
{
	public static final int MAX_UPGRADES = 8;
	static final String KEY = "Upgrades";

	public BarrelUpgrades
	{
		stacks = List.copyOf(stacks);
	}

	public static BarrelUpgrades of(ItemStack barrel)
	{
		return load(BlockItem.getBlockEntityData(barrel));
	}

	static BarrelUpgrades load(@Nullable CompoundTag tag)
	{
		List<ItemStack> list = new ArrayList<>();

		if (tag != null)
		{
			for (Tag upgrade : tag.getList(KEY, Tag.TAG_COMPOUND))
			{
				ItemStack stack = ItemStack.of((CompoundTag) upgrade);

				// Skips upgrades that no longer exist
				if (!stack.isEmpty())
				{
					list.add(stack);
				}
			}
		}

		return new BarrelUpgrades(list);
	}

	public void applyToItem(ItemStack barrel)
	{
		save(barrel.getOrCreateTagElement(BlockItem.BLOCK_ENTITY_TAG));
	}

	void save(CompoundTag tag)
	{
		ListTag list = new ListTag();
		stacks.forEach(stack -> list.add(stack.save(new CompoundTag())));
		tag.put(KEY, list);
	}

	// ItemStack has no equals()

	@Override
	public boolean equals(Object o)
	{
		if (!(o instanceof BarrelUpgrades u) || stacks.size() != u.stacks.size())
		{
			return false;
		}

		for (int i = 0; i < stacks.size(); i++)
		{
			if (!ItemStack.isSameItemSameTags(stacks.get(i), u.stacks.get(i)))
			{
				return false;
			}
		}

		return true;
	}

	@Override
	public int hashCode()
	{
		return stacks.stream().mapToInt(stack -> stack.getItem().hashCode()).sum();
	}
}
