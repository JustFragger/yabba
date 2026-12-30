package com.latmod.yabba.item;

import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * @author LatvianModder
 */
public class UpgradeItem extends Item
{
	public UpgradeItem(Properties properties)
	{
		super(properties);
	}

	/**
	 * @return why the upgrade can't be installed, or null if it can. Duplicates are already ruled out.
	 */
	@Nullable
	public Component getInstallError(ItemBarrelBlockEntity barrel, Player player)
	{
		return null;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(Component.translatable("item.yabba.upgrade.desc").withStyle(ChatFormatting.GRAY));
	}
}
