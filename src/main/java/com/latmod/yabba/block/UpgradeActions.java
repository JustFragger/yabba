package com.latmod.yabba.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;

/**
 * What the hopper and smelting upgrades do each time their timer runs out.
 */
final class UpgradeActions
{
	private UpgradeActions()
	{
	}

	static void moveItems(ItemBarrelBlockEntity barrel, Level level)
	{
		BlockPos pos = barrel.getBlockPos();
		int amount = barrel.getTier().getHopperSpeed();
		BarrelSettings settings = barrel.getSettings();
		IItemHandler below = settings.hopperDown() ? getItemHandler(level, pos.below(), Direction.UP) : null;

		if (below != null)
		{
			push(barrel, below, amount);
		}

		IItemHandler above = settings.hopperUp() ? getItemHandler(level, pos.above(), Direction.DOWN) : null;

		if (above != null)
		{
			pull(barrel, above, level, amount);
		}

		if (settings.hopperCollect())
		{
			collect(barrel, level);
		}
	}

	@Nullable
	private static IItemHandler getItemHandler(Level level, BlockPos pos, Direction side)
	{
		BlockEntity entity = level.getBlockEntity(pos);
		return entity == null ? null : entity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
	}

	/**
	 * Takes the items lying on top of the barrel. A void upgrade also destroys the ones that don't fit.
	 */
	private static void collect(ItemBarrelBlockEntity barrel, Level level)
	{
		for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(barrel.getBlockPos().above()), ItemEntity::isAlive))
		{
			ItemStack stack = entity.getItem();
			ItemStack rest = barrel.insertItem(ItemBarrelBlockEntity.INPUT_SLOT, stack.copy(), false);

			if (rest.isEmpty())
			{
				entity.discard();
			}
			else if (rest.getCount() != stack.getCount())
			{
				entity.setItem(rest);
			}
		}
	}

	private static void push(ItemBarrelBlockEntity barrel, IItemHandler target, int amount)
	{
		while (amount > 0)
		{
			ItemStack offered = barrel.extractItem(ItemBarrelBlockEntity.OUTPUT_SLOT, amount, true);
			int offeredCount = offered.getCount();
			int moved = offeredCount - ItemHandlerHelper.insertItemStacked(target, offered, false).getCount();

			if (moved <= 0)
			{
				return;
			}

			barrel.extractItem(ItemBarrelBlockEntity.OUTPUT_SLOT, moved, false);
			amount -= moved;
		}
	}

	private static void pull(ItemBarrelBlockEntity barrel, IItemHandler source, Level level, int amount)
	{
		for (int slot = 0; slot < source.getSlots(); slot++)
		{
			while (amount > 0)
			{
				// Only takes what fits, so that a void upgrade doesn't drain and destroy the source
				int accepted = barrel.getAcceptedAmount(source.extractItem(slot, amount, true));

				if (accepted <= 0)
				{
					break;
				}

				ItemStack taken = source.extractItem(slot, accepted, false);

				if (taken.isEmpty())
				{
					break;
				}

				amount -= taken.getCount();
				ItemStack rest = barrel.insertItem(ItemBarrelBlockEntity.INPUT_SLOT, taken, false);

				if (!rest.isEmpty())
				{
					// Only happens if the source gave something else than it promised
					Block.popResource(level, barrel.getBlockPos(), rest);
				}
			}
		}
	}

	static void smelt(ItemBarrelBlockEntity barrel, Level level)
	{
		ItemStack input = barrel.extractItem(ItemBarrelBlockEntity.OUTPUT_SLOT, 1, true);

		if (input.isEmpty())
		{
			return;
		}

		SimpleContainer container = new SimpleContainer(input);
		ItemStack result = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, container, level)
				.map(recipe -> recipe.assemble(container, level.registryAccess()))
				.orElse(ItemStack.EMPTY);

		if (result.isEmpty())
		{
			return;
		}

		barrel.extractItem(ItemBarrelBlockEntity.OUTPUT_SLOT, 1, false);

		Direction front = barrel.getBlockState().getValue(ItemBarrelBlock.FACING);
		BlockPos pos = barrel.getBlockPos();
		double x = pos.getX() + 0.5D + front.getStepX() * 0.63D;
		double y = pos.getY() + 0.8D;
		double z = pos.getZ() + 0.5D + front.getStepZ() * 0.63D;
		ItemEntity entity = new ItemEntity(level, x, y, z, result.copy(), front.getStepX() * 0.1D, 0D, front.getStepZ() * 0.1D);
		entity.setPickUpDelay(3);
		level.addFreshEntity(entity);
	}
}
