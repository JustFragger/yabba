package com.latmod.yabba.test;

import com.latmod.yabba.Yabba;
import com.latmod.yabba.YabbaRegistry;
import com.latmod.yabba.block.BarrelContents;
import com.latmod.yabba.block.BarrelSettings;
import com.latmod.yabba.block.BarrelUpgrades;
import com.latmod.yabba.block.ItemBarrelBlock;
import com.latmod.yabba.block.ItemBarrelBlockEntity;
import com.latmod.yabba.core.BarrelMath;
import com.latmod.yabba.core.RedstoneMode;
import com.latmod.yabba.net.SetBarrelSettingsPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@GameTestHolder(Yabba.MOD_ID)
@PrefixGameTestTemplate(false)
public class SettingsTests
{
	private static final BlockPos POS = new BlockPos(2, 2, 2);
	private static final BlockPos BACK = POS.south(); // Barrels placed by the tests face north
	private static final BarrelSettings LOCKED = BarrelSettings.DEFAULT.withLocked(true);
	private static final BarrelSettings CHANGED = new BarrelSettings(true, true, true, false, false, true, RedstoneMode.LESS_THAN, 100);

	private static ItemBarrelBlockEntity placeBarrel(GameTestHelper helper, ItemLike... upgrades)
	{
		helper.setBlock(POS, Blocks.AIR);
		helper.setBlock(POS, YabbaRegistry.ITEM_BARREL.get());
		ItemBarrelBlockEntity barrel = helper.getBlockEntity(POS);

		if (upgrades.length > 0)
		{
			barrel.applyComponents(DataComponentMap.builder().set(YabbaRegistry.BARREL_UPGRADES.get(), new BarrelUpgrades(Arrays.stream(upgrades).map(ItemStack::new).toList())).build(), DataComponentPatch.EMPTY);
		}

		return barrel;
	}

	private static int insert(ItemBarrelBlockEntity barrel, Item item, int count)
	{
		return count - barrel.insertItem(0, new ItemStack(item, count), false).getCount();
	}

	private static BarrelSettings hopper(boolean up, boolean down, boolean collect)
	{
		return new BarrelSettings(false, false, false, up, down, collect, RedstoneMode.GREATER_THAN_OR_EQUAL, 1);
	}

	private static BarrelSettings redstone(RedstoneMode mode, int count)
	{
		return new BarrelSettings(false, false, false, true, true, false, mode, count);
	}

