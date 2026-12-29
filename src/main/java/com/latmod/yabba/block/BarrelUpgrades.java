package com.latmod.yabba.block;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * @param stacks the installed upgrades, each with a stack size of 1. Must not be modified.
 */
public record BarrelUpgrades(List<ItemStack> stacks)
{
	public static final int MAX_UPGRADES = 8;

	public static final Codec<BarrelUpgrades> CODEC = ItemStack.SINGLE_ITEM_CODEC.listOf(1, MAX_UPGRADES).xmap(BarrelUpgrades::new, BarrelUpgrades::stacks);
	public static final StreamCodec<RegistryFriendlyByteBuf, BarrelUpgrades> STREAM_CODEC = ItemStack.LIST_STREAM_CODEC.map(BarrelUpgrades::new, BarrelUpgrades::stacks);

	public BarrelUpgrades
	{
		stacks = List.copyOf(stacks);
	}

	// ItemStack has no equals(), but data components need one for barrels to stack and sync correctly

	@Override
	public boolean equals(Object o)
	{
		return o instanceof BarrelUpgrades u && ItemStack.listMatches(stacks, u.stacks);
	}

	@Override
	public int hashCode()
	{
		return ItemStack.hashStackList(stacks);
	}
}
