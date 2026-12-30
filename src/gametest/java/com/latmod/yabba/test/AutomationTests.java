package com.latmod.yabba.test;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.BarrelUpgrades;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class AutomationTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);
	private static final BlockPos BACK = POS.south(); // Barrels placed by the tests face north

	private static ItemBarrelBlockEntity placeBarrel(GameTestHelper helper, ItemLike... upgrades)
	{
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL.get());
		ItemBarrelBlockEntity barrel = helper.getBlockEntity(POS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (ItemLike upgrade : upgrades)
		{
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(upgrade));
			BlockPos pos = helper.absolutePos(POS);
			helper.getBlockState(POS).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
			helper.assertTrue(player.getMainHandItem().isEmpty(), upgrade.asItem() + " was not installed");
		}

		return barrel;
	}

	private static void insert(ItemBarrelBlockEntity barrel, Item item, int count)
	{
		barrel.insertItem(0, new ItemStack(item).copyWithCount(count), false);
	}

	private static ChestBlockEntity placeChest(GameTestHelper helper, BlockPos pos)
	{
		helper.setBlock(pos, Blocks.CHEST);
		return helper.getBlockEntity(pos);
	}

	private static int total(Item item, ChestBlockEntity above, ItemBarrelBlockEntity barrel, ChestBlockEntity below)
	{
		return above.countItem(item) + (barrel.getStoredItem().is(item) ? barrel.getCount() : 0) + below.countItem(item);
	}

	@GameTest(template = "empty", timeoutTicks = 300)
	public static void hopperUpgradeMovesItems(GameTestHelper helper)
	{
		ChestBlockEntity below = placeChest(helper, POS.below());
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_IRON_TIER, YabbaRegistry.UPGRADE_HOPPER);
		ChestBlockEntity above = placeChest(helper, POS.above());
		above.setItem(3, new ItemStack(Items.COBBLESTONE, 20));
		above.setItem(5, new ItemStack(Items.DIRT, 7));

		// The barrel takes the dirt once all cobblestone went through, so each item is counted on its own
		helper.onEachTick(() -> {
			helper.assertValueEqual(total(Items.COBBLESTONE, above, barrel, below), 20, "total cobblestone");
			helper.assertValueEqual(total(Items.DIRT, above, barrel, below), 7, "total dirt");
		});
		helper.runAfterDelay(20, () -> helper.assertTrue(above.countItem(Items.COBBLESTONE) == 16, "iron must move 2 at a time, left: " + above.countItem(Items.COBBLESTONE)));
		helper.runAfterDelay(180, () -> {
			helper.assertValueEqual(below.countItem(Items.COBBLESTONE), 20, "cobblestone below");
			helper.assertValueEqual(below.countItem(Items.DIRT), 7, "dirt below");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 200)
	public static void hopperUpgradeDoesNotFeedVoid(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_HOPPER, YabbaRegistry.UPGRADE_VOID);
		insert(barrel, Items.COBBLESTONE, 4095);
		ChestBlockEntity above = placeChest(helper, POS.above());
		above.setItem(0, new ItemStack(Items.COBBLESTONE, 10));

		helper.runAfterDelay(100, () -> {
			helper.assertValueEqual(barrel.getCount(), 4096, "barrel count");
			helper.assertValueEqual(above.countItem(Items.COBBLESTONE), 9, "cobblestone left in chest");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void nothingMovesWithoutHopperUpgrade(GameTestHelper helper)
	{
		ChestBlockEntity below = placeChest(helper, POS.below());
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_IRON_TIER);
		insert(barrel, Items.COBBLESTONE, 10);

		helper.runAfterDelay(40, () -> {
			helper.assertTrue(below.isEmpty(), "chest got items");
			helper.assertValueEqual(barrel.getCount(), 10, "barrel count");
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void chestsOpenBelowBarrels(GameTestHelper helper)
	{
		placeChest(helper, POS.below());
		helper.setBlock(POS, Blocks.STONE);
		helper.assertTrue(ChestBlock.isChestBlockedAt(helper.getLevel(), helper.absolutePos(POS.below())), "stone must block the chest");
		placeBarrel(helper);
		helper.assertFalse(ChestBlock.isChestBlockedAt(helper.getLevel(), helper.absolutePos(POS.below())), "barrel blocks the chest");
		helper.succeed();
	}

	private static int signal(GameTestHelper helper, Direction side)
	{
		return helper.getLevel().getSignal(helper.absolutePos(POS), side.getOpposite());
	}

	@GameTest(template = "empty")
	public static void redstoneComesOutOfTheBack(GameTestHelper helper)
	{
		helper.setBlock(BACK, Blocks.REDSTONE_LAMP);
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_REDSTONE_OUT);
		helper.assertValueEqual(signal(helper, Direction.SOUTH), 0, "signal while empty");

		insert(barrel, Items.COBBLESTONE, 1);

		for (Direction side : Direction.values())
		{
			helper.assertValueEqual(signal(helper, side), side == Direction.SOUTH ? 15 : 0, "signal " + side);
		}

		helper.assertBlockProperty(BACK, RedstoneLampBlock.LIT, true);
		barrel.extractItem(1, 1, false);
		helper.assertValueEqual(signal(helper, Direction.SOUTH), 0, "signal after emptying");

		helper.runAfterDelay(8, () -> {
			helper.assertBlockProperty(BACK, RedstoneLampBlock.LIT, false);
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void placedBarrelPowersWire(GameTestHelper helper)
	{
		helper.setBlock(POS.below(), Blocks.STONE);
		helper.setBlock(BACK.below(), Blocks.STONE);
		helper.setBlock(BACK, Blocks.REDSTONE_WIRE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setYRot(Direction.SOUTH.toYRot()); // Makes the barrel face north
		ItemStack stack = barrelItem(Items.COBBLESTONE, 5, YabbaRegistry.UPGRADE_REDSTONE_OUT);
		BlockPos floor = helper.absolutePos(POS.below());
		YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));

		helper.assertBlockProperty(BACK, RedStoneWireBlock.POWER, 15);
		helper.assertBlockProperty(BACK, RedStoneWireBlock.NORTH, RedstoneSide.SIDE);
		helper.succeed();
	}

	private static ItemStack barrelItem(Item item, int count, ItemLike... upgrades)
	{
		ItemStack stack = new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get());

		if (count > 0)
		{
			stack.set(YabbaRegistry.BARREL_CONTENTS, new BarrelContents(new ItemStack(item), count));
		}

		stack.set(YabbaRegistry.BARREL_UPGRADES, new BarrelUpgrades(Arrays.stream(upgrades).map(ItemStack::new).toList()));
		return stack;
	}

	private static int stored(ItemStack barrel)
	{
		BarrelContents contents = barrel.get(YabbaRegistry.BARREL_CONTENTS);
		return contents == null ? 0 : contents.count();
	}

	private static ItemEntity drop(GameTestHelper helper, Item item, int count)
	{
		Vec3 pos = Vec3.atCenterOf(helper.absolutePos(POS));
		ItemEntity entity = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, new ItemStack(item, count));
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	private static void assertPickup(GameTestHelper helper, ItemStack barrel, Item item, int dropped, int inBarrel, int inInventory)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(5, barrel);
		int before = stored(barrel);
		ItemEntity entity = drop(helper, item, dropped);
		entity.playerTouch(player);

		helper.assertValueEqual(stored(player.getInventory().getItem(5)) - before, inBarrel, "items added to barrel");
		helper.assertValueEqual(player.getInventory().countItem(item), inInventory, "items added to inventory");
		helper.assertTrue(entity.isRemoved(), "dropped item is still there");
	}

	@GameTest(template = "empty")
	public static void pickupFillsCarriedBarrel(GameTestHelper helper)
	{
		ItemLike pickup = YabbaRegistry.UPGRADE_PICKUP;
		assertPickup(helper, barrelItem(Items.COBBLESTONE, 5, pickup), Items.COBBLESTONE, 64, 64, 0);
		assertPickup(helper, barrelItem(Items.COBBLESTONE, 4086, pickup), Items.COBBLESTONE, 64, 10, 54);
		assertPickup(helper, barrelItem(Items.COBBLESTONE, 4096, pickup), Items.COBBLESTONE, 64, 0, 64);
		assertPickup(helper, barrelItem(Items.COBBLESTONE, 4096, pickup, YabbaRegistry.UPGRADE_IRON_TIER), Items.COBBLESTONE, 64, 64, 0);
		assertPickup(helper, barrelItem(Items.COBBLESTONE, 5, pickup), Items.DIRT, 10, 0, 10);
		assertPickup(helper, barrelItem(Items.COBBLESTONE, 0, pickup), Items.COBBLESTONE, 10, 0, 10);
		assertPickup(helper, barrelItem(Items.COBBLESTONE, 5, YabbaRegistry.UPGRADE_VOID), Items.COBBLESTONE, 10, 0, 10);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void pickupSplitsOverSeveralBarrels(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(1, barrelItem(Items.COBBLESTONE, 4076, YabbaRegistry.UPGRADE_PICKUP));
		player.getInventory().setItem(2, barrelItem(Items.COBBLESTONE, 4066, YabbaRegistry.UPGRADE_PICKUP));
		drop(helper, Items.COBBLESTONE, 64).playerTouch(player);

		helper.assertValueEqual(stored(player.getInventory().getItem(1)), 4096, "first barrel");
		helper.assertValueEqual(stored(player.getInventory().getItem(2)), 4096, "second barrel");
		helper.assertValueEqual(player.getInventory().countItem(Items.COBBLESTONE), 14, "inventory");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void pickupWithFullInventoryKeepsTheRest(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (int i = 0; i < player.getInventory().items.size(); i++)
		{
			player.getInventory().setItem(i, new ItemStack(Items.DIRT, 64));
		}

		player.getInventory().setItem(5, barrelItem(Items.COBBLESTONE, 4086, YabbaRegistry.UPGRADE_PICKUP));
		ItemEntity entity = drop(helper, Items.COBBLESTONE, 64);
		entity.playerTouch(player);
		entity.playerTouch(player);

		helper.assertValueEqual(stored(player.getInventory().getItem(5)), 4096, "barrel");
		helper.assertValueEqual(entity.getItem().getCount(), 54, "left on the ground");
		helper.assertFalse(entity.isRemoved(), "rest disappeared");
		entity.discard();
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void pickupRespectsDelayAndOwner(GameTestHelper helper)
	{
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(5, barrelItem(Items.COBBLESTONE, 5, YabbaRegistry.UPGRADE_PICKUP));

		ItemEntity delayed = drop(helper, Items.COBBLESTONE, 10);
		delayed.setPickUpDelay(20);
		delayed.playerTouch(player);
		ItemEntity owned = drop(helper, Items.COBBLESTONE, 10);
		owned.setTarget(new UUID(1, 2));
		owned.playerTouch(player);

		helper.assertValueEqual(stored(player.getInventory().getItem(5)), 5, "barrel");
		helper.assertValueEqual(delayed.getItem().getCount() + owned.getItem().getCount(), 20, "left on the ground");
		delayed.discard();
		owned.discard();
		helper.succeed();
	}

	private static int droppedNear(GameTestHelper helper, Item item)
	{
		List<ItemEntity> list = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2.4), e -> e.getItem().is(item));
		return list.stream().mapToInt(e -> e.getItem().getCount()).sum();
	}

	@GameTest(template = "empty", timeoutTicks = 500)
	public static void smeltingDropsResultInFront(GameTestHelper helper)
	{
		for (int x = 0; x < 5; x++)
		{
			for (int z = 0; z < 5; z++)
			{
				helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}

		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_SMELTING);
		insert(barrel, Items.RAW_IRON, 3);

		helper.runAfterDelay(390, () -> helper.assertValueEqual(barrel.getCount(), 3, "raw iron before the time is up"));
		helper.runAfterDelay(410, () -> {
			helper.assertValueEqual(barrel.getCount(), 2, "raw iron");
			helper.assertValueEqual(droppedNear(helper, Items.IRON_INGOT), 1, "dropped ingots");
			helper.killAllEntitiesOfClass(ItemEntity.class);
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 500)
	public static void smeltingKeepsUnsmeltableItems(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_SMELTING);
		insert(barrel, Items.DIRT, 3);

		helper.runAfterDelay(410, () -> {
			helper.assertValueEqual(barrel.getCount(), 3, "dirt");
			helper.succeed();
		});
	}
}
