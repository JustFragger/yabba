package com.latmod.yabba.item;

import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.core.Tier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * @author LatvianModder
 */
public class TierUpgradeItem extends UpgradeItem
{
	public final Tier tier;

	public TierUpgradeItem(Tier tier, Properties properties)
	{
		super(properties);
		this.tier = tier;
	}

	@Nullable
	@Override
	public Component getInstallError(ItemBarrelBlockEntity barrel, Player player)
	{
		Tier current = barrel.getTier();

		if (tier.canUpgradeFrom(current))
		{
			return null;
		}
		else if (current.compareTo(tier) >= 0)
		{
			return Component.translatable("yabba.upgrade.error.higher_tier");
		}

		return Component.translatable("yabba.upgrade.error.missing_tier", Component.translatable(Tier.values()[tier.ordinal() - 1].getLangKey()));
	}
}
