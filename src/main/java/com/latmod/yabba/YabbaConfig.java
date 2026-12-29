package com.latmod.yabba;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * @author LatvianModder
 */
public final class YabbaConfig
{
	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.BooleanValue SNEAK_LEFT_CLICK_EXTRACTS_STACK;
	public static final ModConfigSpec.IntValue WOOD_MAX_ITEM_STACKS;
	private static final ModConfigSpec.ConfigValue<List<? extends String>> BARREL_INPUT_BLACKLIST;

	static
	{
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

		builder.push("general");
		SNEAK_LEFT_CLICK_EXTRACTS_STACK = builder
				.comment("false to inverse normal behaviour - sneak-click will give you a single item, normal-click will give a stack of items.")
				.define("sneak_left_click_extracts_stack", true);
		BARREL_INPUT_BLACKLIST = builder
				.comment("Item IDs that are blacklisted from insertion in barrels.")
				.defineListAllowEmpty("barrel_input_blacklist", List.of(), () -> "", o -> o instanceof String s && ResourceLocation.tryParse(s) != null);
		builder.pop();

		builder.push("tier");
		WOOD_MAX_ITEM_STACKS = builder
				.comment("How many stacks of an item a barrel without tier upgrades holds.")
				.defineInRange("wood_max_item_stacks", 64, 1, 1000000);
		builder.pop();

		SPEC = builder.build();
	}

	private YabbaConfig()
	{
	}

	public static boolean isInputBlacklisted(ItemStack stack)
	{
		List<? extends String> list = BARREL_INPUT_BLACKLIST.get();
		return !list.isEmpty() && list.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
	}
}
