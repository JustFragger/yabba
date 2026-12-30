package com.latmod.yabba.item;

import com.latmod.yabba.YabbaRegistry;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * @author LatvianModder
 */
public class AntibarrelItem extends BlockItem
{
	public AntibarrelItem(Block block, Properties properties)
	{
		super(block, properties.stacksTo(16));
	}

	@Override
	public int getMaxStackSize(ItemStack stack)
	{
		return stack.has(YabbaRegistry.ANTIBARREL_CONTENTS) ? 1 : super.getMaxStackSize(stack);
	}

	@Override
	public boolean canFitInsideContainerItems(ItemStack stack)
	{
		return !stack.has(YabbaRegistry.ANTIBARREL_CONTENTS);
	}
}
