package com.latmod.yabba;

import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.BarrelUpgrades;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * Puts picked up items into carried barrels that have the pickup upgrade and already hold that item.
 */
final class PickupHandler
{
	private PickupHandler()
	{
	}

	static void onItemPickup(ItemEntityPickupEvent.Pre event)
	{
		Player player = event.getPlayer();
		ItemEntity entity = event.getItemEntity();

		// The event is also fired while the player isn't allowed to pick up the item yet
		if (event.canPickup().isFalse() || entity.hasPickUpDelay() || entity.getTarget() != null && !entity.getTarget().equals(player.getUUID()))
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
			event.setCanPickup(TriState.FALSE);
			EventHooks.fireItemPickupPost(entity, player, original);
			entity.discard();
		}
	}

	/**
	 * @return how many items were taken. The stack itself isn't changed.
	 */
	private static int insertIntoBarrel(ItemStack barrelStack, ItemStack stack)
	{
		BarrelContents contents = barrelStack.get(YabbaRegistry.BARREL_CONTENTS);
		BarrelUpgrades upgrades = barrelStack.get(YabbaRegistry.BARREL_UPGRADES);

		if (barrelStack.getCount() != 1 || contents == null || upgrades == null || !ItemStack.isSameItemSameComponents(contents.item(), stack))
		{
			return 0;
		}

		ItemBarrelBlockEntity barrel = new ItemBarrelBlockEntity(BlockPos.ZERO, YabbaRegistry.ITEM_BARREL.get().defaultBlockState());
		barrel.applyComponentsFromItemStack(barrelStack);

		if (!barrel.hasUpgrade(YabbaRegistry.UPGRADE_PICKUP))
		{
			return 0;
		}

		int taken = stack.getCount() - barrel.insertItem(ItemBarrelBlockEntity.INPUT_SLOT, stack.copy(), false).getCount();

		if (taken > 0)
		{
			barrelStack.set(YabbaRegistry.BARREL_CONTENTS, new BarrelContents(barrel.getStoredItem(), barrel.getCount()));
			barrelStack.set(YabbaRegistry.BARREL_UPGRADES, new BarrelUpgrades(barrel.getUpgrades()));
		}

		return taken;
	}
}
