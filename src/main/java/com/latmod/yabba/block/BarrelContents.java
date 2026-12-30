package com.latmod.yabba.block;

import com.latmod.yabba.core.BarrelMath;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * @param item  the stored item with a stack size of 1. Must not be modified.
 * @param count 0 if the barrel is empty but locked to the item
 */
public record BarrelContents(ItemStack item, int count)
{
	public static final Codec<BarrelContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			ItemStack.SINGLE_ITEM_CODEC.fieldOf("item").forGetter(BarrelContents::item),
			Codec.intRange(0, BarrelMath.MAX_ITEMS).fieldOf("count").forGetter(BarrelContents::count)
	).apply(instance, BarrelContents::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, BarrelContents> STREAM_CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, BarrelContents::item,
			ByteBufCodecs.VAR_INT, BarrelContents::count,
			BarrelContents::new
	);

	// ItemStack has no equals(), but data components need one for barrels to stack and sync correctly

	@Override
	public boolean equals(Object o)
	{
		return o instanceof BarrelContents c && count == c.count && ItemStack.isSameItemSameComponents(item, c.item);
	}

	@Override
	public int hashCode()
	{
		return 31 * ItemStack.hashItemAndComponents(item) + count;
	}
}
