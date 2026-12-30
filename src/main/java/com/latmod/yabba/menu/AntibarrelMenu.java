package com.latmod.yabba.menu;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.AntibarrelBlockEntity;
import com.latmod.yabba.block.AntibarrelContents;
import com.latmod.yabba.block.AntibarrelStorage;
import com.latmod.yabba.net.AntibarrelUpdatePayload;
import it.unimi.dsi.fastutil.objects.Object2IntOpenCustomHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Only the player inventory uses real slots. The stored items are sent separately because there can be thousands,
 * and only the server moves them.
 *
 * @author LatvianModder
 */
public class AntibarrelMenu extends AbstractContainerMenu
{
	public static final int ROWS = 5;
	private static final int INVENTORY_TOP = 31 + ROWS * 18;
	private static final int UPDATE_SIZE = 256;
	private static final double EXTRA_REACH = 4D;

	private final Player player;
	@Nullable
	private final AntibarrelBlockEntity antibarrel;
	private final AntibarrelStorage storage;

	/** What the client knows about */
	private final Object2IntOpenCustomHashMap<ItemStack> sent = new Object2IntOpenCustomHashMap<>(ItemStackLinkedSet.TYPE_AND_TAG);
	private int sentChanges;

	/**
	 * Used by the client.
	 */
	public AntibarrelMenu(int id, Inventory inventory)
	{
		this(id, inventory, null);
	}

	public AntibarrelMenu(int id, Inventory inventory, @Nullable AntibarrelBlockEntity antibarrel)
	{
		super(YabbaRegistry.ANTIBARREL_MENU.get(), id);
		this.antibarrel = antibarrel;
		player = inventory.player;
		storage = antibarrel == null ? new AntibarrelStorage(() -> {}) : antibarrel.getStorage();
		sentChanges = storage.getChanges() - 1;

		for (int row = 0; row < 3; row++)
		{
			for (int column = 0; column < 9; column++)
			{
				addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, INVENTORY_TOP + row * 18));
			}
		}

		for (int column = 0; column < 9; column++)
		{
			addSlot(new Slot(inventory, column, 8 + column * 18, INVENTORY_TOP + 58));
		}
	}

	public AntibarrelStorage getStorage()
	{
		return storage;
	}

	@Override
	public boolean stillValid(Player player)
	{
		return antibarrel == null || !antibarrel.isRemoved() && player.canInteractWithBlock(antibarrel.getBlockPos(), EXTRA_REACH);
	}

	/**
	 * Shift-clicking the inventory stores the item.
	 */
	@Override
	public ItemStack quickMoveStack(Player player, int index)
	{
		if (antibarrel != null)
		{
			Slot slot = slots.get(index);
			ItemStack stack = slot.getItem();
			ItemStack rest = storage.insertItem(0, stack, false);

			if (rest.getCount() != stack.getCount())
			{
				slot.setByPlayer(rest);
			}
		}

		return ItemStack.EMPTY;
	}

	/**
	 * Called on the server when the player clicks on the stored items.
	 *
	 * @param item the clicked item, or empty to store the carried one
	 */
	public void click(ItemStack item, boolean toInventory)
	{
		ItemStack carried = getCarried();

		if (item.isEmpty())
		{
			setCarried(storage.insertItem(0, carried, false));
		}
		else if (carried.isEmpty())
		{
			if (!toInventory)
			{
				setCarried(storage.extract(item, false));
			}
			else if (player.getInventory().getFreeSlot() != -1)
			{
				player.getInventory().add(storage.extract(item, false));
			}
		}
	}

	@Override
	public void broadcastChanges()
	{
		super.broadcastChanges();

		if (player instanceof ServerPlayer serverPlayer && sentChanges != storage.getChanges())
		{
			sentChanges = storage.getChanges();
			List<AntibarrelContents.Entry> changed = collectChanges();

			for (int i = 0; i < changed.size(); i += UPDATE_SIZE)
			{
				PacketDistributor.sendToPlayer(serverPlayer, new AntibarrelUpdatePayload(containerId, changed.subList(i, Math.min(i + UPDATE_SIZE, changed.size()))));
			}
		}
	}

	/**
	 * What changed since the last call. The count is 0 for items that are gone.
	 */
	public List<AntibarrelContents.Entry> collectChanges()
	{
		List<AntibarrelContents.Entry> changed = new ArrayList<>();

		for (AntibarrelContents.Entry entry : storage.getContents().entries())
		{
			if (sent.put(entry.item(), entry.count()) != entry.count())
			{
				changed.add(entry);
			}
		}

		sent.keySet().removeIf(item -> {
			if (storage.getCount(item) > 0)
			{
				return false;
			}

			changed.add(new AntibarrelContents.Entry(item, 0));
			return true;
		});

		return changed;
	}
}
