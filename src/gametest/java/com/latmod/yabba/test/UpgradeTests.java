package com.latmod.yabba.test;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.BarrelUpgrades;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.core.Tier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class UpgradeTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);

	private static ItemBarrelBlockEntity placeBarrel(GameTestHelper helper)
	{
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL.get());
		return helper.getBlockEntity(POS);
	}

	/** Right-clicks the barrel with two of the upgrade and returns whether one was installed. */
	private static boolean install(GameTestHelper helper, Player player, ItemLike upgrade)
	{
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(upgrade, 2));
		BlockPos pos = helper.absolutePos(POS);
		helper.getBlockState(POS).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
		return player.getMainHandItem().getCount() == 1;
	}

	private static void installAll(GameTestHelper helper, Player player, ItemLike... upgrades)
	{
		for (ItemLike upgrade : upgrades)
		{
			helper.assertTrue(install(helper, player, upgrade), upgrade.asItem() + " was not installed");
		}
	}

	private static int insert(ItemBarrelBlockEntity barrel, Item item, int count)
	{
		return barrel.insertItem(0, new ItemStack(item).copyWithCount(count), false).getCount();
	}

	@GameTest(template = "empty")
	public static void tiersInstallInOrder(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack cobble = new ItemStack(Items.COBBLESTONE);

		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_GOLD_TIER), "gold installed on wood");
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_DIAMOND_TIER), "diamond installed on wood");
		helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "rejected upgrades must not be used up");

		installAll(helper, player, YabbaRegistry.UPGRADE_IRON_TIER);
		helper.assertValueEqual(barrel.getCapacity(cobble), 256 * 64, "iron capacity");
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_IRON_TIER), "iron installed twice");
		installAll(helper, player, YabbaRegistry.UPGRADE_GOLD_TIER);
		helper.assertValueEqual(barrel.getCapacity(cobble), 1024 * 64, "gold capacity");
		installAll(helper, player, YabbaRegistry.UPGRADE_DIAMOND_TIER);
		helper.assertValueEqual(barrel.getCapacity(cobble), 4096 * 64, "diamond capacity");
		installAll(helper, player, YabbaRegistry.UPGRADE_STAR_TIER);
		helper.assertValueEqual(barrel.getCapacity(cobble), BarrelMath.MAX_ITEMS, "star capacity");
		helper.assertValueEqual(barrel.getUpgrades().size(), 4, "installed upgrades");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void starHoldsTwoBillion(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		installAll(helper, player, YabbaRegistry.UPGRADE_STAR_TIER);
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_IRON_TIER), "iron installed on star");

		insert(barrel, Items.COBBLESTONE, BarrelMath.MAX_ITEMS - 10);
		helper.assertValueEqual(insert(barrel, Items.COBBLESTONE, 64), 54, "overflow");
		helper.assertValueEqual(barrel.getCount(), BarrelMath.MAX_ITEMS, "count");
		helper.assertFalse(barrel.isCreative(), "must not turn creative by default");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void voidDestroysOnlyMatchingOverflow(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		installAll(helper, helper.makeMockPlayer(GameType.SURVIVAL), YabbaRegistry.UPGRADE_VOID);

		helper.assertValueEqual(insert(barrel, Items.COBBLESTONE, 4090), 0, "left over");
		helper.assertValueEqual(barrel.getCount(), 4090, "count before full");
		helper.assertValueEqual(insert(barrel, Items.COBBLESTONE, 64), 0, "left over while filling up");
		helper.assertValueEqual(barrel.getCount(), 4096, "count when full");
		helper.assertValueEqual(insert(barrel, Items.COBBLESTONE, 64), 0, "left over when full");
		helper.assertValueEqual(insert(barrel, Items.DIRT, 64), 64, "other items must be rejected, not destroyed");
		helper.assertValueEqual(barrel.getCount(), 4096, "final count");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void creativeNeverRunsOut(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_CREATIVE), "installed on empty barrel");

		insert(barrel, Items.DIAMOND, 5);
		installAll(helper, player, YabbaRegistry.UPGRADE_CREATIVE);

		for (int i = 0; i < 100; i++)
		{
			helper.assertValueEqual(barrel.extractItem(1, 64, false).getCount(), 64, "extracted diamonds");
		}

		helper.assertValueEqual(insert(barrel, Items.DIAMOND, 10), 0, "matching items left over");
		helper.assertValueEqual(insert(barrel, Items.DIRT, 10), 10, "other items left over");
		helper.assertTrue(barrel.getStoredItem().is(Items.DIAMOND), "stored item changed");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void creativeUpgradeCannotCopyItself(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		insert(barrel, YabbaRegistry.UPGRADE_CREATIVE.get(), 1);
		helper.assertFalse(install(helper, helper.makeMockPlayer(GameType.SURVIVAL), YabbaRegistry.UPGRADE_CREATIVE), "blacklisted item accepted");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void obsidianShellResistsExplosions(GameTestHelper helper)
	{
		placeBarrel(helper);
		BlockPos pos = helper.absolutePos(POS);
		helper.assertValueEqual(helper.getBlockState(POS).getExplosionResistance(helper.getLevel(), pos, null), 8F, "normal resistance");
		installAll(helper, helper.makeMockPlayer(GameType.SURVIVAL), YabbaRegistry.UPGRADE_OBSIDIAN_SHELL);
		helper.assertValueEqual(helper.getBlockState(POS).getExplosionResistance(helper.getLevel(), pos, null), Float.MAX_VALUE, "shell resistance");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void upgradesSurviveSavingAndBreaking(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		installAll(helper, player, YabbaRegistry.UPGRADE_IRON_TIER, YabbaRegistry.UPGRADE_GOLD_TIER, YabbaRegistry.UPGRADE_VOID);
		insert(barrel, Items.COBBLESTONE, 50000);
		BarrelUpgrades upgrades = new BarrelUpgrades(barrel.getUpgrades());

		var registries = helper.getLevel().registryAccess();
		CompoundTag tag = barrel.saveWithFullMetadata(registries);
		ItemBarrelBlockEntity loaded = new ItemBarrelBlockEntity(barrel.getBlockPos(), barrel.getBlockState());
		loaded.loadWithComponents(tag, registries);
		helper.assertValueEqual(new BarrelUpgrades(loaded.getUpgrades()), upgrades, "loaded upgrades");
		helper.assertValueEqual(loaded.getCount(), 50000, "loaded count");

		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		helper.assertValueEqual(drops.size(), 1, "dropped stacks");
		ItemStack drop = drops.get(0).getItem().copy();
		drops.get(0).discard();
		helper.assertValueEqual(drop.get(YabbaRegistry.BARREL_CONTENTS), new BarrelContents(new ItemStack(Items.COBBLESTONE), 50000), "dropped contents");

		helper.setBlock(POS.below(), Blocks.STONE);
		BlockPos floor = helper.absolutePos(POS.below());
		player.setItemInHand(InteractionHand.MAIN_HAND, drop);
		YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
		ItemBarrelBlockEntity placed = helper.getBlockEntity(POS);
		helper.assertValueEqual(new BarrelUpgrades(placed.getUpgrades()), upgrades, "placed upgrades");
		helper.assertValueEqual(placed.getCount(), 50000, "placed count");
		helper.assertValueEqual(placed.getTier(), Tier.GOLD, "placed tier");
		helper.succeed();
	}

	private static void assertCrafts(GameTestHelper helper, ItemLike result, int count, int width, Item... grid)
	{
		CraftingInput input = CraftingInput.of(width, grid.length / width, Arrays.stream(grid).map(ItemStack::new).toList());
		ItemStack out = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(r -> r.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
		helper.assertTrue(out.is(result.asItem()) && out.getCount() == count, "expected " + count + " " + result.asItem() + " but crafted " + out);
	}

	@GameTest(template = "empty")
	public static void upgradesCanBeCrafted(GameTestHelper helper)
	{
		Item b = YabbaRegistry.UPGRADE_BLANK.get(), s = Items.OAK_SLAB, a = Items.AIR, i = Items.IRON_INGOT, d = Items.DIAMOND, e = Items.EMERALD;
		assertCrafts(helper, b, 16, 3, s, s, s, Items.PAPER, Items.CHEST, Items.PAPER, s, s, s);
		assertCrafts(helper, YabbaRegistry.ITEM_BARREL, 1, 2, b, Items.CHEST);
		assertCrafts(helper, YabbaRegistry.UPGRADE_IRON_TIER, 1, 3, a, i, a, i, b, i, a, i, a);
		assertCrafts(helper, YabbaRegistry.UPGRADE_GOLD_TIER, 1, 3, Items.GOLD_INGOT, b, Items.GOLD_INGOT);
		assertCrafts(helper, YabbaRegistry.UPGRADE_DIAMOND_TIER, 1, 2, b, d);
		assertCrafts(helper, YabbaRegistry.UPGRADE_STAR_TIER, 64, 2, b, Items.NETHER_STAR);
		assertCrafts(helper, YabbaRegistry.UPGRADE_STAR_TIER, 1, 3, d, d, d, d, b, d, d, d, d);
		assertCrafts(helper, YabbaRegistry.UPGRADE_STAR_TIER, 1, 3, a, e, a, e, b, e, a, e, a);
		assertCrafts(helper, YabbaRegistry.UPGRADE_OBSIDIAN_SHELL, 1, 2, b, Items.OBSIDIAN);
		assertCrafts(helper, YabbaRegistry.UPGRADE_VOID, 1, 2, b, Items.COBBLESTONE);
		assertCrafts(helper, YabbaRegistry.UPGRADE_HOPPER, 1, 2, b, Items.HOPPER);
		assertCrafts(helper, YabbaRegistry.UPGRADE_REDSTONE_OUT, 1, 2, b, Items.REDSTONE_TORCH);
		assertCrafts(helper, YabbaRegistry.UPGRADE_PICKUP, 1, 2, b, Items.SLIME_BALL);
		assertCrafts(helper, YabbaRegistry.UPGRADE_SMELTING, 1, 3, b, Items.FURNACE, Items.FIRE_CHARGE);
		helper.succeed();
	}
}
