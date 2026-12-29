package com.latmod.yabba.core;

/**
 * @author LatvianModder
 */
public enum Tier
{
	WOOD("wood"),
	IRON("iron"),
	GOLD("gold"),
	DIAMOND("diamond"),
	STAR("star");

	public final String id;

	Tier(String id)
	{
		this.id = id;
	}

	public String getLangKey()
	{
		return "yabba.tier." + id;
	}

	public boolean hasInfiniteCapacity()
	{
		return this == STAR;
	}

	/**
	 * Tiers have to be installed one after another, except for star, which can go on any barrel.
	 */
	public boolean canUpgradeFrom(Tier current)
	{
		return this == STAR ? current != STAR : ordinal() == current.ordinal() + 1;
	}
}
