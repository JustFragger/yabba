package com.latmod.yabba.block;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.util.List;

/**
 * What an Antibarrel holds while it is saved or an item.
 */
public record AntibarrelContents(List<Entry> entries)
{
	private static final Logger LOGGER = LogUtils.getLogger();

	public static final AntibarrelContents EMPTY = new AntibarrelContents(List.of());

	/** Items that can't be loaded, for example because their mod was removed, are skipped instead of losing everything. */
	public static final Codec<AntibarrelContents> CODEC = Entry.CODEC.listOf()
			.promotePartial(error -> LOGGER.error("Skipped items in an Antibarrel: {}", error))
			.xmap(AntibarrelContents::new, AntibarrelContents::entries);

	public static final StreamCodec<RegistryFriendlyByteBuf, AntibarrelContents> STREAM_CODEC = Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(AntibarrelContents::new, AntibarrelContents::entries);

	public AntibarrelContents
	{
		entries = List.copyOf(entries);
	}

	public long getItemCount()
	{
		return entries.stream().mapToLong(Entry::count).sum();
	}

	/**
	 * @param item has a stack size of 1. Must not be modified.
	 */
	public record Entry(ItemStack item, int count)
	{
		public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
				ItemStack.SINGLE_ITEM_CODEC.fieldOf("item").forGetter(Entry::item),
				Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("count", 1).forGetter(Entry::count)
		).apply(instance, Entry::new));

		public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
				ItemStack.STREAM_CODEC, Entry::item,
				ByteBufCodecs.VAR_INT, Entry::count,
				Entry::new
		);

		// ItemStack has no equals()

		@Override
		public boolean equals(Object o)
		{
			return o instanceof Entry e && count == e.count && ItemStack.isSameItemSameComponents(item, e.item);
		}

		@Override
		public int hashCode()
		{
			return 31 * ItemStack.hashItemAndComponents(item) + count;
		}
	}
}
