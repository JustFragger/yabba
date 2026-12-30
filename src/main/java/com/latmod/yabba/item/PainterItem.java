package com.latmod.yabba.item;

import com.latmod.yabba.block.BarrelSkin;
import com.latmod.yabba.client.YabbaClient;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Changes the skin of barrels. Using it anywhere else opens the skin selection.
 *
 * @author LatvianModder
 */
public class PainterItem extends Item
{
	public PainterItem(Properties properties)
	{
		super(properties.stacksTo(1));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);

		if (hand != InteractionHand.MAIN_HAND)
		{
			return InteractionResultHolder.pass(stack);
		}

		if (level.isClientSide)
		{
			YabbaClient.openSkinScreen();
		}

		return InteractionResultHolder.success(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(Component.translatable("lang.yabba.skin", BarrelSkin.getDisplayName(BarrelSkin.ofItem(stack)).copy().withStyle(ChatFormatting.YELLOW)));
		tooltip.add(Component.translatable("item.yabba.painter.select").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.yabba.painter.apply").withStyle(ChatFormatting.GRAY));
	}
}
