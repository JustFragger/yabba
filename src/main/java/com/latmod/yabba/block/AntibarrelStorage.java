package com.latmod.yabba.block;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.YabbaRegistry;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Counts non-stackable items by type. Slot 0 only accepts items, each other slot is one type.
 *
 * @author LatvianModder
 */
public class AntibarrelStorage implements IItemHandler
{
	private static class Stored
	{
		private final ItemStack item;
		private int count;

		private Stored(ItemStack item)
		{
			this.item = item;
		}
	}

	private final Runnable onChange;
	private final Map<ItemStack, Stored> byItem = new Object2ObjectOpenCustomHashMap<>(ItemStackLinkedSet.TYPE_AND_TAG);
	private final List<Stored> slots = new ArrayList<>();
	private int changes = 0;

	public AntibarrelStorage(Runnable onChange)
	{
		this.onChange = onChange;
	}

	public static boolean isAccepted(ItemStack stack)
	{
		if (stack.isEmpty() || stack.getMaxStackSize() != 1 || stack.has(YabbaRegistry.ANTIBARREL_CONTENTS))
		{
			return false;
		}

		// Filled shulker boxes are rejected because nesting them would let the saved data grow without limit
		return stack.canFitInsideContainerItems() || !stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().hasNext();
	}

	/**
	 * Different after each change.
	 */
	public int getChanges()
	{
		return changes;
	}

	public int getTypes()
	{
		return slots.size();
	}

	public int getCount(ItemStack item)
	{
		Stored stored = byItem.get(item);
		return stored == null ? 0 : stored.count;
	}

	public AntibarrelContents getContents()
	{
		return new AntibarrelContents(slots.stream().map(stored -> new AntibarrelContents.Entry(stored.item, stored.count)).toList());
	}

	public void setContents(AntibarrelContents contents)
	{
		byItem.clear();
		slots.clear();
		contents.entries().forEach(entry -> setCount(entry.item(), entry.count()));
	}

	public void setCount(ItemStack item, int count)
	{
		Stored stored = byItem.get(item);

		if (count > 0)
		{
			if (stored == null)
			{
				stored = new Stored(item.copyWithCount(1));
				byItem.put(stored.item, stored);
				slots.add(stored);
			}

			stored.count = count;
		}
		else if (stored != null)
		{
			byItem.remove(stored.item);
			slots.remove(stored);
		}

		changes++;
		onChange.run();
	}

	@Override
	public int getSlots()
	{
		return slots.size() + 1;
	}

	@Override
	public ItemStack getStackInSlot(int slot)
	{
		if (slot < 1 || slot > slots.size())
		{
			return ItemStack.EMPTY;
		}

		Stored stored = slots.get(slot - 1);
		return stored.item.copyWithCount(stored.count);
	}

	@Override
	public int getSlotLimit(int slot)
	{
		return YabbaConfig.ANTIBARREL_ITEMS_PER_TYPE.get();
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack)
	{
		return slot == 0 && isAccepted(stack);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
	{
		if (!isItemValid(slot, stack))
		{
			return stack;
		}

		int count = getCount(stack);

		if (count == 0 && slots.size() >= YabbaConfig.ANTIBARREL_CAPACITY.get())
		{
			return stack;
		}

		// The count can be above the limit if that was lowered in the config
		int inserted = Math.min(YabbaConfig.ANTIBARREL_ITEMS_PER_TYPE.get() - count, stack.getCount());

		if (inserted <= 0)
		{
			return stack;
		}

		if (!simulate)
		{
			setCount(stack, count + inserted);
		}

		return stack.copyWithCount(stack.getCount() - inserted);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate)
	{
		if (slot < 1 || slot > slots.size() || amount <= 0)
		{
			return ItemStack.EMPTY;
		}

		return extract(slots.get(slot - 1).item, simulate);
	}

	/**
	 * Takes out a single item, because none of them stack.
	 */
	public ItemStack extract(ItemStack item, boolean simulate)
	{
		Stored stored = byItem.get(item);

		if (stored == null)
		{
			return ItemStack.EMPTY;
		}

		ItemStack stack = stored.item.copy();

		if (!simulate)
		{
			setCount(stored.item, stored.count - 1);
		}

		return stack;
	}
}
