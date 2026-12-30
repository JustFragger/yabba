package com.latmod.yabba.core;

/**
 * How the redstone upgrade compares the item count with the configured one.
 */
public enum RedstoneMode
{
	EQUAL("=="),
	NOT("!="),
	GREATER_THAN(">"),
	GREATER_THAN_OR_EQUAL(">="),
	LESS_THAN("<"),
	LESS_THAN_OR_EQUAL("<=");

	public final String symbol;

	RedstoneMode(String symbol)
	{
		this.symbol = symbol;
	}

	/**
	 * @return the mode with this symbol, or null if there is none
	 */
	public static RedstoneMode bySymbol(String symbol)
	{
		for (RedstoneMode mode : values())
		{
			if (mode.symbol.equals(symbol))
			{
				return mode;
			}
		}

		return null;
	}

	public boolean matches(int items, int count)
	{
		switch (this)
		{
			case EQUAL:
				return items == count;
			case NOT:
				return items != count;
			case GREATER_THAN:
				return items > count;
			case GREATER_THAN_OR_EQUAL:
				return items >= count;
			case LESS_THAN:
				return items < count;
			default:
				return items <= count;
		}
	}
}
