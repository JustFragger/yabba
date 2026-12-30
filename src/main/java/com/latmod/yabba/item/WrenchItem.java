package com.latmod.yabba.item;

import com.latmod.yabba.block.DecorativeBlock;
import com.latmod.yabba.block.SkinnedBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Turns barrels and decorative blocks. Sneaking removes decorative blocks.
 *
 * @author LatvianModder
 */
public class WrenchItem extends Item
{
	public WrenchItem(Properties properties)
	{
		super(properties.stacksTo(1));
	}

	/**
	 * Called before the block is used, otherwise barrels would store the wrench.
	 */
	@Override
	public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context)
	{
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		Player player = context.getPlayer();

		if (player == null || !(state.getBlock() instanceof SkinnedBlock) || !player.mayUseItemAt(pos, context.getClickedFace(), stack))
		{
			return InteractionResult.PASS;
		}

		if (!player.isShiftKeyDown())
		{
			if (!level.isClientSide)
			{
				level.setBlockAndUpdate(pos, state.rotate(level, pos, Rotation.CLOCKWISE_90));
			}

			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		else if (state.getBlock() instanceof DecorativeBlock)
		{
			if (!level.isClientSide)
			{
				level.destroyBlock(pos, !player.isCreative(), player);
			}

			return InteractionResult.sidedSuccess(level.isClientSide);
		}

		return InteractionResult.PASS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(Component.translatable("item.yabba.wrench.rotate").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.yabba.wrench.remove").withStyle(ChatFormatting.GRAY));
	}
}
