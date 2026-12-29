package com.latmod.yabba.block;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.core.BarrelMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Slot 0 only accepts items and always looks empty, slot 1 only gives items out.
 *
 * @author LatvianModder
 */
public class ItemBarrelBlockEntity extends BlockEntity implements IItemHandler
{
	public static final int INPUT_SLOT = 0;
	public static final int OUTPUT_SLOT = 1;

	/** Stack size is always 1, or the stack is empty when nothing is stored. */
	private ItemStack storedItem = ItemStack.EMPTY;
	private int count = 0;
	long lastClick = -1000L;

	public ItemBarrelBlockEntity(BlockPos pos, BlockState state)
	{
		super(YabbaRegistry.ITEM_BARREL_ENTITY.get(), pos, state);
	}

	public ItemStack getStoredItem()
	{
		return storedItem;
	}

	public int getCount()
	{
		return count;
	}

	public int getCapacity(ItemStack stack)
	{
		return BarrelMath.capacity(YabbaConfig.WOOD_MAX_ITEM_STACKS.get(), stack.getMaxStackSize());
	}

	private void setContents(ItemStack item, int newCount)
	{
		if (item.isEmpty() || newCount <= 0)
		{
			storedItem = ItemStack.EMPTY;
			count = 0;
		}
		else
		{
			storedItem = item.copyWithCount(1);
			count = Math.min(newCount, BarrelMath.MAX_ITEMS);
		}
	}

	private void contentsChanged()
	{
		setChanged();

		if (level != null && !level.isClientSide)
		{
			// The game sends this once per tick at most, no matter how often the contents change
			level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries)
	{
		CompoundTag tag = saveCustomOnly(registries);
		tag.putInt("Count", count); // Clients ignore empty tags, so without this they wouldn't notice an emptied barrel
		return tag;
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket()
	{
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.saveAdditional(tag, registries);

		if (count > 0)
		{
			tag.put("Item", storedItem.save(registries));
			tag.putInt("Count", count);
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
	{
		super.loadAdditional(tag, registries);
		setContents(ItemStack.parseOptional(registries, tag.getCompound("Item")), tag.getInt("Count"));
	}

	@Override
	protected void applyImplicitComponents(DataComponentInput input)
	{
		super.applyImplicitComponents(input);
		BarrelContents contents = input.get(YabbaRegistry.BARREL_CONTENTS);

		if (contents != null)
		{
			setContents(contents.item(), contents.count());
		}
	}

	@Override
	protected void collectImplicitComponents(DataComponentMap.Builder builder)
	{
		super.collectImplicitComponents(builder);

		if (count > 0)
		{
			builder.set(YabbaRegistry.BARREL_CONTENTS, new BarrelContents(storedItem, count));
		}
	}

	@Override
	@SuppressWarnings("deprecation")
	public void removeComponentsFromTag(CompoundTag tag)
	{
		super.removeComponentsFromTag(tag);
		tag.remove("Item");
		tag.remove("Count");
	}

	@Override
	public int getSlots()
	{
		return 2;
	}

	@Override
	public ItemStack getStackInSlot(int slot)
	{
		return slot == OUTPUT_SLOT && count > 0 ? storedItem.copyWithCount(count) : ItemStack.EMPTY;
	}

	@Override
	public int getSlotLimit(int slot)
	{
		return BarrelMath.MAX_ITEMS;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack)
	{
		// Filled barrels are rejected because nesting them would let the saved data grow without limit
		return slot == INPUT_SLOT
				&& !stack.isEmpty()
				&& !stack.has(YabbaRegistry.BARREL_CONTENTS)
				&& !YabbaConfig.isInputBlacklisted(stack)
				&& (storedItem.isEmpty() || ItemStack.isSameItemSameComponents(storedItem, stack));
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
	{
		if (!isItemValid(slot, stack))
		{
			return stack;
		}

		int inserted = BarrelMath.insertAmount(count, getCapacity(stack), stack.getCount());

		if (inserted <= 0)
		{
			return stack;
		}

		if (!simulate)
		{
			setContents(stack, count + inserted);
			contentsChanged();
		}

		return stack.copyWithCount(stack.getCount() - inserted);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate)
	{
		int extracted = slot == OUTPUT_SLOT ? BarrelMath.extractAmount(count, amount, storedItem.getMaxStackSize()) : 0;

		if (extracted <= 0)
		{
			return ItemStack.EMPTY;
		}

		ItemStack stack = storedItem.copyWithCount(extracted);

		if (!simulate)
		{
			setContents(storedItem, count - extracted);
			contentsChanged();
		}

		return stack;
	}

	void insertFrom(Inventory inventory, int inventorySlot)
	{
		ItemStack stack = inventory.getItem(inventorySlot);
		ItemStack remainder = insertItem(INPUT_SLOT, stack, false);

		if (remainder.getCount() != stack.getCount())
		{
			inventory.setItem(inventorySlot, remainder);
		}
	}

	void insertAllFrom(Inventory inventory)
	{
		if (storedItem.isEmpty())
		{
			return;
		}

		for (int i = 0; i < inventory.items.size(); i++)
		{
			insertFrom(inventory, i);
		}
	}

	void giveTo(Player player, boolean wholeStack)
	{
		ItemStack stack = extractItem(OUTPUT_SLOT, wholeStack ? storedItem.getMaxStackSize() : 1, false);

		if (!stack.isEmpty())
		{
			ItemHandlerHelper.giveItemToPlayer(player, stack, player.getInventory().selected);
		}
	}
}
