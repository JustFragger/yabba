package com.latmod.yabba.core;

/**
 * Barrel rules that don't depend on Minecraft or a mod loader.
 * Keep this package free of game imports and compatible with Java 8, so it can be shared with ports to other versions.
 */
public final class BarrelMath
{
	public static final int MAX_ITEMS = 2000000000;

	private BarrelMath()
	{
	}

	public static int capacity(int maxStacks, int maxStackSize)
	{
		return (int) Math.min(MAX_ITEMS, (long) maxStacks * maxStackSize);
	}

	/**
	 * How many of the offered items fit. The count can be above capacity if the capacity was lowered in the config.
	 */
	public static int insertAmount(int count, int capacity, int offered)
	{
		return Math.max(0, Math.min(offered, capacity - count));
	}

	/**
	 * How many items one extraction returns, which is never more than a single stack.
	 */
	public static int extractAmount(int count, int requested, int maxStackSize)
	{
		return Math.max(0, Math.min(Math.min(requested, count), maxStackSize));
	}

	/**
	 * Shortens large counts to four digits at most, for example 1.23K or 45.6M.
	 */
	public static String formatShort(int count)
	{
		if (count < 1000)
		{
			return Integer.toString(count);
		}

		int unit = count >= 1000000000 ? 1000000000 : count >= 1000000 ? 1000000 : 1000;
		char suffix = unit == 1000 ? 'K' : unit == 1000000 ? 'M' : 'B';
		int whole = count / unit;
		int hundredths = count % unit / (unit / 100);

		// Cut off instead of rounded, so that it never shows more than there is
		String text = whole >= 100 ? "" + whole : whole >= 10 ? whole + "." + hundredths / 10 : whole + "." + hundredths / 10 + hundredths % 10;
		return text + suffix;
	}

	/**
	 * Formats the count as stacks, for example 3x64+10.
	 */
	public static String formatCount(int count, int maxStackSize)
	{
		if (maxStackSize == 1 || count <= maxStackSize)
		{
			return Integer.toString(count);
		}

		int extra = count % maxStackSize;
		return (count / maxStackSize) + "x" + maxStackSize + (extra == 0 ? "" : "+" + extra);
	}
}
