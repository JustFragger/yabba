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
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;

import static com.latmod.yabba.test.TestUtil.assertValueEqual;
import static com.latmod.yabba.test.TestUtil.craft;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class UpgradeTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);

	private static ItemBarrelBlockEntity placeBarrel(GameTestHelper helper)
	{
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL.get());
		return (ItemBarrelBlockEntity) helper.getBlockEntity(POS);
	}

	/** Right-clicks the barrel with two of the upgrade and returns whether one was installed. */
	private static boolean install(GameTestHelper helper, Player player, ItemLike upgrade)
	{
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(upgrade, 2));
		BlockPos pos = helper.absolutePos(POS);
		helper.getBlockState(POS).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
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
		Player player = helper.makeMockSurvivalPlayer();
		ItemStack cobble = new ItemStack(Items.COBBLESTONE);

		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_GOLD_TIER.get()), "gold installed on wood");
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_DIAMOND_TIER.get()), "diamond installed on wood");
		assertValueEqual(helper, player.getMainHandItem().getCount(), 2, "rejected upgrades must not be used up");

		installAll(helper, player, YabbaRegistry.UPGRADE_IRON_TIER.get());
		assertValueEqual(helper, barrel.getCapacity(cobble), 256 * 64, "iron capacity");
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_IRON_TIER.get()), "iron installed twice");
		installAll(helper, player, YabbaRegistry.UPGRADE_GOLD_TIER.get());
		assertValueEqual(helper, barrel.getCapacity(cobble), 1024 * 64, "gold capacity");
		installAll(helper, player, YabbaRegistry.UPGRADE_DIAMOND_TIER.get());
		assertValueEqual(helper, barrel.getCapacity(cobble), 4096 * 64, "diamond capacity");
		installAll(helper, player, YabbaRegistry.UPGRADE_STAR_TIER.get());
		assertValueEqual(helper, barrel.getCapacity(cobble), BarrelMath.MAX_ITEMS, "star capacity");
		assertValueEqual(helper, barrel.getUpgrades().size(), 4, "installed upgrades");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void starHoldsTwoBillion(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockSurvivalPlayer();
		installAll(helper, player, YabbaRegistry.UPGRADE_STAR_TIER.get());
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_IRON_TIER.get()), "iron installed on star");

		insert(barrel, Items.COBBLESTONE, BarrelMath.MAX_ITEMS - 10);
		assertValueEqual(helper, insert(barrel, Items.COBBLESTONE, 64), 54, "overflow");
		assertValueEqual(helper, barrel.getCount(), BarrelMath.MAX_ITEMS, "count");
		helper.assertFalse(barrel.isCreative(), "must not turn creative by default");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void voidDestroysOnlyMatchingOverflow(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		installAll(helper, helper.makeMockSurvivalPlayer(), YabbaRegistry.UPGRADE_VOID.get());

		assertValueEqual(helper, insert(barrel, Items.COBBLESTONE, 4090), 0, "left over");
		assertValueEqual(helper, barrel.getCount(), 4090, "count before full");
		assertValueEqual(helper, insert(barrel, Items.COBBLESTONE, 64), 0, "left over while filling up");
		assertValueEqual(helper, barrel.getCount(), 4096, "count when full");
		assertValueEqual(helper, insert(barrel, Items.COBBLESTONE, 64), 0, "left over when full");
		assertValueEqual(helper, insert(barrel, Items.DIRT, 64), 64, "other items must be rejected, not destroyed");
		assertValueEqual(helper, barrel.getCount(), 4096, "final count");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void creativeNeverRunsOut(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockSurvivalPlayer();
		helper.assertFalse(install(helper, player, YabbaRegistry.UPGRADE_CREATIVE.get()), "installed on empty barrel");

		insert(barrel, Items.DIAMOND, 5);
		installAll(helper, player, YabbaRegistry.UPGRADE_CREATIVE.get());

		for (int i = 0; i < 100; i++)
		{
			assertValueEqual(helper, barrel.extractItem(1, 64, false).getCount(), 64, "extracted diamonds");
		}

		assertValueEqual(helper, insert(barrel, Items.DIAMOND, 10), 0, "matching items left over");
		assertValueEqual(helper, insert(barrel, Items.DIRT, 10), 10, "other items left over");
		helper.assertTrue(barrel.getStoredItem().is(Items.DIAMOND), "stored item changed");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void creativeUpgradeCannotCopyItself(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		insert(barrel, YabbaRegistry.UPGRADE_CREATIVE.get(), 1);
		helper.assertFalse(install(helper, helper.makeMockSurvivalPlayer(), YabbaRegistry.UPGRADE_CREATIVE.get()), "blacklisted item accepted");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void obsidianShellResistsExplosions(GameTestHelper helper)
	{
		placeBarrel(helper);
		BlockPos pos = helper.absolutePos(POS);
		assertValueEqual(helper, helper.getBlockState(POS).getExplosionResistance(helper.getLevel(), pos, null), 8F, "normal resistance");
		installAll(helper, helper.makeMockSurvivalPlayer(), YabbaRegistry.UPGRADE_OBSIDIAN_SHELL.get());
		assertValueEqual(helper, helper.getBlockState(POS).getExplosionResistance(helper.getLevel(), pos, null), Float.MAX_VALUE, "shell resistance");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void upgradesSurviveSavingAndBreaking(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		Player player = helper.makeMockSurvivalPlayer();
		installAll(helper, player, YabbaRegistry.UPGRADE_IRON_TIER.get(), YabbaRegistry.UPGRADE_GOLD_TIER.get(), YabbaRegistry.UPGRADE_VOID.get());
		insert(barrel, Items.COBBLESTONE, 50000);
		BarrelUpgrades upgrades = new BarrelUpgrades(barrel.getUpgrades());

		CompoundTag tag = barrel.saveWithFullMetadata();
		ItemBarrelBlockEntity loaded = new ItemBarrelBlockEntity(barrel.getBlockPos(), barrel.getBlockState());
		loaded.load(tag);
		assertValueEqual(helper, new BarrelUpgrades(loaded.getUpgrades()), upgrades, "loaded upgrades");
		assertValueEqual(helper, loaded.getCount(), 50000, "loaded count");

		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		assertValueEqual(helper, drops.size(), 1, "dropped stacks");
		ItemStack drop = drops.get(0).getItem().copy();
		drops.get(0).discard();
		assertValueEqual(helper, BarrelContents.of(drop), new BarrelContents(new ItemStack(Items.COBBLESTONE), 50000), "dropped contents");

		helper.setBlock(POS.below(), Blocks.STONE);
		BlockPos floor = helper.absolutePos(POS.below());
		player.setItemInHand(InteractionHand.MAIN_HAND, drop);
		YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
		ItemBarrelBlockEntity placed = (ItemBarrelBlockEntity) helper.getBlockEntity(POS);
		assertValueEqual(helper, new BarrelUpgrades(placed.getUpgrades()), upgrades, "placed upgrades");
		assertValueEqual(helper, placed.getCount(), 50000, "placed count");
		assertValueEqual(helper, placed.getTier(), Tier.GOLD, "placed tier");
		helper.succeed();
	}

	private static void assertCrafts(GameTestHelper helper, ItemLike result, int count, int width, Item... grid)
	{
		ItemStack out = craft(helper, width, Arrays.stream(grid).map(ItemStack::new).toList());
		helper.assertTrue(out.is(result.asItem()) && out.getCount() == count, "expected " + count + " " + result.asItem() + " but crafted " + out);
	}

	@GameTest(template = "empty")
	public static void upgradesCanBeCrafted(GameTestHelper helper)
	{
		Item b = YabbaRegistry.UPGRADE_BLANK.get(), s = Items.OAK_SLAB, a = Items.AIR, i = Items.IRON_INGOT, d = Items.DIAMOND, e = Items.EMERALD;
		assertCrafts(helper, b, 16, 3, s, s, s, Items.PAPER, Items.CHEST, Items.PAPER, s, s, s);
		assertCrafts(helper, YabbaRegistry.ITEM_BARREL.get(), 1, 2, b, Items.CHEST);
		assertCrafts(helper, YabbaRegistry.UPGRADE_IRON_TIER.get(), 1, 3, a, i, a, i, b, i, a, i, a);
		assertCrafts(helper, YabbaRegistry.UPGRADE_GOLD_TIER.get(), 1, 3, Items.GOLD_INGOT, b, Items.GOLD_INGOT);
		assertCrafts(helper, YabbaRegistry.UPGRADE_DIAMOND_TIER.get(), 1, 2, b, d);
		assertCrafts(helper, YabbaRegistry.UPGRADE_STAR_TIER.get(), 64, 2, b, Items.NETHER_STAR);
		assertCrafts(helper, YabbaRegistry.UPGRADE_STAR_TIER.get(), 1, 3, d, d, d, d, b, d, d, d, d);
		assertCrafts(helper, YabbaRegistry.UPGRADE_STAR_TIER.get(), 1, 3, a, e, a, e, b, e, a, e, a);
		assertCrafts(helper, YabbaRegistry.UPGRADE_OBSIDIAN_SHELL.get(), 1, 2, b, Items.OBSIDIAN);
		assertCrafts(helper, YabbaRegistry.UPGRADE_VOID.get(), 1, 2, b, Items.COBBLESTONE);
		assertCrafts(helper, YabbaRegistry.UPGRADE_HOPPER.get(), 1, 2, b, Items.HOPPER);
		assertCrafts(helper, YabbaRegistry.UPGRADE_REDSTONE_OUT.get(), 1, 2, b, Items.REDSTONE_TORCH);
		assertCrafts(helper, YabbaRegistry.UPGRADE_PICKUP.get(), 1, 2, b, Items.SLIME_BALL);
		assertCrafts(helper, YabbaRegistry.UPGRADE_SMELTING.get(), 1, 3, b, Items.FURNACE, Items.FIRE_CHARGE);
		helper.succeed();
	}
}
