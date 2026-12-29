package com.latmod.yabba.item;

import com.latmod.yabba.YabbaConfig;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * @author LatvianModder
 */
public class CreativeUpgradeItem extends UpgradeItem
{
	public CreativeUpgradeItem(Properties properties)
	{
		super(properties);
	}

	@Nullable
	@Override
	public Component getInstallError(ItemBarrelBlockEntity barrel, Player player)
	{
		if (barrel.getStoredItem().isEmpty())
		{
			return Component.translatable("yabba.upgrade.error.empty");
		}
		else if (!player.isCreative() && YabbaConfig.isCreativeBlacklisted(barrel.getStoredItem()))
		{
			return Component.translatable("yabba.upgrade.error.blacklisted");
		}

		return null;
	}
}
