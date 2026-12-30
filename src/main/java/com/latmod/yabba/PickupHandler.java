package com.latmod.yabba;

import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.BarrelUpgrades;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.Event;

/**
 * Puts picked up items into carried barrels that have the pickup upgrade and already hold that item.
 */
final class PickupHandler
{
	private PickupHandler()
	{
	}

	static void onItemPickup(EntityItemPickupEvent event)
	{
		Player player = event.getEntity();
		ItemEntity entity = event.getItem();

		// The event is also fired for players who aren't allowed to pick up the item
		if (event.getResult() == Event.Result.DENY || entity.hasPickUpDelay() || entity.target != null && !entity.target.equals(player.getUUID()))
		{
			return;
		}

		// The game holds on to this instance and adds it to the inventory after the event.
		// It has to be shrunk in place, replacing it with entity.setItem() would duplicate the items.
		ItemStack stack = entity.getItem();

		if (stack.isEmpty())
		{
			return;
		}

		ItemStack original = stack.copy();

		for (int i = 0; i < player.getInventory().getContainerSize() && !stack.isEmpty(); i++)
		{
			stack.shrink(insertIntoBarrel(player.getInventory().getItem(i), stack));
		}

		int taken = original.getCount() - stack.getCount();

		if (taken <= 0)
		{
			return;
		}

		player.getInventory().setChanged();
		player.take(entity, taken);
		player.awardStat(Stats.ITEM_PICKED_UP.get(original.getItem()), taken);

		if (stack.isEmpty())
		{
			event.setCanceled(true);
			ForgeEventFactory.firePlayerItemPickupEvent(player, entity, original);
			entity.discard();
		}
	}

	/**
	 * @return how many items were taken. The stack itself isn't changed.
	 */
	private static int insertIntoBarrel(ItemStack barrelStack, ItemStack stack)
	{
		// Checked first because this runs for every carried item
		if (barrelStack.getCount() != 1 || !barrelStack.is(YabbaRegistry.ITEM_BARREL_ITEM.get()))
		{
			return 0;
		}

		BarrelContents contents = BarrelContents.of(barrelStack);

		if (contents == null || !ItemStack.isSameItemSameTags(contents.item(), stack))
		{
			return 0;
		}

		ItemBarrelBlockEntity barrel = new ItemBarrelBlockEntity(BlockPos.ZERO, YabbaRegistry.ITEM_BARREL.get().defaultBlockState());
		barrel.load(BlockItem.getBlockEntityData(barrelStack));

		if (!barrel.hasUpgrade(YabbaRegistry.UPGRADE_PICKUP.get()))
		{
			return 0;
		}

		int taken = stack.getCount() - barrel.insertItem(ItemBarrelBlockEntity.INPUT_SLOT, stack.copy(), false).getCount();

		if (taken > 0)
		{
			new BarrelContents(barrel.getStoredItem(), barrel.getCount()).applyToItem(barrelStack);
			new BarrelUpgrades(barrel.getUpgrades()).applyToItem(barrelStack);
		}

		return taken;
	}
}