	private static ItemEntity drop(GameTestHelper helper, BlockPos pos, Item item, int count)
	{
		Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(pos));
		ItemEntity entity = new ItemEntity(helper.getLevel(), center.x, center.y, center.z, new ItemStack(item, count), 0, 0, 0);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	private static ItemStack takeDrop(GameTestHelper helper)
	{
		List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(2));
		helper.assertValueEqual(drops.size(), 1, "dropped stacks");
		ItemStack stack = drops.get(0).getItem().copy();
		drops.get(0).discard();
		return stack;
	}

	private static BlockHitResult hit(GameTestHelper helper)
	{
		BlockPos pos = helper.absolutePos(POS);
		return new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
	}

	@GameTest(template = "empty")
	public static void lockedBarrelRemembersItsItem(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		barrel.setSettings(LOCKED);
		helper.assertValueEqual(insert(barrel, Items.COBBLESTONE, 10), 10, "first item in a locked barrel");
		helper.assertValueEqual(barrel.extractItem(1, 64, false).getCount(), 10, "extracted");

		helper.assertTrue(barrel.getStoredItem().is(Items.COBBLESTONE), "item was forgotten");
		helper.assertValueEqual(barrel.getCount(), 0, "count");
		helper.assertTrue(barrel.getStackInSlot(1).isEmpty() && barrel.extractItem(1, 64, false).isEmpty(), "empty barrel gives items");
		helper.assertValueEqual(insert(barrel, Items.DIRT, 5), 0, "dirt inserted");
		helper.assertValueEqual(insert(barrel, Items.COBBLESTONE, 5), 5, "cobblestone inserted");

		barrel.extractItem(1, 64, false);
		barrel.setSettings(BarrelSettings.DEFAULT);
		helper.assertTrue(barrel.getStoredItem().isEmpty(), "unlocked barrel still remembers the item");
		helper.assertValueEqual(insert(barrel, Items.DIRT, 5), 5, "dirt inserted after unlocking");
		barrel.setSettings(LOCKED);
		barrel.setSettings(BarrelSettings.DEFAULT);
		helper.assertValueEqual(barrel.getCount(), 5, "count after unlocking a filled barrel");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void emptyLockedBarrelSurvivesSavingAndBreaking(GameTestHelper helper)
	{
		var registries = helper.getLevel().registryAccess();
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		barrel.setSettings(CHANGED);
		insert(barrel, Items.COBBLESTONE, 1);
		barrel.extractItem(1, 1, false);

		for (CompoundTag tag : List.of(barrel.getUpdateTag(registries), barrel.saveWithFullMetadata(registries)))
		{
			ItemBarrelBlockEntity copy = new ItemBarrelBlockEntity(barrel.getBlockPos(), barrel.getBlockState());
			copy.loadWithComponents(tag, registries);
			helper.assertValueEqual(copy.getSettings(), CHANGED, "loaded settings");
			helper.assertTrue(copy.getStoredItem().is(Items.COBBLESTONE), "loaded barrel forgot its item");
		}

		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		ItemStack drop = takeDrop(helper);
		drop = ItemStack.parseOptional(registries, (CompoundTag) drop.save(registries));
		helper.assertValueEqual(drop.get(YabbaRegistry.BARREL_SETTINGS), CHANGED, "settings of the item");

		helper.setBlock(POS.below(), Blocks.STONE);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos floor = helper.absolutePos(POS.below());
		YabbaRegistry.ITEM_BARREL_ITEM.get().place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
		ItemBarrelBlockEntity placed = helper.getBlockEntity(POS);
		helper.assertValueEqual(placed.getSettings(), CHANGED, "settings after placing");
		helper.assertTrue(placed.getStoredItem().is(Items.COBBLESTONE), "placed barrel forgot its item");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void barrelWithDefaultSettingsHasNoExtraData(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		barrel.setSettings(CHANGED);
		barrel.setSettings(BarrelSettings.DEFAULT);
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
		helper.assertTrue(ItemStack.isSameItemSameComponents(takeDrop(helper), new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get())), "barrel has extra data");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void settingsSurviveTheNetwork(GameTestHelper helper)
	{
		FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
		SetBarrelSettingsPayload payload = new SetBarrelSettingsPayload(BlockPos.ZERO, Optional.of(POS), CHANGED);
		SetBarrelSettingsPayload.STREAM_CODEC.encode(buf, payload);
		helper.assertValueEqual(SetBarrelSettingsPayload.STREAM_CODEC.decode(buf), payload, "decoded payload");
		helper.assertValueEqual(redstone(RedstoneMode.EQUAL, -5).redstoneCount(), 0, "negative count");
		helper.assertValueEqual(redstone(RedstoneMode.EQUAL, Integer.MAX_VALUE).redstoneCount(), BarrelMath.MAX_ITEMS, "huge count");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void creativeBarrelsCannotBeLocked(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		barrel.setSettings(LOCKED);
		insert(barrel, Items.COBBLESTONE, 1);
		barrel.extractItem(1, 1, false);

		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(YabbaRegistry.UPGRADE_CREATIVE.get()));
		helper.getBlockState(POS).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper));

		helper.assertTrue(barrel.isCreative(), "creative upgrade was not installed");
		helper.assertFalse(barrel.getSettings().locked(), "still locked");
		helper.assertValueEqual(barrel.extractItem(1, 64, false).getCount(), 64, "items from the creative barrel");
		barrel.setSettings(LOCKED);
		helper.assertFalse(barrel.getSettings().locked(), "locked again");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void onlyNearbyPlayersChangeSettings(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		SetBarrelSettingsPayload payload = new SetBarrelSettingsPayload(barrel.getBlockPos(), Optional.empty(), CHANGED);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		Vec3 pos = Vec3.atCenterOf(barrel.getBlockPos());

		player.moveTo(pos.x + 30, pos.y, pos.z);
		payload.handle(player);
		helper.assertValueEqual(barrel.getSettings(), BarrelSettings.DEFAULT, "settings changed from far away");

		Player spectator = helper.makeMockPlayer(GameType.SPECTATOR);
		spectator.moveTo(pos.x + 2, pos.y, pos.z);
		payload.handle(spectator);
		helper.assertValueEqual(barrel.getSettings(), BarrelSettings.DEFAULT, "settings changed by a spectator");

		player.moveTo(pos.x + 2, pos.y, pos.z);
		payload.handle(player);
		helper.assertValueEqual(barrel.getSettings(), CHANGED, "settings changed nearby");

		new SetBarrelSettingsPayload(barrel.getBlockPos().above(), Optional.empty(), CHANGED).handle(player); // Not a barrel, must not crash
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void sneakingWithEmptyHandDoesNotInsert(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper);
		insert(barrel, Items.COBBLESTONE, 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(9, new ItemStack(Items.COBBLESTONE, 20));
		player.setShiftKeyDown(true);

		for (int i = 0; i < 2; i++)
		{
			helper.getBlockState(POS).useItemOn(ItemStack.EMPTY, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit(helper));
		}

		helper.assertValueEqual(barrel.getCount(), 1, "count after sneaking");
		helper.succeed();
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void hopperDirectionsCanBeTurnedOff(GameTestHelper helper)
	{
		helper.setBlock(POS.below(), Blocks.CHEST);
		helper.setBlock(POS.above(), Blocks.CHEST);
		ChestBlockEntity below = helper.getBlockEntity(POS.below());
		ChestBlockEntity above = helper.getBlockEntity(POS.above());
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_HOPPER);
		barrel.setSettings(hopper(false, false, false));
		insert(barrel, Items.COBBLESTONE, 5);
		above.setItem(0, new ItemStack(Items.COBBLESTONE, 5));

		helper.runAfterDelay(25, () -> {
			helper.assertValueEqual(barrel.getCount(), 5, "count with both directions off");
			barrel.setSettings(hopper(true, false, false));
		});
		helper.runAfterDelay(75, () -> {
			helper.assertValueEqual(barrel.getCount(), 10, "count with only up");
			helper.assertTrue(above.isEmpty() && below.isEmpty(), "wrong chest contents");
			barrel.setSettings(hopper(false, true, false));
			above.setItem(0, new ItemStack(Items.COBBLESTONE, 5));
		});
		helper.runAfterDelay(95, () -> {
			helper.assertTrue(below.countItem(Items.COBBLESTONE) >= 1, "nothing moved down");
			helper.assertValueEqual(above.countItem(Items.COBBLESTONE), 5, "items above with only down");
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void hopperCollectsItemsOnTop(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_HOPPER);
		insert(barrel, Items.COBBLESTONE, 10);
		ItemEntity cobblestone = drop(helper, POS.above(), Items.COBBLESTONE, 20);
		ItemEntity dirt = drop(helper, POS.above(), Items.DIRT, 5);

		helper.runAfterDelay(20, () -> {
			helper.assertValueEqual(barrel.getCount(), 10, "count without collect");
			barrel.setSettings(hopper(true, true, true));
		});
		helper.runAfterDelay(40, () -> {
			helper.assertValueEqual(barrel.getCount(), 30, "count with collect");
			helper.assertTrue(cobblestone.isRemoved(), "cobblestone is still there");
			helper.assertValueEqual(dirt.getItem().getCount(), 5, "dirt on top");
			dirt.discard();
			helper.succeed();
		});
	}

	@GameTest(template = "empty", timeoutTicks = 100)
	public static void hopperCollectLeavesWhatDoesNotFit(GameTestHelper helper)
	{
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_HOPPER);

		for (int i = 0; i < 64; i++)
		{
			insert(barrel, Items.COBBLESTONE, 64);
		}

		barrel.extractItem(1, 8, false);
		barrel.setSettings(hopper(true, true, true));
		ItemEntity entity = drop(helper, POS.above(), Items.COBBLESTONE, 20);

		helper.runAfterDelay(30, () -> {
			helper.assertValueEqual(barrel.getCount(), 4096, "count");
			helper.assertValueEqual(entity.getItem().getCount(), 12, "left on top");
			entity.discard();
			helper.succeed();
		});
	}

	@GameTest(template = "empty")
	public static void redstoneModesCompareTheCount(GameTestHelper helper)
	{
		helper.setBlock(BACK, Blocks.REDSTONE_LAMP);
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_REDSTONE_OUT);
		insert(barrel, Items.COBBLESTONE, 9);

		// Whether each mode gives a signal with 9, 10 and 11 items when set to 10, in the order of the modes
		String[] expected = {"010", "101", "001", "011", "100", "110"};

		for (int i = 0; i < 3; i++)
		{
			for (RedstoneMode mode : RedstoneMode.values())
			{
				barrel.setSettings(redstone(mode, 10));
				int signal = helper.getLevel().getSignal(helper.absolutePos(POS), Direction.NORTH);
				helper.assertValueEqual(signal, expected[mode.ordinal()].charAt(i) == '1' ? 15 : 0, "signal for " + barrel.getCount() + " " + mode.symbol + " 10");

				if (signal > 0)
				{
					helper.assertBlockProperty(BACK, RedstoneLampBlock.LIT, true); // Lamps turn off with a delay, so only this can be checked here
				}
			}

			insert(barrel, Items.COBBLESTONE, 1);
		}

		barrel.setSettings(redstone(RedstoneMode.LESS_THAN, 1));
		helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(POS), Direction.NORTH), 0, "signal while filled");
		barrel.extractItem(1, 64, false);
		helper.assertValueEqual(helper.getLevel().getSignal(helper.absolutePos(POS), Direction.NORTH), 15, "signal while empty");
		helper.succeed();
	}

	private static InteractionResult useWrench(GameTestHelper helper, Player player)
	{
		ItemStack wrench = new ItemStack(YabbaRegistry.WRENCH.get());
		player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
		return wrench.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper)));
	}

	@GameTest(template = "empty")
	public static void wrenchTurnsBarrels(GameTestHelper helper)
	{
		helper.setBlock(BACK, Blocks.REDSTONE_LAMP);
		helper.setBlock(POS.west(), Blocks.REDSTONE_LAMP);
		ItemBarrelBlockEntity barrel = placeBarrel(helper, YabbaRegistry.UPGRADE_REDSTONE_OUT);
		insert(barrel, Items.COBBLESTONE, 9);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		useWrench(helper, player);

		helper.assertBlockProperty(POS, ItemBarrelBlock.FACING, Direction.EAST);
		helper.assertTrue(helper.getBlockEntity(POS) == barrel && barrel.getCount() == 9, "contents changed");
		helper.assertBlockProperty(POS.west(), RedstoneLampBlock.LIT, true);

		player.setShiftKeyDown(true);
		helper.assertValueEqual(useWrench(helper, player), InteractionResult.PASS, "result of sneaking");
		helper.assertBlockPresent(YabbaRegistry.ITEM_BARREL.get(), POS);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void wrenchRemovesDecorativeBlocks(GameTestHelper helper)
	{
		Block block = YabbaRegistry.DECORATIVE_BLOCK.get();
		helper.setBlock(POS, block);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setShiftKeyDown(true);
		useWrench(helper, player);
		helper.assertBlockPresent(Blocks.AIR, POS);
		helper.assertTrue(takeDrop(helper).is(block.asItem()), "wrong drop");

		helper.setBlock(POS, Blocks.OAK_LOG);
		player.setShiftKeyDown(false);
		helper.assertValueEqual(useWrench(helper, player), InteractionResult.PASS, "result on other blocks");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void wrenchRecipe(GameTestHelper helper)
	{
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		ItemStack none = ItemStack.EMPTY;
		CraftingInput input = CraftingInput.of(3, 3, List.of(iron, new ItemStack(YabbaRegistry.UPGRADE_BLANK.get()), iron, none, iron, none, none, iron, none));
		ItemStack result = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
				.map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
				.orElse(ItemStack.EMPTY);
		helper.assertTrue(result.is(YabbaRegistry.WRENCH.get()), "wrong result: " + result);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void carriedLockedBarrelRefills(GameTestHelper helper)
	{
		ItemStack stack = new ItemStack(YabbaRegistry.ITEM_BARREL_ITEM.get());
		stack.set(YabbaRegistry.BARREL_CONTENTS, new BarrelContents(new ItemStack(Items.COBBLESTONE), 0));
		stack.set(YabbaRegistry.BARREL_SETTINGS, LOCKED);
		stack.set(YabbaRegistry.BARREL_UPGRADES, new BarrelUpgrades(List.of(new ItemStack(YabbaRegistry.UPGRADE_PICKUP.get()))));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(5, stack);
		drop(helper, POS, Items.COBBLESTONE, 12).playerTouch(player);
		helper.assertValueEqual(player.getInventory().getItem(5).get(YabbaRegistry.BARREL_CONTENTS).count(), 12, "count");
		helper.succeed();
	}
}
