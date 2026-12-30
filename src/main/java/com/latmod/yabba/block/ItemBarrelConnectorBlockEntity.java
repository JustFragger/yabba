package com.latmod.yabba.block;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.core.BarrelMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Slot 0 only accepts items, each other slot gives out the items of one barrel.
 *
 * @author LatvianModder
 */
public class ItemBarrelConnectorBlockEntity extends BlockEntity implements IItemHandler
{
	private static final int REFRESH_INTERVAL = 20;

	private List<ItemBarrelBlockEntity> barrels = List.of();
	private long nextRefresh = Long.MIN_VALUE;

	public ItemBarrelConnectorBlockEntity(BlockPos pos, BlockState state)
	{
		super(YabbaRegistry.ITEM_BARREL_CONNECTOR_ENTITY.get(), pos, state);
	}

	/**
	 * The connected barrels, locked ones first and then the closest. New barrels are noticed after a second at most,
	 * removed ones immediately.
	 */
	public List<ItemBarrelBlockEntity> getBarrels()
	{
		if (level == null || level.isClientSide)
		{
			return List.of();
		}

		if (level.getGameTime() >= nextRefresh)
		{
			refresh();
		}

		for (ItemBarrelBlockEntity barrel : barrels)
		{
			// Also the case for barrels in unloaded chunks
			if (barrel.isRemoved())
			{
				refresh();
				break;
			}
		}

		return barrels;
	}

	public void refresh()
	{
		nextRefresh = level.getGameTime() + REFRESH_INTERVAL;
		List<ItemBarrelBlockEntity> found = new ArrayList<>();
		Set<BlockPos> visited = new HashSet<>();
		Deque<BlockPos> queue = new ArrayDeque<>();
		visited.add(worldPosition);
		queue.add(worldPosition);

		while (!queue.isEmpty())
		{
			BlockPos pos = queue.remove();

			for (Direction direction : Direction.values())
			{
				BlockPos next = pos.relative(direction);

				if (visited.add(next) && level.isLoaded(next) && level.getBlockEntity(next) instanceof ItemBarrelBlockEntity barrel)
				{
					found.add(barrel);
					queue.add(next);
				}
			}
		}

		found.sort(Comparator.<ItemBarrelBlockEntity, Boolean>comparing(barrel -> !barrel.getSettings().locked()).thenComparing(barrel -> barrel.getBlockPos().distSqr(worldPosition)));
		barrels = List.copyOf(found);
	}

	@Override
	public int getSlots()
	{
		return getBarrels().size() + 1;
	}

	@Override
	public ItemStack getStackInSlot(int slot)
	{
		List<ItemBarrelBlockEntity> list = getBarrels();
		return slot < 1 || slot > list.size() ? ItemStack.EMPTY : list.get(slot - 1).getStackInSlot(ItemBarrelBlockEntity.OUTPUT_SLOT);
	}

	@Override
	public int getSlotLimit(int slot)
	{
		return BarrelMath.MAX_ITEMS;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack)
	{
		return slot == 0 && getBarrels().stream().anyMatch(barrel -> barrel.isItemValid(ItemBarrelBlockEntity.INPUT_SLOT, stack));
	}

	/**
	 * Fills barrels that already hold the item before empty ones. Barrels with a void upgrade only destroy
	 * what doesn't fit in any barrel with that item.
	 */
	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate)
	{
		if (slot != 0 || stack.isEmpty())
		{
			return stack;
		}

		List<ItemBarrelBlockEntity> matching = new ArrayList<>();
		List<ItemBarrelBlockEntity> empty = new ArrayList<>();

		for (ItemBarrelBlockEntity barrel : getBarrels())
		{
			if (barrel.isItemValid(ItemBarrelBlockEntity.INPUT_SLOT, stack))
			{
				(barrel.getStoredItem().isEmpty() ? empty : matching).add(barrel);
			}
		}

		ItemStack rest = insertInto(matching, stack, simulate);

		if (!rest.isEmpty() && matching.stream().anyMatch(barrel -> barrel.hasUpgrade(YabbaRegistry.UPGRADE_VOID)))
		{
			return ItemStack.EMPTY;
		}

		return insertInto(empty, rest, simulate);
	}

	private static ItemStack insertInto(List<ItemBarrelBlockEntity> barrels, ItemStack stack, boolean simulate)
	{
		int left = stack.getCount();

		for (ItemBarrelBlockEntity barrel : barrels)
		{
			int accepted = left <= 0 ? 0 : barrel.getAcceptedAmount(stack.copyWithCount(left));

			if (accepted > 0)
			{
				if (!simulate)
				{
					barrel.insertItem(ItemBarrelBlockEntity.INPUT_SLOT, stack.copyWithCount(accepted), false);
				}

				left -= accepted;
			}
		}

		return left == stack.getCount() ? stack : stack.copyWithCount(left);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate)
	{
		List<ItemBarrelBlockEntity> list = getBarrels();
		return slot < 1 || slot > list.size() ? ItemStack.EMPTY : list.get(slot - 1).extractItem(ItemBarrelBlockEntity.OUTPUT_SLOT, amount, simulate);
	}
}
