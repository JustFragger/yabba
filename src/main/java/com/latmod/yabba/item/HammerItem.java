package com.latmod.yabba.item;

import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelShape;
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
 * Changes the shape of barrels. Using it anywhere else opens the shape selection.
 *
 * @author LatvianModder
 */
public class HammerItem extends Item
{
	public HammerItem(Properties properties)
	{
		super(properties.stacksTo(1).component(YabbaRegistry.SHAPE, BarrelShape.BARREL));
	}

	public static BarrelShape getShape(ItemStack stack)
	{
		return stack.getOrDefault(YabbaRegistry.SHAPE, BarrelShape.BARREL);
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
			YabbaClient.openShapeScreen();
		}

		return InteractionResultHolder.success(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(Component.translatable("lang.yabba.model", getShape(stack).getDisplayName().copy().withStyle(ChatFormatting.YELLOW)));
		tooltip.add(Component.translatable("item.yabba.hammer.select").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.translatable("item.yabba.hammer.apply").withStyle(ChatFormatting.GRAY));
	}
}
