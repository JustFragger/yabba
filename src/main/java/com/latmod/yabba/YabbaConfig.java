package com.latmod.yabba;

import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.core.Tier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * @author LatvianModder
 */
public final class YabbaConfig
{
	public static final ModConfigSpec SPEC;
	public static final ModConfigSpec.BooleanValue SNEAK_LEFT_CLICK_EXTRACTS_STACK;
	public static final ModConfigSpec.BooleanValue TRANSFORM_STAR_TO_CREATIVE;
	public static final ModConfigSpec.IntValue ANTIBARREL_CAPACITY;
	public static final ModConfigSpec.IntValue ANTIBARREL_ITEMS_PER_TYPE;
	private static final ModConfigSpec.ConfigValue<List<? extends String>> BARREL_INPUT_BLACKLIST;
	private static final ModConfigSpec.ConfigValue<List<? extends String>> BARREL_CREATIVE_BLACKLIST;
	private static final Map<Tier, ModConfigSpec.IntValue> MAX_ITEM_STACKS = new EnumMap<>(Tier.class);

	static
	{
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

		builder.push("general");
		SNEAK_LEFT_CLICK_EXTRACTS_STACK = builder
				.comment("false to inverse normal behaviour - sneak-click will give you a single item, normal-click will give a stack of items.")
				.define("sneak_left_click_extracts_stack", true);
		ANTIBARREL_CAPACITY = builder
				.comment("How many types of items an Antibarrel can hold.")
				.defineInRange("antibarrel_capacity", 1024, 1, 32768);
		ANTIBARREL_ITEMS_PER_TYPE = builder
				.comment("How many items of each type an Antibarrel can hold.")
				.defineInRange("antibarrel_items_per_type", Integer.MAX_VALUE, 1, Integer.MAX_VALUE);
		BARREL_INPUT_BLACKLIST = builder
				.comment("Item IDs that are blacklisted from insertion in barrels.")
				.defineListAllowEmpty("barrel_input_blacklist", List.of(), () -> "", YabbaConfig::isItemId);
		TRANSFORM_STAR_TO_CREATIVE = builder
				.comment("When you fill up a barrel with Star/Infinite Capacity tier (2 billion items), it becomes a creative barrel.")
				.define("transform_star_to_creative", false);
		BARREL_CREATIVE_BLACKLIST = builder
				.comment("Item IDs that are blacklisted from using with creative upgrade by players in barrels.")
				.defineListAllowEmpty("barrel_creative_blacklist", List.of("yabba:upgrade_creative", "ftbquests:lootcrate"), () -> "", YabbaConfig::isItemId);
		builder.pop();

		builder.push("tier");
		builder.comment("How many stacks of an item barrels hold. Wood is a barrel without tier upgrades.");
		defineTier(builder, Tier.WOOD, 64);
		defineTier(builder, Tier.IRON, 256);
		defineTier(builder, Tier.GOLD, 1024);
		defineTier(builder, Tier.DIAMOND, 4096);
		builder.pop();

		SPEC = builder.build();
	}

	private YabbaConfig()
	{
	}

	private static void defineTier(ModConfigSpec.Builder builder, Tier tier, int maxStacks)
	{
		MAX_ITEM_STACKS.put(tier, builder.defineInRange(tier.id + "_max_item_stacks", maxStacks, 1, 1000000));
	}

	private static boolean isItemId(Object o)
	{
		return o instanceof String s && ResourceLocation.tryParse(s) != null;
	}

	public static int getCapacity(Tier tier, int maxStackSize)
	{
		return tier.hasInfiniteCapacity() ? BarrelMath.MAX_ITEMS : BarrelMath.capacity(MAX_ITEM_STACKS.get(tier).get(), maxStackSize);
	}

	public static boolean isInputBlacklisted(ItemStack stack)
	{
		return contains(BARREL_INPUT_BLACKLIST.get(), stack);
	}

	public static boolean isCreativeBlacklisted(ItemStack stack)
	{
		return contains(BARREL_CREATIVE_BLACKLIST.get(), stack);
	}

	private static boolean contains(List<? extends String> list, ItemStack stack)
	{
		return !list.isEmpty() && list.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
	}
}
