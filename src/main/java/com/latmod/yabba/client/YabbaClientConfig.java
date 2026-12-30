package com.latmod.yabba.client;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * @author LatvianModder
 */
final class YabbaClientConfig
{
	/**
	 * Lets players ignore a setting of the barrels.
	 */
	enum Override
	{
		DEFAULT,
		TRUE,
		FALSE;

		boolean get(boolean barrelSetting)
		{
			return this == DEFAULT ? barrelSetting : this == TRUE;
		}
	}

	static final ForgeConfigSpec SPEC;
	static final ForgeConfigSpec.EnumValue<Override> ALWAYS_DISPLAY_DATA;
	static final ForgeConfigSpec.EnumValue<Override> DISPLAY_BAR;
	private static final ForgeConfigSpec.ConfigValue<String> BAR_BORDER;
	private static final ForgeConfigSpec.ConfigValue<String> BAR_FILLED;
	private static final ForgeConfigSpec.ConfigValue<String> BAR_FREE;
	private static final ForgeConfigSpec.IntValue BAR_ALPHA;

	static
	{
		ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

		builder.push("general");
		ALWAYS_DISPLAY_DATA = builder
				.comment("Show the count and name without looking at the barrel. DEFAULT uses the setting of each barrel.")
				.defineEnum("always_display_data", Override.DEFAULT);
		DISPLAY_BAR = builder
				.comment("Show a bar instead of the count. DEFAULT uses the setting of each barrel.")
				.defineEnum("display_bar", Override.DEFAULT);
		builder.pop();

		builder.push("bar_color");
		BAR_BORDER = defineColor(builder, "border", "#3FD2FF");
		BAR_FILLED = defineColor(builder, "filled", "#5BF77F");
		BAR_FREE = defineColor(builder, "free", "#FF635B");
		BAR_ALPHA = builder.defineInRange("alpha", 85, 1, 255);
		builder.pop();

		SPEC = builder.build();
	}

	private YabbaClientConfig()
	{
	}

	private static ForgeConfigSpec.ConfigValue<String> defineColor(ForgeConfigSpec.Builder builder, String name, String color)
	{
		return builder.define(name, color, o -> o instanceof String s && s.matches("#[0-9a-fA-F]{6}"));
	}

	static int getBorderColor()
	{
		return getColor(BAR_BORDER);
	}

	static int getFilledColor()
	{
		return getColor(BAR_FILLED);
	}

	static int getFreeColor()
	{
		return getColor(BAR_FREE);
	}

	private static int getColor(ForgeConfigSpec.ConfigValue<String> value)
	{
		return BAR_ALPHA.get() << 24 | Integer.parseInt(value.get().substring(1), 16);
	}
}
