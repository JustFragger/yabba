package com.latmod.yabba.test;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.List;
import java.util.Objects;

final class TestUtil
{
	private TestUtil()
	{
	}

	static void assertValueEqual(GameTestHelper helper, Object actual, Object expected, String name)
	{
		helper.assertTrue(Objects.equals(actual, expected), "Expected " + name + " to be " + expected + ", but was " + actual);
	}

	static ItemStack craft(GameTestHelper helper, int width, List<ItemStack> grid)
	{
		AbstractContainerMenu menu = new AbstractContainerMenu(null, -1)
		{
			@Override
			public ItemStack quickMoveStack(Player player, int index)
			{
				return ItemStack.EMPTY;
			}

			@Override
			public boolean stillValid(Player player)
			{
				return false;
			}
		};

		CraftingContainer input = new TransientCraftingContainer(menu, width, grid.size() / width);

		for (int i = 0; i < grid.size(); i++)
		{
			input.setItem(i, grid.get(i));
		}

		return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
	}
}
